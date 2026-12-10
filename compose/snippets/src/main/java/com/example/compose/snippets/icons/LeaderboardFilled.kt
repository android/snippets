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
public val LeaderboardFilled: ImageVector
  get() {
    if (_LeaderboardFilled != null) {
      return _LeaderboardFilled!!
    }
    _LeaderboardFilled =
      ImageVector.Builder(
          name = "leaderboard",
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
            moveTo(2f, 21f)
            verticalLineTo(9f)
            horizontalLineTo(7.5f)
            verticalLineTo(21f)
            horizontalLineTo(2f)
            close()
            moveToRelative(7.25f, 0f)
            verticalLineTo(3f)
            horizontalLineToRelative(5.5f)
            verticalLineTo(21f)
            horizontalLineTo(9.25f)
            close()
            moveToRelative(7.25f, 0f)
            verticalLineTo(11f)
            horizontalLineTo(22f)
            verticalLineTo(21f)
            horizontalLineTo(16.5f)
            close()
          }
        }
        .build()
    return _LeaderboardFilled!!
  }

private var _LeaderboardFilled: ImageVector? = null
