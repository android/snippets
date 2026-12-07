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
public val AccountBoxFilled: ImageVector
  get() {
    if (_AccountBoxFilled != null) {
      return _AccountBoxFilled!!
    }
    _AccountBoxFilled =
      ImageVector.Builder(
          name = "account_box",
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
            moveTo(14.48f, 11.98f)
            quadTo(15.5f, 10.95f, 15.5f, 9.5f)
            reflectiveQuadTo(14.48f, 7.02f)
            reflectiveQuadTo(12f, 6f)
            reflectiveQuadTo(9.53f, 7.02f)
            reflectiveQuadTo(8.5f, 9.5f)
            reflectiveQuadToRelative(1.03f, 2.47f)
            reflectiveQuadTo(12f, 13f)
            reflectiveQuadToRelative(2.48f, -1.03f)
            close()
            moveTo(5f, 21f)
            quadTo(4.18f, 21f, 3.59f, 20.41f)
            reflectiveQuadTo(3f, 19f)
            verticalLineTo(5f)
            quadTo(3f, 4.17f, 3.59f, 3.59f)
            reflectiveQuadTo(5f, 3f)
            horizontalLineTo(19f)
            quadToRelative(0.83f, 0f, 1.41f, 0.59f)
            reflectiveQuadTo(21f, 5f)
            verticalLineTo(19f)
            quadToRelative(0f, 0.82f, -0.59f, 1.41f)
            reflectiveQuadTo(19f, 21f)
            horizontalLineTo(5f)
            close()
            moveTo(5f, 19f)
            horizontalLineTo(19f)
            quadToRelative(0f, -0.07f, 0f, -0.57f)
            reflectiveQuadToRelative(0f, -0.57f)
            quadTo(17.65f, 16.52f, 15.86f, 15.76f)
            reflectiveQuadTo(12f, 15f)
            quadTo(9.93f, 15f, 8.14f, 15.76f)
            reflectiveQuadTo(5f, 17.85f)
            quadToRelative(0f, 0.07f, 0f, 0.57f)
            reflectiveQuadTo(5f, 19f)
            close()
          }
        }
        .build()
    return _AccountBoxFilled!!
  }

private var _AccountBoxFilled: ImageVector? = null
