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

package com.example.snippets.inlineinstalls

import android.app.Activity
import com.google.android.play.core.prewarminlineinstalls.service.PrefetchRequest
import com.google.android.play.core.prewarminlineinstalls.service.PrewarmManager
import com.google.android.play.core.prewarminlineinstalls.service.PrewarmManagerFactory

class InlineInstallsPrewarmSnippets : Activity() {

    fun prewarmInlineInstalls() {
        // [START android_play_inline_installs_prewarm]
        // Initialize a prewarm manager with a prewarm manager factory.
        // The 'this' here is for providing the Android Context.
        val prewarmManager: PrewarmManager = PrewarmManagerFactory.create(this)
        // Use prewarmInlineInstalls() this will bind you to the play store.
        // The bind will best-effort keep play alive for ~5 minutes
        // (this time may be changed at any time by Google Play without prior notice).
        prewarmManager.prewarmInlineInstalls()
        // [END android_play_inline_installs_prewarm]
    }

    fun prefetchInlineInstalls() {
        // [START android_play_inline_installs_prefetch]
        // Initialize a prewarm manager with a prewarm manager factory.
        // The 'this' here is for providing the Android Context.
        val prewarmManager: PrewarmManager = PrewarmManagerFactory.create(this)
        // Create the prefetch request that will contain the deep link that we will prefetch.
        // You should use the exact same url that is used for invoking the inline installs.
        val prefetchRequestBuilder: PrefetchRequest.Builder = PrefetchRequest.newBuilder()
        prefetchRequestBuilder.addPrefetchUrl("<deep-link to prefetch>")
        val prefetchRequest: PrefetchRequest = prefetchRequestBuilder.build()
        // This will have all the same effects as prewarmInlineInstalls.
        // Plus, it will try to prefetch the given deep-link.
        // If done correctly, calling inline install after prefetching the data will result in cache hit and improve latency.
        prewarmManager.prewarmAndPrefetchInlineInstalls(prefetchRequest)
        // [END android_play_inline_installs_prefetch]
    }
}
