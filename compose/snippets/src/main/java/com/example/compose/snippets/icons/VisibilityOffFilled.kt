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

package com.example.compose.snippets.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

@Suppress("CheckReturnValue")
public val VisibilityOffFilled: ImageVector
  get() {
    if (_VisibilityOffFilled != null) {
      return _VisibilityOffFilled!!
    }
    _VisibilityOffFilled =
      ImageVector.Builder(
          name = "visibility_off",
          defaultWidth = 24.dp,
          defaultHeight = 24.dp,
          viewportWidth = 24f,
          viewportHeight = 24f,
        )
        .apply {
          path(
            fill = SolidColor(Color.Black),
            fillAlpha = 1f,
            stroke = null,
            strokeAlpha = 1f,
            strokeLineWidth = 1f,
            strokeLineCap = StrokeCap.Butt,
            strokeLineJoin = StrokeJoin.Bevel,
            strokeLineMiter = 1f,
            pathFillType = PathFillType.Companion.NonZero,
          ) {
            moveTo(19.8f, 22.6f)
            lineTo(15.6f, 18.45f)
            quadToRelative(-0.88f, 0.28f, -1.76f, 0.41f)
            reflectiveQuadTo(12f, 19f)
            quadTo(8.23f, 19f, 5.28f, 16.91f)
            reflectiveQuadTo(1f, 11.5f)
            quadTo(1.53f, 10.17f, 2.33f, 9.04f)
            reflectiveQuadTo(4.15f, 7f)
            lineTo(1.4f, 4.2f)
            lineTo(2.8f, 2.8f)
            lineTo(21.2f, 21.2f)
            lineToRelative(-1.4f, 1.4f)
            close()
            moveTo(12f, 16f)
            quadToRelative(0.28f, 0f, 0.51f, -0.03f)
            reflectiveQuadToRelative(0.51f, -0.1f)
            lineToRelative(-5.4f, -5.4f)
            quadToRelative(-0.07f, 0.28f, -0.1f, 0.51f)
            quadTo(7.5f, 11.23f, 7.5f, 11.5f)
            quadToRelative(0f, 1.88f, 1.31f, 3.19f)
            reflectiveQuadTo(12f, 16f)
            close()
            moveToRelative(7.3f, 0.45f)
            lineTo(16.13f, 13.3f)
            quadTo(16.3f, 12.88f, 16.4f, 12.44f)
            reflectiveQuadTo(16.5f, 11.5f)
            quadToRelative(0f, -1.88f, -1.31f, -3.19f)
            reflectiveQuadTo(12f, 7f)
            quadTo(11.5f, 7f, 11.06f, 7.1f)
            reflectiveQuadTo(10.2f, 7.4f)
            lineTo(7.65f, 4.85f)
            quadTo(8.68f, 4.42f, 9.75f, 4.21f)
            reflectiveQuadTo(12f, 4f)
            quadToRelative(3.78f, 0f, 6.73f, 2.09f)
            reflectiveQuadTo(23f, 11.5f)
            quadToRelative(-0.57f, 1.47f, -1.51f, 2.74f)
            reflectiveQuadTo(19.3f, 16.45f)
            close()
            moveToRelative(-4.63f, -4.6f)
            lineToRelative(-3f, -3f)
            quadToRelative(0.7f, -0.13f, 1.29f, 0.11f)
            reflectiveQuadToRelative(1.01f, 0.69f)
            reflectiveQuadToRelative(0.61f, 1.04f)
            quadToRelative(0.19f, 0.59f, 0.09f, 1.16f)
            close()
          }
        }
        .build()
    return _VisibilityOffFilled!!
  }

private var _VisibilityOffFilled: ImageVector? = null
