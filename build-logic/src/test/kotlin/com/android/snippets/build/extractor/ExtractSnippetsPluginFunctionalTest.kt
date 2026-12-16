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

package com.android.snippets.build.extractor

import java.io.File
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ExtractSnippetsPluginFunctionalTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createSampleProject(): File {
        val root = tempFolder.newFolder("snippets-sample")
        File(root, "settings.gradle.kts").writeText(
            """
            plugins {
                id("com.android.snippets.extract-snippets")
            }
            buildCache {
                local {
                    directory = file("local-build-cache")
                }
            }
            rootProject.name = "sample-root"
            include(":app", ":kmp:shared")
            """.trimIndent()
        )
        File(root, "src/Root.kt").apply {
            parentFile.mkdirs()
            writeText("// [START root_tag]\nval rootOnly = true\n// [END root_tag]\n")
        }
        File(root, "app/build.gradle.kts").apply {
            parentFile.mkdirs()
            writeText("")
        }
        File(root, "app/src/main/a/Sample.kt").apply {
            parentFile.mkdirs()
            writeText("// [START app_a]\nval a = 1\n// [END app_a]\n")
        }
        File(root, "app/src/main/b/Other.kt").apply {
            parentFile.mkdirs()
            writeText("// [START app_b]\nval b = 2\n// [END app_b]\n")
        }
        File(root, "app/src/main/res/icon.png").apply {
            parentFile.mkdirs()
            writeText("// [START ignored_png]\nval png = 1\n// [END ignored_png]\n")
        }
        File(root, "app/build/Generated.kt").apply {
            parentFile.mkdirs()
            writeText("// [START ignored_build]\nval gen = 1\n// [END ignored_build]\n")
        }
        File(root, "app/proguard-rules.pro").writeText(
            "# [START app_pro]\n-keep class com.example.**\n# [END app_pro]\n"
        )
        File(root, "kmp/iosApp/ContentView.swift").apply {
            parentFile.mkdirs()
            writeText("// [START ios_sample]\nstruct ContentView {}\n// [END ios_sample]\n")
        }
        File(root, "kmp/shared/build.gradle.kts").apply {
            parentFile.mkdirs()
            writeText("")
        }
        File(root, "kmp/shared/src/commonMain/Shared.kt").apply {
            parentFile.mkdirs()
            writeText("// [START kmp_shared]\nval shared = true\n// [END kmp_shared]\n")
        }
        return root
    }

    @Test
    fun testSettingsPluginSkipsRootAppliesToSyntheticContainerAndGlobs() {
        val root = createSampleProject()

        val result =
            GradleRunner.create()
                .withProjectDir(root)
                .withPluginClasspath()
                .withArguments("extractSnippets", "--stacktrace")
                .build()

        assertEquals(TaskOutcome.SUCCESS, result.task(":app:extractSnippets")?.outcome)
        assertEquals(TaskOutcome.SUCCESS, result.task(":kmp:extractSnippets")?.outcome)
        assertEquals(TaskOutcome.SUCCESS, result.task(":kmp:shared:extractSnippets")?.outcome)

        assertFalse(File(root, "build/extracted-snippets").exists())
        assertEquals("val a = 1", File(root, "app/build/extracted-snippets/app_a.kt").readText())
        assertEquals("val b = 2", File(root, "app/build/extracted-snippets/app_b.kt").readText())
        assertEquals(
            "-keep class com.example.**",
            File(root, "app/build/extracted-snippets/app_pro.pro").readText(),
        )
        assertFalse(File(root, "app/build/extracted-snippets/ignored_png.png").exists())
        assertFalse(File(root, "app/build/extracted-snippets/ignored_build.kt").exists())
        assertEquals(
            "struct ContentView {}",
            File(root, "kmp/build/extracted-snippets/ios_sample.swift").readText(),
        )
        assertEquals(
            "val shared = true",
            File(root, "kmp/shared/build/extracted-snippets/kmp_shared.kt").readText(),
        )

        val rootTaskFailure =
            GradleRunner.create()
                .withProjectDir(root)
                .withPluginClasspath()
                .withArguments(":extractSnippets")
                .buildAndFail()
        assertTrue(rootTaskFailure.output.contains("Cannot locate tasks that match ':extractSnippets'"))
    }

    @Test
    fun testPropertyConventionsTagAndRepoRelativePackage() {
        val root = createSampleProject()

        val result =
            GradleRunner.create()
                .withProjectDir(root)
                .withPluginClasspath()
                .withArguments(
                    ":app:extractSnippets",
                    "-Ptag=app_a",
                    "-Ppackage=app/src/main/a",
                    "--stacktrace",
                )
                .build()

        assertEquals(TaskOutcome.SUCCESS, result.task(":app:extractSnippets")?.outcome)
        assertEquals("val a = 1", File(root, "app/build/extracted-snippets/app_a.kt").readText())
        assertFalse(File(root, "app/build/extracted-snippets/app_b.kt").exists())
    }

    @Test
    fun testConfigurationCacheStoreAndReuse() {
        val root = createSampleProject()

        val first =
            GradleRunner.create()
                .withProjectDir(root)
                .withPluginClasspath()
                .withArguments("extractSnippets", "--configuration-cache", "--stacktrace")
                .build()
        assertTrue(first.output.contains("Configuration cache entry stored"))

        val second =
            GradleRunner.create()
                .withProjectDir(root)
                .withPluginClasspath()
                .withArguments("extractSnippets", "--configuration-cache", "--stacktrace")
                .build()
        assertTrue(second.output.contains("Reusing configuration cache"))
    }

    @Test
    fun testBuildCacheRestoresOutputs() {
        val root = createSampleProject()

        val first =
            GradleRunner.create()
                .withProjectDir(root)
                .withPluginClasspath()
                .withArguments(":app:extractSnippets", "--build-cache", "--stacktrace")
                .build()
        assertEquals(TaskOutcome.SUCCESS, first.task(":app:extractSnippets")?.outcome)
        val outDir = File(root, "app/build/extracted-snippets")
        assertTrue(File(outDir, "app_a.kt").exists())

        outDir.deleteRecursively()

        val second =
            GradleRunner.create()
                .withProjectDir(root)
                .withPluginClasspath()
                .withArguments(":app:extractSnippets", "--build-cache", "--stacktrace")
                .build()
        assertEquals(TaskOutcome.FROM_CACHE, second.task(":app:extractSnippets")?.outcome)
        assertEquals("val a = 1", File(outDir, "app_a.kt").readText())
    }
}
