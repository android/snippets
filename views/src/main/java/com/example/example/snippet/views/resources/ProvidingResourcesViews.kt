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

package com.example.example.snippet.views.resources

import android.os.Bundle
import android.widget.ImageView
import androidx.activity.ComponentActivity
import com.example.example.snippet.views.R

private class ProvidingResourcesViewsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.providing_resources_views)
        setImageResourceExample()
    }

    private fun setImageResourceExample() {
        // [START android_views_resources_providing_access_image]
        val imageView = findViewById(R.id.myimageview) as ImageView
        imageView.setImageResource(R.drawable.ic_cloud)
        // [END android_views_resources_providing_access_image]
    }
}
