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
import com.google.ai.edge.litert.TensorBuffer
import com.google.ai.edge.litert.support.image.TensorImage
import com.google.ai.edge.litert.support.tensorbuffer.TensorBufferFloat
import java.io.File
import kotlin.math.abs

fun runWithDefaultSignatureBuffers(
    model: CompiledModel,
    inputs: MutableList<TensorBuffer>,
    outputs: MutableList<TensorBuffer>
) {
    // [START android_litert_runtime_skill_signature_buffers_and_run]
    inputs += model.createInputBuffers("serving_default")
    outputs += model.createOutputBuffers("serving_default")
    model.run(inputs, outputs, "serving_default")
    // [END android_litert_runtime_skill_signature_buffers_and_run]
}

// [START android_litert_runtime_skill_migration_golden_output]
// Before the dependency swap: record the legacy app's output for one fixed
// input, one value per line.
fun writeGoldenOutput(file: File, output: FloatArray) {
    file.writeText(output.joinToString("\n"))
}

// After the migration: compare the migrated output with the recorded one.
// A difference smaller than 1e-3 passes for outputs of order 1.
fun maxAbsDifference(golden: FloatArray, migrated: FloatArray): Float {
    check(golden.size == migrated.size) { "Size ${migrated.size} != ${golden.size}" }
    return golden.indices.maxOf { abs(golden[it] - migrated[it]) }
}

// The golden file is an asset of the test APK: pass
// InstrumentationRegistry.getInstrumentation().context, not targetContext,
// whose assets throw FileNotFoundException for it.
fun readGoldenOutput(testContext: Context, path: String = "golden/output.txt"): FloatArray =
    testContext.assets.open(path).bufferedReader().use { reader ->
        reader.readLines().filter { it.isNotBlank() }.map { it.toFloat() }.toFloatArray()
    }
// [END android_litert_runtime_skill_migration_golden_output]

// [START android_litert_runtime_skill_migration_load_labels]
// Replaces FileUtil.loadLabels in an app that drops the Support library.
fun loadLabels(context: Context, name: String = "labels.txt"): List<String> =
    context.assets.open(name).bufferedReader().use { it.readLines() }
// [END android_litert_runtime_skill_migration_load_labels]

// [START android_litert_runtime_skill_migration_gpu_cpu_options]
// Replaces GpuDelegate: the CPU runs the operators that the GPU doesn't
// support, as it did with the delegate. Keep the CPU fallback of Step 3 for a
// model that the GPU can't compile at all.
val gpuWithCpuFallback = CompiledModel.Options(Accelerator.GPU, Accelerator.CPU)
// [END android_litert_runtime_skill_migration_gpu_cpu_options]

// [START android_litert_runtime_skill_migration_cpu_threads]
// Replaces Interpreter.Options.setNumThreads. Create new options; never change
// the shared CompiledModel.Options.CPU.
fun cpuOptionsWithThreads(numThreads: Int): CompiledModel.Options =
    CompiledModel.Options(Accelerator.CPU).apply {
        cpuOptions = CompiledModel.CpuOptions(numThreads = numThreads)
    }
// [END android_litert_runtime_skill_migration_cpu_threads]

// [START android_litert_runtime_skill_migration_input_shape_and_bytes]
// Replaces interpreter.getInputTensor(0).shape() for float tensors. Look the
// tensor up by its signature name; this throws for uint8 tensors.
fun inputShape(model: CompiledModel, inputName: String): List<Int>? =
    model.getInputTensorType(inputName).layout?.dimensions

// Replaces interpreter.getInputTensor(0).numBytes() for any element type.
fun inputSizeBytes(model: CompiledModel, inputName: String, signature: String): Int =
    model.getInputBufferRequirements(inputName, signature).bufferSize
// [END android_litert_runtime_skill_migration_input_shape_and_bytes]

// [START android_litert_runtime_skill_migration_run_signature]
// Replaces interpreter.runSignature(mapOf("args_0" to input),
// mapOf("output_0" to output), "serving_default") for a signature with one
// input and one output, on both runtimes. The Classifier helper of Step 2 of
// the skill creates its buffers once in init with
// model.createInputBuffers(signature) and model.createOutputBuffers(signature),
// and calls this from infer.
fun runSignature(
    model: CompiledModel,
    signature: String,
    inputs: List<TensorBuffer>,
    outputs: List<TensorBuffer>,
    input: FloatArray
): FloatArray {
    inputs[0].writeFloat(input)
    model.run(inputs, outputs, signature)
    return outputs[0].readFloat()
}
// [END android_litert_runtime_skill_migration_run_signature]

// [START android_litert_runtime_skill_migration_named_signature_buffers]
// Bundled runtime only, for a signature with more than one input or output:
// create each buffer by its signature name, once. Never use the map overload
// of run on the Google Play services runtime, where it aborts with litert-api
// 2.3.0; change it to the List overload when the app moves to that runtime.
fun createSignatureBuffers(
    model: CompiledModel,
    signature: String,
    inputNames: List<String>,
    outputNames: List<String>
): Pair<Map<String, TensorBuffer>, Map<String, TensorBuffer>> =
    inputNames.associateWith { model.createInputBuffer(it, signature) } to
        outputNames.associateWith { model.createOutputBuffer(it, signature) }

// Then, for every call: model.run(inputs, outputs, signature)
// [END android_litert_runtime_skill_migration_named_signature_buffers]

// [START android_litert_runtime_skill_migration_support_image]
// Replaces the Support library's Model class. ImageProcessor and TensorImage
// stay; the processed image goes into the CompiledModel buffers directly, and
// the scores pair with the labels without TensorLabel.
fun runWithSupportImage(
    model: CompiledModel,
    inputs: List<TensorBuffer>,
    outputs: List<TensorBuffer>,
    image: TensorImage,
    inputElementCount: Int,
    labels: List<String>
): Map<String, Float> {
    // A uint8 image (one that skipped NormalizeOp) in a float input yields NaN or infinity.
    val pixels = (image.tensorBuffer as? TensorBufferFloat)?.floatArray
        ?: error("Normalize the image to float first")
    // writeFloat accepts a shorter array without an error.
    check(pixels.size == inputElementCount) { "Input size ${pixels.size}" }
    inputs[0].writeFloat(pixels)
    model.run(inputs, outputs)
    return labels.zip(outputs[0].readFloat().toList()).toMap()
}
// [END android_litert_runtime_skill_migration_support_image]
