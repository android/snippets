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

package com.example.compose.preview.generator

import android.os.Build
import androidx.compose.runtime.Composable
import com.example.compose.preview.wasm.registry.CenteredBox
import com.example.compose.preview.wasm.registry.EdgeToEdgeBox
import com.example.compose.preview.wasm.registry.PreviewFrame
import com.example.compose.snippets.graphics.GraphicsBrushCanvasUsage
import com.example.compose.snippets.graphics.GraphicsBrushColorStopUsage
import com.example.compose.snippets.graphics.GraphicsBrushSize
import com.example.compose.snippets.graphics.GraphicsBrushSizeRadialGradientAfter
import com.example.compose.snippets.graphics.GraphicsBrushSizeRadialGradientBefore
import com.example.compose.snippets.graphics.ShaderBrushExample

/**
 * Snippets that get a static screenshot on DAC (the `compose_static_preview` macro) but no
 * interactive preview, keyed by region tag.
 *
 * Use it for snippets with nothing to try: no state, gesture or animation. They're rendered with
 * Roborazzi on Android (Robolectric) only, so they don't need to compile for Kotlin/Wasm and can
 * use Android-only APIs such as AGSL `RuntimeShader`. [PreviewScreenshotTest] renders them with the
 * same theme and wrappers as `SnippetRegistry`, into the same `screenshots/<region_tag>.png`, so
 * static and interactive previews look the same. A region tag belongs in one registry, not both.
 */
object StaticSnippetRegistry {
    val snippets: Map<String, @Composable () -> Unit> = mapOf(
        // Brush: gradients and shaders (graphics/BrushExampleSnippets.kt).
        "android_compose_brush_basic_canvas" to { CenteredBox { GraphicsBrushCanvasUsage() } },
        "android_compose_brush_color_stop" to { CenteredBox { GraphicsBrushColorStopUsage() } },
        "android_compose_graphics_brush_size" to { CenteredBox { GraphicsBrushSize() } },
        // These fill the whole frame, so its wide shape shows where the radial gradient ends.
        "android_compose_graphics_brush_size_radial_before" to {
            EdgeToEdgeBox { GraphicsBrushSizeRadialGradientBefore() }
        },
        "android_compose_graphics_brush_size_radial_after" to {
            EdgeToEdgeBox { GraphicsBrushSizeRadialGradientAfter() }
        },
        // AGSL RuntimeShader needs Android 13+. Fail the screenshot rather than capture an empty
        // frame if the Robolectric SDK (PreviewRobolectricSdk) is ever lowered below that.
        "android_compose_brush_custom_shader_usage" to {
            CenteredBox {
                check(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    "android_compose_brush_custom_shader_usage needs API 33+ for RuntimeShader, " +
                        "but the screenshot test runs on API ${Build.VERSION.SDK_INT}"
                }
                ShaderBrushExample()
            }
        },
    )

    /** Frames for static snippets that don't fit `DefaultPreviewFrame`, as in `SnippetPreviewFrames`. */
    val frames: Map<String, PreviewFrame> = mapOf(
        // Brush snippets draw 200dp squares and circles, taller than the default 216dp frame. The
        // radial gradients and the shader fill their width, so they use the same size to keep the
        // page consistent.
        "android_compose_brush_basic_canvas" to PreviewFrame(512, 288),
        "android_compose_brush_color_stop" to PreviewFrame(512, 288),
        "android_compose_graphics_brush_size" to PreviewFrame(512, 288),
        "android_compose_graphics_brush_size_radial_before" to PreviewFrame(512, 288),
        "android_compose_graphics_brush_size_radial_after" to PreviewFrame(512, 288),
        "android_compose_brush_custom_shader_usage" to PreviewFrame(512, 288),
    )
}
