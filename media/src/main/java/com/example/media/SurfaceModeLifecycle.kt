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

package com.example.media

import android.app.Application
import android.graphics.Bitmap
import android.os.Build
import android.view.Surface
import androidx.annotation.RequiresApi
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.common.api.Status
import com.google.android.gms.media.effect.enhancement.Enhancement
import com.google.android.gms.media.effect.enhancement.EnhancementCallback
import com.google.android.gms.media.effect.enhancement.EnhancementClient
import com.google.android.gms.media.effect.enhancement.EnhancementMode
import com.google.android.gms.media.effect.enhancement.EnhancementOptions
import com.google.android.gms.media.effect.enhancement.EnhancementSession
import com.google.android.gms.media.effect.enhancement.EnhancementSessionCallback
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@RequiresApi(Build.VERSION_CODES.R)
private object SurfaceModeLifecycleSnippet {
    // [START android_media_ai_enhancement_surface_initialize_engine]
    class MediaSetupViewModel(application: Application) : AndroidViewModel(application) {
        private val enhancementClient = Enhancement.getClient(application)
        fun initializeEnhancementEngine() {
            viewModelScope.launch {
                try {
                    // 1. Verify hardware capability.
                    val isSupported = enhancementClient.isDeviceSupportedAsync()
                    if (!isSupported) {
                        notifyUiDeviceIncompatible()
                        return@launch
                    }
                    // 2. Verify and download the Google Play services ML modules.
                    val isInstalled = enhancementClient.isModuleInstalledAsync()
                    if (!isInstalled) {
                        notifyUiDownloadingModels()
                        enhancementClient.installModule(installStatusCallback).await()
                    }
                    notifyUiEngineReady()
                } catch (e: Exception) {
                    // Handle potential errors during session creation or image
                    // processing.
                    handleInitializationError(e)
                }
            }
        }
    }
    // [END android_media_ai_enhancement_surface_initialize_engine]

    // [START android_media_ai_enhancement_surface_single_frame_snapshot]
    suspend fun enhanceSingleFrame(
        enhancementClient: EnhancementClient,
        executor: Executor,
        outputSurface: Surface,
        frameBitmap: Bitmap,
    ) {
        // Configure parameters for SURFACE mode.
        val surfaceOptions = EnhancementOptions(
            width = frameBitmap.width,
            height = frameBitmap.height,
            enhancementMode = EnhancementMode.SURFACE,
            isTonemappingEnabled = true,
            isDeblurAndDenoisePhotoEnabled = true,
            isDeblurAndDenoiseVideoEnabled = false,
            isUpscalePhotoEnabled = false,
            isUpscaleVideoEnabled = false,
        )

        // Create the session to obtain its input Surface.
        val session = enhancementClient.createSessionAsync(surfaceOptions, executor)
        try {
            val inputSurface = session.getInputSurface()
            try {
                suspendCancellableCoroutine<Unit> { continuation ->
                    val callback = object : EnhancementCallback {
                        override fun onSurfaceProcessed(timestamp: Long) {
                            if (continuation.isActive) {
                                continuation.resume(Unit)
                            }
                        }

                        override fun onBitmapProcessed(bitmap: Bitmap) {}

                        override fun onError(statusCode: Int) {
                            if (continuation.isActive) {
                                continuation.resumeWithException(
                                    IllegalStateException(
                                        "Surface processing failed with status code: $statusCode"
                                    )
                                )
                            }
                        }

                        override fun onCancelled(statusCode: Int) {
                            if (continuation.isActive) {
                                continuation.resumeWithException(
                                    IllegalStateException(
                                        "Surface processing cancelled with status code: $statusCode"
                                    )
                                )
                            }
                        }
                    }
                    continuation.invokeOnCancellation { session.cancel() }

                    // Bind the app-provided output Surface and callback.
                    session.setOutputSurface(outputSurface, surfaceOptions, callback)

                    // Write the frame into the session's input Surface.
                    val canvas = inputSurface.lockHardwareCanvas()
                    try {
                        canvas.drawBitmap(frameBitmap, 0f, 0f, null)
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                }
            } finally {
                inputSurface.release()
            }
        } finally {
            // Release hardware resources after processing completes or fails.
            session.release()
        }
    }
    // [END android_media_ai_enhancement_surface_single_frame_snapshot]

    // Private wrappers so this file doesn't depend on GetStartedEnhancement.kt or BitmapModeLifecycle.kt.
    private suspend fun EnhancementClient.isDeviceSupportedAsync(): Boolean = isDeviceSupported().await()

    private suspend fun EnhancementClient.isModuleInstalledAsync(): Boolean = isModuleInstalled().await()

    private suspend fun EnhancementClient.createSessionAsync(
        options: EnhancementOptions,
        executor: Executor,
    ): EnhancementSession = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val callback = object : EnhancementSessionCallback {
                override fun onSessionCreated(session: EnhancementSession) {
                    if (continuation.isActive) {
                        continuation.resume(session)
                    } else {
                        session.release()
                    }
                }

                override fun onSessionCreationFailed(status: Status) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(
                            IllegalStateException(
                                "Session creation failed: ${status.statusMessage} (${status.statusCode})"
                            )
                        )
                    }
                }

                override fun onSessionDestroyed() {}
                override fun onSessionDisconnected(status: Status) {}
            }

            this@createSessionAsync.createSession(options, callback).addOnFailureListener(executor) { e ->
                if (continuation.isActive) {
                    continuation.resumeWithException(e)
                }
            }
        }
    }
}

private val installStatusCallback = object : EnhancementClient.InstallStatusCallback {
    override fun onError(description: String) {}
    override fun onCancelled() {}
    override fun onDownloadProgressUpdate(progress: Int) {}
    override fun onDownloadPending() {}
    override fun onDownloadStart() {}
    override fun onDownloadPaused() {}
    override fun onDownloadComplete() {}
    override fun onInstalled() {}
}

private fun notifyUiDeviceIncompatible() {}

private fun notifyUiDownloadingModels() {}

private fun notifyUiEngineReady() {}

private fun handleInitializationError(e: Exception) {}
