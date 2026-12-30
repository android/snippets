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
import android.util.Base64
import androidx.credentials.CreateRestoreCredentialRequest
import androidx.credentials.CreateRestoreCredentialResponse
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetRestoreCredentialOption
import androidx.credentials.RestoreCredential
import androidx.test.backup.BackupDeviceAction
import androidx.test.backup.BackupDeviceActionArgs
import androidx.test.backup.BackupDeviceActionResult
import java.security.SecureRandom
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject

// [START android_identity_restore_cred_test_create_action]
class CreateRestoreKeyAction : BackupDeviceAction {
    override fun execute(
        context: Context,
        args: BackupDeviceActionArgs,
    ): BackupDeviceActionResult {
        val cloudBackup = args["cloud_backup"]?.toBooleanStrict() ?: true
        val request = CreateRestoreCredentialRequest(
            createRequestJson,
            isCloudBackupEnabled = cloudBackup,
        )
        val response = runBlocking {
            CredentialManager.create(context).createCredential(context, request)
        } as CreateRestoreCredentialResponse
        val id = JSONObject(response.responseJson).getString("id")
        return BackupDeviceActionResult.success(mapOf("credential_id" to id))
    }
}
// [END android_identity_restore_cred_test_create_action]

// [START android_identity_restore_cred_test_verify_action]
class VerifyRestoreKeyAction : BackupDeviceAction {
    override fun execute(
        context: Context,
        args: BackupDeviceActionArgs,
    ): BackupDeviceActionResult {
        val request = GetCredentialRequest(
            listOf(GetRestoreCredentialOption(getRequestJson))
        )
        val response = runBlocking {
            CredentialManager.create(context).getCredential(context, request)
        }
        val credential = response.credential as RestoreCredential
        val id = JSONObject(credential.authenticationResponseJson)
            .getString("id")
        val expected = args["credential_id"]
        return if (id == expected) {
            BackupDeviceActionResult.success()
        } else {
            BackupDeviceActionResult.failure("Expected $expected, found $id")
        }
    }
}
// [END android_identity_restore_cred_test_verify_action]

private const val RP_ID = "example.com"

private fun randomBase64Url(): String {
    val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
    return Base64.encodeToString(
        bytes,
        Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING,
    )
}

private val createRequestJson: String
    get() = JSONObject()
        .put("rp", JSONObject().put("name", "Example").put("id", RP_ID))
        .put(
            "user",
            JSONObject()
                .put("id", randomBase64Url())
                .put("name", "test-user@example.com")
                .put("displayName", "Test User"),
        )
        .put("challenge", randomBase64Url())
        .put(
            "pubKeyCredParams",
            JSONArray().put(
                JSONObject().put("type", "public-key").put("alg", -7)
            ),
        )
        .put("timeout", 60000)
        .toString()

private val getRequestJson: String
    get() = JSONObject()
        .put("challenge", randomBase64Url())
        .put("timeout", 60000)
        .put("rpId", RP_ID)
        .put("allowCredentials", JSONArray())
        .toString()
