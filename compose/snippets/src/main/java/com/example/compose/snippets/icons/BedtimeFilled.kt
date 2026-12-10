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
public val BedtimeFilled: ImageVector
  get() {
    if (_BedtimeFilled != null) {
      return _BedtimeFilled!!
    }
    _BedtimeFilled =
      ImageVector.Builder(
          name = "bedtime",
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
            moveTo(12.1f, 22f)
            quadTo(10f, 22f, 8.16f, 21.2f)
            quadTo(6.33f, 20.4f, 4.96f, 19.04f)
            reflectiveQuadTo(2.8f, 15.84f)
            reflectiveQuadTo(2f, 11.9f)
            quadTo(2f, 8.25f, 4.33f, 5.46f)
            reflectiveQuadTo(10.25f, 2f)
            quadTo(9.8f, 4.47f, 10.53f, 6.84f)
            reflectiveQuadToRelative(2.5f, 4.14f)
            reflectiveQuadToRelative(4.14f, 2.5f)
            reflectiveQuadTo(22f, 13.75f)
            quadToRelative(-0.65f, 3.6f, -3.45f, 5.93f)
            reflectiveQuadTo(12.1f, 22f)
            close()
          }
        }
        .build()
    return _BedtimeFilled!!
  }

private var _BedtimeFilled: ImageVector? = null
