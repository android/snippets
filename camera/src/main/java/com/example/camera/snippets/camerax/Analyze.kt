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

package com.example.camera.snippets.camerax

import android.content.Context
import android.hardware.HardwareBuffer
import android.os.Build
import android.util.Size
import androidx.annotation.RequiresApi
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SessionConfig
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.Executor

// [START android_camerax_analyze_bind]
suspend fun bindAnalysis(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    analysisExecutor: Executor,
    surfaceProvider: Preview.SurfaceProvider,
) {
    val cameraProvider = ProcessCameraProvider.awaitInstance(context)

    // Pair 1280x720 with a 16:9 AspectRatioStrategy so CameraX selects
    // 16:9 candidates before applying ResolutionStrategy.
    val resolutionSelector = ResolutionSelector.Builder()
        .setAspectRatioStrategy(
            AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
        )
        .setResolutionStrategy(
            ResolutionStrategy(
                Size(1280, 720),
                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
            )
        )
        .build()

    val imageAnalysis = ImageAnalysis.Builder()
        .setResolutionSelector(resolutionSelector)
        // Non-blocking mode drops stale frames so Preview stays smooth
        // when frame processing takes longer than the frame interval.
        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
        .build()

    imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
        try {
            // Apply rotationDegrees so coordinates stay upright without
            // spending CPU cycles rotating the pixel buffer.
            val rotationDegrees = imageProxy.imageInfo.rotationDegrees
            processFrame(imageProxy, rotationDegrees)
        } finally {
            // Closing ImageProxy returns the buffer to CameraX so new
            // frames keep arriving. Never close imageProxy.image directly.
            imageProxy.close()
        }
    }

    val preview = Preview.Builder().build()
    preview.setSurfaceProvider(surfaceProvider)

    // Bundling both use cases in one SessionConfig keeps preview and
    // analysis synchronized within the same camera capture session.
    val sessionConfig = SessionConfig(preview, imageAnalysis)
    cameraProvider.bindToLifecycle(
        lifecycleOwner,
        CameraSelector.DEFAULT_BACK_CAMERA,
        sessionConfig,
    )
}
// [END android_camerax_analyze_bind]

private fun analyzeFramesOnGpu(
    cameraProvider: ProcessCameraProvider,
    analysisExecutor: Executor,
) {
    // [START android_camerax_analyze_gpu]
    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
    val cameraInfo = cameraProvider.getCameraInfo(cameraSelector)
    val capabilities = ImageAnalysis.getImageAnalysisCapabilities(cameraInfo)

    // PRIVATE format isn't available on every device, so check capability
    // before configuring it and fall back to YUV_420_888 for CPU access.
    val useGpuBuffer = capabilities.isOutputFormatSupported(
        ImageAnalysis.OUTPUT_IMAGE_FORMAT_PRIVATE
    )
    val outputFormat = if (useGpuBuffer) {
        ImageAnalysis.OUTPUT_IMAGE_FORMAT_PRIVATE
    } else {
        ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888
    }

    val imageAnalysis = ImageAnalysis.Builder()
        .setOutputImageFormat(outputFormat)
        .build()

    imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
        try {
            // Guard on useGpuBuffer because YUV_420_888 images on API 28+
            // also return a HardwareBuffer. Close HardwareBuffer before
            // ImageProxy so native memory isn't leaked.
            if (
                useGpuBuffer &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
            ) {
                val hardwareBuffer = imageProxy.hardwareBuffer
                if (hardwareBuffer != null) {
                    try {
                        // Process on the GPU to avoid a CPU readback copy.
                        processHardwareBuffer(hardwareBuffer)
                    } finally {
                        hardwareBuffer.close()
                    }
                }
            } else {
                processYuvPlanes(imageProxy)
            }
        } finally {
            // Close ImageProxy after HardwareBuffer so CameraX can deliver
            // new frames even if processing throws.
            imageProxy.close()
        }
    }
    // [END android_camerax_analyze_gpu]
}

private fun processFrame(imageProxy: ImageProxy, rotationDegrees: Int) {
    // Analyze the frame here.
}

@RequiresApi(Build.VERSION_CODES.Q)
private fun processHardwareBuffer(hardwareBuffer: HardwareBuffer) {
    // Run GPU inference on the HardwareBuffer here.
}

private fun processYuvPlanes(imageProxy: ImageProxy) {
    // Read the YUV planes here.
}
