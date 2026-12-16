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

package com.example.compose.snippets.intents

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContracts.GetContent
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.activity.result.contract.ActivityResultContracts.TakePicturePreview
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.Fragment
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData

// [START android_intents_result_launch]
@Composable
fun SelectImageButton() {
    val getContent = rememberLauncherForActivityResult(GetContent()) { uri: Uri? ->
        // Handle the returned Uri.
    }

    Button(onClick = {
        // Pass in the mime type you want to let the user select
        // as the input.
        getContent.launch("image/*")
    }) {
        Text("Select image")
    }
}
// [END android_intents_result_launch]

private object SeparateClassExample {
    // [START android_intents_result_separate]
    class MyLifecycleObserver(private val registry: ActivityResultRegistry) :
        DefaultLifecycleObserver {
        lateinit var getContent: ActivityResultLauncher<String>

        override fun onCreate(owner: LifecycleOwner) {
            getContent = registry.register("key", owner, GetContent()) { uri ->
                // Handle the returned Uri.
            }
        }

        fun selectImage() {
            getContent.launch("image/*")
        }
    }

    class MyActivity : ComponentActivity() {
        lateinit var observer: MyLifecycleObserver

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)

            observer = MyLifecycleObserver(activityResultRegistry)
            lifecycle.addObserver(observer)

            setContent {
                Button(onClick = {
                    // Open the activity to select an image.
                    observer.selectImage()
                }) {
                    Text("Select image")
                }
            }
        }
    }
    // [END android_intents_result_separate]
}

// [START android_intents_result_test_fragment]
class MyFragment(
    private val registry: ActivityResultRegistry
) : Fragment() {
    val thumbnailLiveData = MutableLiveData<Bitmap?>()

    val takePicture = registerForActivityResult(TakePicturePreview(), registry) { bitmap: Bitmap? ->
        thumbnailLiveData.setValue(bitmap)
    }

    // ...
}
// [END android_intents_result_test_fragment]

// [START android_intents_result_start_activity]
@Composable
fun StartActivityForResultExample() {
    val context = LocalContext.current
    val startForResult = rememberLauncherForActivityResult(
        StartActivityForResult()
    ) { result: ActivityResult ->
        if (result.resultCode == Activity.RESULT_OK) {
            val intent = result.data
            // Handle the Intent.
        }
    }

    Button(onClick = {
        startForResult.launch(Intent(context, ResultProducingActivity::class.java))
    }) {
        Text("Start activity")
    }
}
// [END android_intents_result_start_activity]

private class ResultProducingActivity : ComponentActivity()
