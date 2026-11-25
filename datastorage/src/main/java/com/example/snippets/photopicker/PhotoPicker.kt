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

package com.example.snippets.photopicker

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.MediaCapabilities
import androidx.annotation.RequiresApi

private fun persistMediaFileAccess(context: Context, uri: Uri) {
    // [START android_datastorage_photopicker_persist_access]
    val flag = Intent.FLAG_GRANT_READ_URI_PERMISSION
    context.contentResolver.takePersistableUriPermission(uri, flag)
    // [END android_datastorage_photopicker_persist_access]
}

private class PhotoPickerTranscodingActivity : ComponentActivity() {
    // [START android_datastorage_photopicker_hdr_transcoding]
    // import androidx.activity.result.PickVisualMediaRequest
    // import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
    // import androidx.annotation.RequiresApi
    // import android.os.Build
    // import android.util.Log
    // import android.provider.MediaStore

    // Registers a photo picker activity launcher.
    val pickMedia = registerForActivityResult(PickVisualMedia()) { uri ->
        // Callback invoked after media selected or picker activity closed.
        if (uri != null) {
            Log.d("photo picker", "Selected URI: $uri")
        } else {
            Log.d("photo picker", "No media selected")
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun launchPhotoPickerWithTranscodingSupport() {
        val mediaCapabilities = MediaCapabilities.Builder()
            .addSupportedHdrType(MediaCapabilities.TYPE_HLG10)
            .build()

        // Launch the photo picker and let the user choose only videos with
        // transcoding enabled.
        pickMedia.launch(
            PickVisualMediaRequest.Builder()
                .setMediaType(PickVisualMedia.VideoOnly)
                .setMediaCapabilitiesForTranscoding(mediaCapabilities)
                .build()
        )
    }
    // [END android_datastorage_photopicker_hdr_transcoding]
}
