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

import android.app.assist.AssistStructure
import android.app.assist.AssistStructure.ViewNode
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.FillCallback
import android.service.autofill.FillContext
import android.service.autofill.FillRequest
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.O)
private class BasicAutofillService : AutofillService() {

    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback
    ) {}

    // [START android_identity_autofill_traverse_structure]
    fun traverseStructure(structure: AssistStructure) {
        val windowNodes: List<AssistStructure.WindowNode> =
            structure.run {
                (0 until windowNodeCount).map { getWindowNodeAt(it) }
            }

        windowNodes.forEach { windowNode: AssistStructure.WindowNode ->
            val viewNode: ViewNode? = windowNode.rootViewNode
            traverseNode(viewNode)
        }
    }

    fun traverseNode(viewNode: ViewNode?) {
        if (viewNode?.autofillHints?.isNotEmpty() == true) {
            // If the client app provides autofill hints, you can obtain them using
            // viewNode.getAutofillHints();
        } else {
            // Or use your own heuristics to describe the contents of a view
            // using methods such as getText() or getHint()
        }

        val children: List<ViewNode>? =
            viewNode?.run {
                (0 until childCount).map { getChildAt(it) }
            }

        children?.forEach { childNode: ViewNode ->
            traverseNode(childNode)
        }
    }
    // [END android_identity_autofill_traverse_structure]

    // [START android_identity_autofill_on_save_request]
    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        // Get the structure from the request.
        val context: List<FillContext> = request.fillContexts
        val structure: AssistStructure = context[context.size - 1].structure

        // Traverse the structure looking for data to save.
        traverseStructure(structure)

        // Persist the data - if there are no errors, call onSuccess()
        callback.onSuccess()
    }
    // [END android_identity_autofill_on_save_request]
}

private class ChromeAutofillSettingsActivity : ComponentActivity() {

    private fun readChromeSettings() {
        // [START android_identity_autofill_chrome_read_settings]
        val CHROME_CHANNEL_PACKAGE = "com.android.chrome" // Chrome Stable.
        val CONTENT_PROVIDER_NAME = ".AutofillThirdPartyModeContentProvider"
        val THIRD_PARTY_MODE_COLUMN = "autofill_third_party_state"
        val THIRD_PARTY_MODE_ACTIONS_URI_PATH = "autofill_third_party_mode"

        val uri = Uri.Builder()
            .scheme(ContentResolver.SCHEME_CONTENT)
            .authority(CHROME_CHANNEL_PACKAGE + CONTENT_PROVIDER_NAME)
            .path(THIRD_PARTY_MODE_ACTIONS_URI_PATH)
            .build()

        val cursor = contentResolver.query(
            uri,
            arrayOf(THIRD_PARTY_MODE_COLUMN), // projection
            null, // selection
            null, // selectionArgs
            null // sortOrder
        )

        if (cursor == null) {
            // Terminate now! Chromium versions older than this don't provide this information.
        }

        cursor?.use { // Use the safe call operator and the use function for auto-closing
            if (it.moveToFirst()) { // Check if the cursor has any rows
                val index = it.getColumnIndex(THIRD_PARTY_MODE_COLUMN)
                if (index != -1) { // Check if the column exists
                    val value = it.getInt(index)
                    if (0 == value) {
                        // 0 means that the third party mode is turned off. Chrome uses its built-in
                        // password manager. This is the default for new users.
                    } else {
                        // 1 means that the third party mode is turned on. Chrome forwards all
                        // autofill requests to Android Autofill. Users have to opt-in for this.
                    }
                } else {
                    // Handle the case where the column doesn't exist.  Log a warning, perhaps.
                    Log.w("Autofill", "Column $THIRD_PARTY_MODE_COLUMN not found in cursor")
                }
            }
        } // The cursor is automatically closed here
        // [END android_identity_autofill_chrome_read_settings]
    }

    private fun openChromeSettings() {
        // [START android_identity_autofill_chrome_settings_deeplink]
        val autofillSettingsIntent = Intent(Intent.ACTION_APPLICATION_PREFERENCES)
        autofillSettingsIntent.addCategory(Intent.CATEGORY_DEFAULT)
        autofillSettingsIntent.addCategory(Intent.CATEGORY_APP_BROWSER)
        autofillSettingsIntent.addCategory(Intent.CATEGORY_PREFERENCE)

        // Invoking the intent with a chooser allows users to select the channel they
        // want to configure. If only one browser reacts to the intent, the chooser is
        // skipped.
        val chooser = Intent.createChooser(autofillSettingsIntent, "Pick Chrome Channel")
        startActivity(chooser)

        // If the caller knows which Chrome channel they want to configure,
        // they can instead add a package hint to the intent, e.g.
        val specificChromeIntent = Intent(Intent.ACTION_APPLICATION_PREFERENCES) // Create a *new* intent
        specificChromeIntent.addCategory(Intent.CATEGORY_DEFAULT)
        specificChromeIntent.addCategory(Intent.CATEGORY_APP_BROWSER)
        specificChromeIntent.addCategory(Intent.CATEGORY_PREFERENCE)
        specificChromeIntent.setPackage("com.android.chrome") // Set the package on the *new* intent
        startActivity(specificChromeIntent) // Start the *new* intent
        // [END android_identity_autofill_chrome_settings_deeplink]
    }
}
