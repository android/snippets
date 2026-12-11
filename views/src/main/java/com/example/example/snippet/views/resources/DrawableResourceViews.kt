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

import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.TransitionDrawable
import android.os.Bundle
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.content.res.ResourcesCompat
import com.example.example.snippet.views.R

private class DrawableResourceViewsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.drawable_resource_views)
        transitionDrawableExample()
        clipDrawableExample()
        shapeDrawableExample()
    }

    private fun transitionDrawableExample() {
        // [START android_views_resources_drawable_transition]
        val button: ImageButton = findViewById(R.id.button)
        val drawable: Drawable = button.drawable
        if (drawable is TransitionDrawable) {
            drawable.startTransition(500)
        }
        // [END android_views_resources_drawable_transition]
    }

    private fun clipDrawableExample() {
        // [START android_views_resources_drawable_clip]
        val imageview: ImageView = findViewById(R.id.image)
        val drawable: Drawable = imageview.background
        if (drawable is ClipDrawable) {
            drawable.level = drawable.level + 1000
        }
        // [END android_views_resources_drawable_clip]
    }

    private fun shapeDrawableExample() {
        // [START android_views_resources_drawable_shape]
        val shape: Drawable? = ResourcesCompat.getDrawable(resources, R.drawable.gradient_box, getTheme())

        val tv: TextView = findViewById(R.id.textview)
        tv.background = shape
        // [END android_views_resources_drawable_shape]
    }
}
