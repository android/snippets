/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.identity.credentialmanager

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.UiThread
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.viewinterop.AndroidView
import androidx.credentials.CredentialManager
import androidx.credentials.DigitalCredential
import androidx.credentials.ExperimentalDigitalCredentialApi
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetDigitalCredentialOption
import androidx.credentials.exceptions.GetCredentialException
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.WebMessageCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONException
import org.json.JSONObject

private object WebviewCredentialManagerHandler {
    // [START android_identity_webview_digital_credential_listener]
    class DigitalCredentialWebListener(
        private val coroutineScope: CoroutineScope,
        private val credentialManagerHandler: CredentialManagerHandler,
        allowedOrigins: Set<String>,
    ) : WebViewCompat.WebMessageListener {

        private val normalizedAllowedOrigins = allowedOrigins.mapTo(mutableSetOf()) {
            it.lowercase()
        }
        private var pendingRequestJob: Job? = null

        /**
         * Cancels any in-flight request when the WebView navigates so a stale
         * response isn't delivered to the new page.
         */
        @UiThread
        fun onPageStarted() {
            pendingRequestJob?.cancel()
            pendingRequestJob = null
        }

        @UiThread
        override fun onPostMessage(
            view: WebView,
            message: WebMessageCompat,
            sourceOrigin: Uri,
            isMainFrame: Boolean,
            replyProxy: JavaScriptReplyProxy,
        ) {
            if (!isMainFrame) {
                postErrorMessage(replyProxy, "Requests from subframes are not supported")
                return
            }
            if (sourceOrigin.scheme?.lowercase() != "https" ||
                sourceOrigin.toString().lowercase() !in normalizedAllowedOrigins
            ) {
                postErrorMessage(replyProxy, "Digital credentials aren't permitted for this origin")
                return
            }
            if (message.type != WebMessageCompat.TYPE_STRING) {
                postErrorMessage(replyProxy, "Unsupported message type")
                return
            }
            val messageData = message.data
            if (messageData == null) {
                postErrorMessage(replyProxy, "Empty digital credential request")
                return
            }

            if (pendingRequestJob?.isActive == true) {
                postErrorMessage(replyProxy, "A request is already in progress")
                return
            }

            val jsonObj = try {
                JSONObject(messageData)
            } catch (e: JSONException) {
                postErrorMessage(replyProxy, "Invalid request JSON")
                return
            }

            val type = if (jsonObj.isNull(TYPE_KEY)) "" else jsonObj.optString(TYPE_KEY)
            val requestJson = if (jsonObj.isNull(REQUEST_KEY)) "" else jsonObj.optString(REQUEST_KEY)
            if (type != GET_KEY || requestJson.isBlank()) {
                postErrorMessage(replyProxy, "Unsupported or empty digital credential request")
                return
            }

            val job = coroutineScope.launch(Dispatchers.Main) {
                try {
                    val response = credentialManagerHandler.getDigitalCredential(requestJson)
                    if (isActive) {
                        sendReply(replyProxy, response)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (isActive) {
                        postErrorMessage(
                            replyProxy,
                            e.message ?: "Failed to get digital credential",
                        )
                    }
                } finally {
                    if (pendingRequestJob === coroutineContext[Job]) {
                        pendingRequestJob = null
                    }
                }
            }
            if (job.isActive) {
                pendingRequestJob = job
            }
        }

        private fun sendReply(replyProxy: JavaScriptReplyProxy, message: String) {
            // JavaScriptReplyProxy.postMessage carries @RequiresFeature, so this
            // check satisfies Android Lint without suppressing it.
            if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                replyProxy.postMessage(message)
            }
        }

        private fun postErrorMessage(replyProxy: JavaScriptReplyProxy, errorMessage: String) {
            val payload = JSONObject().put("error", errorMessage).toString()
            sendReply(replyProxy, payload)
        }

        companion object {
            const val INTERFACE_NAME = "DigitalCredentialBridge"
            private const val TYPE_KEY = "type"
            private const val REQUEST_KEY = "request"
            private const val GET_KEY = "get"
        }
    }
    // [END android_identity_webview_digital_credential_listener]

    // [START android_identity_webview_credential_manager_handler]
    @OptIn(ExperimentalDigitalCredentialApi::class)
    class CredentialManagerHandler(private val context: Context) {
        private val credentialManager = CredentialManager.create(context)

        suspend fun getDigitalCredential(requestJson: String): String {
            val digitalCredentialOption = GetDigitalCredentialOption(requestJson)
            val getCredRequest = GetCredentialRequest(listOf(digitalCredentialOption))

            return try {
                val result = credentialManager.getCredential(context, getCredRequest)
                val credential = result.credential
                if (credential is DigitalCredential) {
                    credential.credentialJson
                } else {
                    "{\"error\": \"Unexpected credential type\"}"
                }
            } catch (e: GetCredentialException) {
                JSONObject()
                    .put("error", e.message ?: "Failed to get digital credential")
                    .toString()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "{\"error\": \"Unknown exception\"}"
            }
        }
    }
    // [END android_identity_webview_credential_manager_handler]

    // [START android_identity_webview_digital_credential_composable]
    @Composable
    fun DigitalCredentialWebView(
        url: String,
        bridgeScript: String,
    ) {
        val coroutineScope = rememberCoroutineScope()
        // Exact serialized HTTPS origins (no trailing slashes or wildcards).
        val allowedOrigins = setOf("https://example.com")

        AndroidView(
            factory = { context ->
                val handler = CredentialManagerHandler(context)
                val listener = DigitalCredentialWebListener(
                    coroutineScope = coroutineScope,
                    credentialManagerHandler = handler,
                    allowedOrigins = allowedOrigins,
                )

                WebView(context).apply {
                    settings.javaScriptEnabled = true

                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(
                            view: WebView?,
                            url: String?,
                            favicon: Bitmap?,
                        ) {
                            super.onPageStarted(view, url, favicon)
                            // Cancel any in-flight credential request on navigation.
                            listener.onPageStarted()
                        }
                    }

                    // Register the bridge and inject bridge.js before loading the URL.
                    if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                            WebViewCompat.addWebMessageListener(
                                this,
                                DigitalCredentialWebListener.INTERFACE_NAME,
                                allowedOrigins,
                                listener,
                            )
                            WebViewCompat.addDocumentStartJavaScript(
                                this,
                                bridgeScript,
                                allowedOrigins,
                            )
                        }
                    }

                    loadUrl(url)
                }
            },
        )
    }
    // [END android_identity_webview_digital_credential_composable]
}
