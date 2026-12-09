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

package com.example.android.performance.bitmap

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.net.Uri
import android.widget.ImageView
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.RenderMode
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy
import com.facebook.drawee.backends.pipeline.Fresco
import com.facebook.imagepipeline.common.ResizeOptions
import com.facebook.imagepipeline.core.ImagePipelineConfig
import com.facebook.imagepipeline.request.ImageRequestBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancel
import kotlinx.coroutines.withContext

// [START android_perf_bitmap_lottie_trim]
class LottieTrimApplication : Application(), ComponentCallbacks2 {
    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStop(owner: LifecycleOwner) {
                    // In-memory only (Lottie 6.6.0+): avoids main-thread NetworkCache disk I/O
                    LottieCompositionFactory.clearCache(applicationContext, false)
                }
            }
        )
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            LottieCompositionFactory.clearCache(applicationContext, false)
        }
    }
}

fun configureLottieHardware(lottieView: LottieAnimationView) {
    // Removes software offscreen buffer (does not shrink embedded LottieImageAsset rasters)
    lottieView.renderMode = RenderMode.HARDWARE
}
// [END android_perf_bitmap_lottie_trim]

// [START android_perf_bitmap_fresco_resize_and_trim]
fun initializeFrescoWithDownsampling(applicationContext: Context) {
    // Enable downsampling for PNG and WebP (not only JPEG) at initialization
    val config = ImagePipelineConfig.newBuilder(applicationContext)
        .setDownsampleEnabled(true)
        .build()
    Fresco.initialize(applicationContext, config)
}

fun buildResizedFrescoRequest(
    uri: Uri,
    cellWidthPx: Int,
    cellHeightPx: Int,
) =
    ImageRequestBuilder.newBuilderWithSource(uri)
        .setResizeOptions(ResizeOptions(cellWidthPx, cellHeightPx))
        .build()

fun clearFrescoMemory() {
    Fresco.getImagePipeline().clearMemoryCaches()
}

fun flushFrescoOnUiHidden(level: Int) {
    if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
        clearFrescoMemory()
    }
}
// [END android_perf_bitmap_fresco_resize_and_trim]

// [START android_perf_bitmap_glide_viewport_downsample]
fun loadViewportBoundedWithGlide(
    photoUrl: String,
    imageView: ImageView,
) {
    // Let Glide read laid-out ImageView dimensions automatically
    Glide.with(imageView)
        .load(photoUrl)
        .downsample(DownsampleStrategy.AT_MOST)
        .into(imageView)
}
// [END android_perf_bitmap_glide_viewport_downsample]

// [START android_perf_bitmap_compose_adaptive_grid]
@Composable
fun AdaptiveImageFeedGrid(
    feedItems: List<FeedImageItem>,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 180.dp),
        contentPadding = PaddingValues(12.dp),
    ) {
        items(items = feedItems, key = { it.id }, contentType = { it.type }) { item ->
            AsyncImage(
                model = item.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            )
        }
    }
}
// [END android_perf_bitmap_compose_adaptive_grid]

// [START android_perf_bitmap_coil_trim_and_async_image]
fun clearCoilMemory(context: Context) {
    SingletonImageLoader.get(context).memoryCache?.clear()
}

class CoilTrimApplication : Application(), ComponentCallbacks2 {
    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStop(owner: LifecycleOwner) {
                    clearCoilMemory(applicationContext)
                }
            }
        )
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            clearCoilMemory(this)
        }
    }
}

@Composable
fun DownsampledRasterCard(drawableResId: Int) {
    AsyncImage(
        model = drawableResId,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(160.dp),
        contentDescription = null,
    )
}
// [END android_perf_bitmap_coil_trim_and_async_image]

// [START android_perf_bitmap_glide_on_stop_clear]
fun registerGlideOnStopClear(applicationContext: Context) {
    // Clear Glide memory cache when UI stops (including processes with foreground services)
    ProcessLifecycleOwner.get().lifecycle.addObserver(
        object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                Glide.get(applicationContext).clearMemory()
            }
        }
    )
}
// [END android_perf_bitmap_glide_on_stop_clear]

// [START android_perf_bitmap_noncancellable_teardown]
class PreviewTeardownHelper(
    private val uiScope: CoroutineScope,
    private val controller: BitmapPreviewController,
) {
    fun onClose() {
        // Run synchronous teardown before canceling the scope so cleanup
        // never depends on a newly launched coroutine starting first.
        controller.unbindAndClear()
        uiScope.cancel()
    }

    suspend fun runWithSafeCleanup(work: suspend () -> Unit) {
        try {
            work()
        } finally {
            // Use NonCancellable only inside an already-running coroutine
            // for suspending cleanup that must complete on cancellation.
            withContext(NonCancellable) {
                controller.flushPendingResources()
            }
        }
    }
}
// [END android_perf_bitmap_noncancellable_teardown]

data class FeedImageItem(val id: String, val type: String, val imageUrl: String)

interface BitmapPreviewController {
    fun unbindAndClear()

    suspend fun flushPendingResources()
}
