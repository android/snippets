/*
 * Copyright 2025 The Android Open Source Project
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

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.content.Context
import android.os.ParcelFileDescriptor
import android.util.Base64
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CreateRestoreCredentialRequest
import androidx.credentials.CreateRestoreCredentialResponse
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.GetRestoreCredentialOption
import androidx.credentials.PublicKeyCredential
import androidx.credentials.RestoreCredential
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.credentials.exceptions.restorecredential.E2eeUnavailableException
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

class RestoreCredentialsFunctions(
    private val context: Context,
    private val credentialManager: CredentialManager,
) {
    suspend fun createRestoreKey(
        requestJson: String,
    ): CreateRestoreCredentialResponse {
        // [START android_identity_restore_cred_create]
        // requestJson contains the credential creation options sent by the server
        val createRestoreRequest = CreateRestoreCredentialRequest(requestJson)
        val response = try {
            credentialManager.createCredential(
                context,
                createRestoreRequest,
            ) as CreateRestoreCredentialResponse
        } catch (e: E2eeUnavailableException) {
            // Fall back to local device-to-device (D2D) restore if cloud E2EE is unavailable
            credentialManager.createCredential(
                context,
                CreateRestoreCredentialRequest(requestJson, isCloudBackupEnabled = false),
            ) as CreateRestoreCredentialResponse
        }
        // [END android_identity_restore_cred_create]
        return response
    }

    suspend fun deleteRestoreKey() {
        // [START android_identity_restore_cred_delete]
        // Clear active credential provider session state
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: ClearCredentialException) {
            // Log or handle if no credential provider is active; still clear the restore key below
        }

        // When the user logs out, delete the restore key
        try {
            val clearRequest = ClearCredentialStateRequest(
                ClearCredentialStateRequest.TYPE_CLEAR_RESTORE_CREDENTIAL,
            )
            credentialManager.clearCredentialState(clearRequest)
        } catch (e: ClearCredentialException) {
            // Log or handle failure to clear the restore key
        }
        // [END android_identity_restore_cred_delete]
    }

    fun extractAuthenticationResponseJson(response: GetCredentialResponse): String? {
        // [START android_identity_restore_cred_branching]
        // RestoreCredential and PublicKeyCredential are distinct subclasses of Credential.
        val responseJson: String? = when (val credential = response.credential) {
            is RestoreCredential -> credential.authenticationResponseJson
            is PublicKeyCredential -> credential.authenticationResponseJson
            else -> null
        }
        // [END android_identity_restore_cred_branching]
        return responseJson
    }

    // [START android_identity_restore_cred_large_blob_create]
    // Use this helper if your app doesn't have a WebAuthn server and builds creation JSON locally.
    fun buildLocalLargeBlobCreationOptions(
        rpId: String,
        rpName: String,
        userId: ByteArray,
        userName: String,
        userDisplayName: String = userName,
    ): JSONObject {
        require(userId.size in 1..64) { "user.id must be 1 to 64 bytes." }
        val base64UrlFlags = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        val challengeBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        return JSONObject()
            .put("challenge", Base64.encodeToString(challengeBytes, base64UrlFlags))
            .put("rp", JSONObject().put("id", rpId).put("name", rpName))
            .put(
                "user",
                JSONObject()
                    .put("id", Base64.encodeToString(userId, base64UrlFlags))
                    .put("name", userName)
                    .put("displayName", userDisplayName),
            )
            .put(
                "pubKeyCredParams",
                JSONArray().put(JSONObject().put("type", "public-key").put("alg", -7)),
            )
    }

    suspend fun createRestoreKeyWithLargeBlobSupport(
        creationOptionsJson: JSONObject,
    ): CreateRestoreCredentialResponse {
        // Negotiate WebAuthn largeBlob support during key creation (do not include read or write).
        val extensions = creationOptionsJson.optJSONObject("extensions") ?: JSONObject()
        extensions.put("largeBlob", JSONObject().put("support", "preferred"))
        creationOptionsJson.put("extensions", extensions)

        val requestJson = creationOptionsJson.toString()
        return try {
            credentialManager.createCredential(
                context = context,
                request = CreateRestoreCredentialRequest(
                    requestJson = requestJson,
                    isCloudBackupEnabled = true,
                ),
            ) as CreateRestoreCredentialResponse
        } catch (e: E2eeUnavailableException) {
            credentialManager.createCredential(
                context = context,
                request = CreateRestoreCredentialRequest(
                    requestJson = requestJson,
                    isCloudBackupEnabled = false,
                ),
            ) as CreateRestoreCredentialResponse
        }
    }

    // Requires Google Play services 26.43+; older versions ignore the extension and return false.
    fun isLargeBlobSupported(response: CreateRestoreCredentialResponse): Boolean =
        JSONObject(response.responseJson)
            .optJSONObject("clientExtensionResults")
            ?.optJSONObject("largeBlob")
            ?.optBoolean("supported", false) == true
    // [END android_identity_restore_cred_large_blob_create]

    // [START android_identity_restore_cred_large_blob_write]
    suspend fun writeRestoreCredentialLargeBlob(
        rpId: String,
        metadataBytes: ByteArray,
    ): Boolean {
        val maxLargeBlobBytes = 16 * 1024 // 16 KiB raw byte limit
        require(metadataBytes.size <= maxLargeBlobBytes) {
            "largeBlob payload (${metadataBytes.size} bytes) exceeds 16 KiB ($maxLargeBlobBytes bytes)."
        }

        // Generate a local challenge (no server round-trip needed to update local metadata)
        // and encode both challenge and blob as unpadded URL-safe Base64 (RFC 4648).
        val base64UrlFlags = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        val challengeBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val encodedChallenge = Base64.encodeToString(challengeBytes, base64UrlFlags)
        val encodedBlob = Base64.encodeToString(metadataBytes, base64UrlFlags)

        val writeRequestJson = JSONObject()
            .put("challenge", encodedChallenge)
            .put("rpId", rpId)
            .put(
                "extensions",
                JSONObject().put("largeBlob", JSONObject().put("write", encodedBlob)),
            )
            .toString()

        val result = credentialManager.getCredential(
            context = context,
            request = GetCredentialRequest(
                listOf(GetRestoreCredentialOption(requestJson = writeRequestJson)),
            ),
        )
        val restoreCredential = result.credential as RestoreCredential
        return JSONObject(restoreCredential.authenticationResponseJson)
            .optJSONObject("clientExtensionResults")
            ?.optJSONObject("largeBlob")
            ?.optBoolean("written", false) == true
    }
    // [END android_identity_restore_cred_large_blob_write]

    // [START android_identity_restore_cred_large_blob_read]
    class RestoredCredentialPayload(
        val authenticationResponseJson: String,
        val largeBlobBytes: ByteArray?,
    )

    // Use this helper if your app doesn't have a WebAuthn server and builds read JSON locally.
    fun buildLocalLargeBlobReadOptions(rpId: String): JSONObject {
        val base64UrlFlags = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        val challengeBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        return JSONObject()
            .put("challenge", Base64.encodeToString(challengeBytes, base64UrlFlags))
            .put("rpId", rpId)
    }

    suspend fun getRestoreKeyAndLargeBlob(
        authenticationOptionsJson: JSONObject,
    ): RestoredCredentialPayload {
        // Request the attached largeBlob alongside the WebAuthn assertion in a single call.
        val extensions =
            authenticationOptionsJson.optJSONObject("extensions") ?: JSONObject()
        extensions.put("largeBlob", JSONObject().put("read", true))
        authenticationOptionsJson.put("extensions", extensions)

        val result = credentialManager.getCredential(
            context = context,
            request = GetCredentialRequest(
                listOf(GetRestoreCredentialOption(authenticationOptionsJson.toString())),
            ),
        )
        val restoreCredential = result.credential as RestoreCredential
        val responseJson = restoreCredential.authenticationResponseJson
        val blobBase64Url = JSONObject(responseJson)
            .optJSONObject("clientExtensionResults")
            ?.optJSONObject("largeBlob")
            ?.takeUnless { it.isNull("blob") }
            ?.optString("blob", "")
            .orEmpty()

        val decodedBytes = if (blobBase64Url.isNotEmpty()) {
            Base64.decode(blobBase64Url, Base64.URL_SAFE)
        } else {
            null // No blob was written, or Google Play services < 26.43
        }
        return RestoredCredentialPayload(
            authenticationResponseJson = responseJson,
            largeBlobBytes = decodedBytes,
        )
    }
    // [END android_identity_restore_cred_large_blob_read]
}

// [START android_identity_restore_cred_get]
suspend fun getRestoreKey(
    context: Context,
    credentialManager: CredentialManager,
    fetchAuthenticationJson: suspend () -> String,
): String? {
    // Fetch the options required to get the restore key
    val authenticationJson = fetchAuthenticationJson()

    // Create the GetRestoreCredentialOption object
    val options = GetRestoreCredentialOption(authenticationJson)
    val getRequest = GetCredentialRequest(listOf(options))

    return try {
        val response = credentialManager.getCredential(context, getRequest)

        // Type-check and extract the restore credential
        val credential = response.credential
        if (credential is RestoreCredential) {
            credential.authenticationResponseJson
        } else {
            null
        }
    } catch (e: NoCredentialException) {
        // No restore key is present on this device
        null
    }
}

class MyBackupAgent : BackupAgent() {
    // Required abstract methods; unused when android:fullBackupOnly="true"
    override fun onBackup(
        oldState: ParcelFileDescriptor?,
        data: BackupDataOutput?,
        newState: ParcelFileDescriptor?,
    ) = Unit

    override fun onRestore(
        data: BackupDataInput?,
        appVersionCode: Int,
        newState: ParcelFileDescriptor?,
    ) = Unit

    override fun onRestoreFinished() {
        super.onRestoreFinished()
        val credentialManager = CredentialManager.create(this)

        runBlocking(Dispatchers.IO) {
            try {
                // Stay well under Android's 30-second restoreFinished timeout;
                // use cancellable suspend calls or <= 15-second HTTP client timeouts
                withTimeoutOrNull(15_000L) {
                    val responseJson = getRestoreKey(
                        context = this@MyBackupAgent,
                        credentialManager = credentialManager,
                        fetchAuthenticationJson = { fetchAuthenticationJsonFromServer() },
                    )
                    if (responseJson != null) {
                        verifyRestoreResponseOnServer(responseJson)
                    }
                }
            } catch (e: Exception) {
                // Log and let Tier 2 foreground fallback retry on first app launch
            }
        }
    }

    private suspend fun fetchAuthenticationJsonFromServer(): String {
        // Replace with a call to your backend for WebAuthn request options JSON
        return ""
    }

    private suspend fun verifyRestoreResponseOnServer(responseJson: String) {
        // Replace with a call to verify the assertion and persist the session
    }
}
// [END android_identity_restore_cred_get]
