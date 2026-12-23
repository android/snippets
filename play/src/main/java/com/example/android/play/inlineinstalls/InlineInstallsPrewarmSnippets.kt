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

package com.example.android.play.inlineinstalls

import android.content.Context
import com.google.android.play.core.prewarminlineinstalls.service.PrefetchRequest
import com.google.android.play.core.prewarminlineinstalls.service.PrewarmManagerFactory

class InlineInstallsPrewarmSnippets {

    fun prewarmInlineInstalls(context: Context) {
        // [START android_play_inline_installs_prewarm]
        // Initialize a PrewarmManager with the application Context.
        val prewarmManager = PrewarmManagerFactory.create(context.applicationContext)
        // Calling prewarmInlineInstalls() binds to the Play Store.
        // The bind makes a best-effort attempt to keep the Play Store alive for
        // ~5 minutes (this duration may change at any time without prior notice).
        prewarmManager.prewarmInlineInstalls()
        // [END android_play_inline_installs_prewarm]
    }

    fun prefetchInlineInstalls(context: Context) {
        // [START android_play_inline_installs_prefetch]
        // Initialize a PrewarmManager with the application Context.
        val prewarmManager = PrewarmManagerFactory.create(context.applicationContext)
        // Create the PrefetchRequest with the deep link to prefetch.
        // Use the exact same URL that you use to invoke inline installs.
        val prefetchRequest = PrefetchRequest.newBuilder()
            .addPrefetchUrl("<deep link to prefetch>")
            .build()
        // This has all the same effects as prewarmInlineInstalls(), plus it
        // attempts to prefetch the given deep link. Calling inline install after
        // prefetching can result in a cache hit and improve latency.
        prewarmManager.prewarmAndPrefetchInlineInstalls(prefetchRequest)
        // [END android_play_inline_installs_prefetch]
    }
}
