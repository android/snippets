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

package com.example.snippets.ai

import android.content.Context
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel
import java.io.File

// [START android_litert_runtime_skill_memory_options]
fun stageModelAsset(
    context: Context,
    assetName: String = "model.tflite",
    version: String = "v1"
): File =
    File(context.noBackupFilesDir, "$version-$assetName").also { file ->
        if (!file.isFile) {
            context.noBackupFilesDir.listFiles()?.forEach {
                if (it.name.endsWith("-$assetName")) it.delete()
            }
            val tmp = File("${file.path}.tmp")
            context.assets.open(assetName).use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            }
            check(tmp.renameTo(file))
        }
    }

fun memoryOptions(
    context: Context,
    accelerator: Accelerator = Accelerator.CPU,
    assetName: String = "model.tflite",
    version: String = "v1"
): CompiledModel.Options =
    CompiledModel.Options(accelerator).apply {
        val prefix = "$assetName-"
        val cache = File(context.codeCacheDir, "$prefix$version.xnnpack_cache")
        context.codeCacheDir.listFiles()?.forEach {
            if (it.name.startsWith(prefix) && it.name.endsWith(".xnnpack_cache") && it != cache) {
                it.delete()
            }
        }
        cpuOptions = CompiledModel.CpuOptions(
            numThreads = 4, xnnPackFlags = 0x23, xnnPackWeightCachePath = cache.path
        )
    }
// [END android_litert_runtime_skill_memory_options]
