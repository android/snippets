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
import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Unit test suite for SnippetExtractor and ExtractSnippetsTask, verifying region tag parsing,
 * exclusion blocks, delimiter stripping, indentation normalization, binary skipping, and collision handling.
 */
class ExtractSnippetsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun testRegionTagRegex() {
        val validTags = listOf("foo", "foo1BAR", "foo_bar", "foo-bar", "android_compose_sample")
        val invalidTags = listOf("foo@bar", "foo bar", "foo#bar", "foo:bar")

        val tagRegex = Regex("""^[\w_\-]+$""")
        for (tag in validTags) {
            assertTrue("Expected '$tag' to be valid", tagRegex.matches(tag))
        }
        for (tag in invalidTags) {
            assertTrue("Expected '$tag' to be invalid", !tagRegex.matches(tag))
        }
    }

    @Test
    fun testRegionTagStartPatterns() {
        val samples =
            listOf(
                "// [START foo]" to "foo",
                "/* [START foo_bar] */" to "foo_bar",
                "<!-- [START xml_tag] -->" to "xml_tag",
                "# [START python_tag]" to "python_tag",
                "  // [START nested-tag]  " to "nested-tag",
            )

        for ((input, expectedTag) in samples) {
            val match = SnippetExtractor.START_TAG_REGEX.find(input)
            assertNotNull("Expected START match for: $input", match)
            assertEquals(expectedTag, match!!.groupValues[1])
        }
    }

    @Test
    fun testRegionTagEndPatterns() {
        val samples =
            listOf(
                "// [END foo]" to "foo",
                "/* [END foo_bar] */" to "foo_bar",
                "<!-- [END xml_tag] -->" to "xml_tag",
                "# [END python_tag]" to "python_tag",
                "  // [END nested-tag]  " to "nested-tag",
            )

        for ((input, expectedTag) in samples) {
            val match = SnippetExtractor.END_TAG_REGEX.find(input)
            assertNotNull("Expected END match for: $input", match)
            assertEquals(expectedTag, match!!.groupValues[1])
        }
    }

    @Test
    fun testBasicRegionExtraction() {
        val code =
            """
            package com.example
            
            // [START basic_sample]
            fun helloWorld() {
                println("Hello, World!")
            }
            // [END basic_sample]
            
            fun otherCode() {}
            """.trimIndent()

        val snippet = SnippetExtractor.parseRegion(code, "basic_sample")
        val expected =
            """
            fun helloWorld() {
                println("Hello, World!")
            }
            """.trimIndent()

        assertEquals(expected, snippet)
    }

    /**
     * Tests nested and overlapping regions with inner delimiter stripping.
     */
    @Test
    fun testCanonicalNestedAndOverlappingRegions() {
        val text =
            """
            one
            abc [START foo] def
            two
            ghi [START bar] jkl
            three
            mno [END bar]
            four
            [END foo] pqr
            five
            """.trimIndent()

        val fooSnippet = SnippetExtractor.parseRegion(text, "foo")
        val barSnippet = SnippetExtractor.parseRegion(text, "bar")

        assertEquals("two\nthree\nfour", fooSnippet)
        assertEquals("three", barSnippet)
    }

    @Test
    fun testExclusionBlockWithKotlinEllipsisComment() {
        val code =
            """
            // [START sample_with_exclude]
            fun calculate(): Int {
                // [START_EXCLUDE]
                val helper = InternalHelper()
                helper.init()
                // [END_EXCLUDE]
                return 42
            }
            // [END sample_with_exclude]
            """.trimIndent()

        val snippet = SnippetExtractor.parseRegion(code, "sample_with_exclude")
        val expected =
            """
            fun calculate(): Int {
                // ...
                return 42
            }
            """.trimIndent()

        assertEquals(expected, snippet)
    }

    @Test
    fun testExclusionBlockWithXmlEllipsisMatchesDocSiteAndWarns() {
        val code =
            """
            <!-- [START xml_sample] -->
            <FrameLayout xmlns:android="http://schemas.android.com/apk/res/android">
                <!-- [START_EXCLUDE] -->
                <View android:id="@+id/internal_view" />
                <!-- [END_EXCLUDE] -->
                <TextView android:text="Hello" />
            </FrameLayout>
            <!-- [END xml_sample] -->
            """.trimIndent()

        val warnings = mutableListOf<String>()
        val snippet = SnippetExtractor.parseRegion(code, "xml_sample") { warnings.add(it) }
        val expected =
            """
            <FrameLayout xmlns:android="http://schemas.android.com/apk/res/android">
                <!-- ...
                <TextView android:text="Hello" />
            </FrameLayout>
            """.trimIndent()

        assertEquals(expected, snippet)
        assertEquals(1, warnings.size)
        assertTrue(warnings[0].contains("consider [START_EXCLUDE silent]"))
    }

    @Test
    fun testExclusionBlockWithBlockCommentMatchesDocSiteAndWarns() {
        val code =
            """
            /* [START block_comment_sample] */
            int process() {
                /* [START_EXCLUDE] */
                secret_init();
                /* [END_EXCLUDE] */
                return 1;
            }
            /* [END block_comment_sample] */
            """.trimIndent()

        val warnings = mutableListOf<String>()
        val snippet = SnippetExtractor.parseRegion(code, "block_comment_sample") { warnings.add(it) }
        val expected =
            """
            int process() {
                /* ...
                return 1;
            }
            """.trimIndent()

        assertEquals(expected, snippet)
        assertEquals(1, warnings.size)
        assertTrue(warnings[0].contains("consider [START_EXCLUDE silent]"))
    }

    @Test
    fun testLineCommentExcludeAfterStringWithSlashStarDoesNotWarn() {
        val code =
            """
            // [START glob_sample]
            include("src/*") // [START_EXCLUDE]
            exclude("build/*")
            // [END_EXCLUDE]
            println("done")
            // [END glob_sample]
            """.trimIndent()

        val warnings = mutableListOf<String>()
        val snippet = SnippetExtractor.parseRegion(code, "glob_sample") { warnings.add(it) }
        val expected = "include(\"src/*\") // ...\nprintln(\"done\")"

        assertEquals(expected, snippet)
        assertEquals(0, warnings.size)
    }

    @Test
    fun testExclusionBlockWithPythonEllipsisComment() {
        val code =
            """
            # [START py_sample]
            def process():
                # [START_EXCLUDE]
                setup_environment()
                # [END_EXCLUDE]
                return True
            # [END py_sample]
            """.trimIndent()

        val snippet = SnippetExtractor.parseRegion(code, "py_sample")
        val expected =
            """
            def process():
                # ...
                return True
            """.trimIndent()

        assertEquals(expected, snippet)
    }

    @Test
    fun testSilentExclusionBlock() {
        val code =
            """
            // [START silent_exclude_sample]
            class Service {
                // [START_EXCLUDE silent]
                private val secretKey = "12345"
                // [END_EXCLUDE]
                fun execute() {}
            }
            // [END silent_exclude_sample]
            """.trimIndent()

        val snippet = SnippetExtractor.parseRegion(code, "silent_exclude_sample")
        val expected =
            """
            class Service {
                fun execute() {}
            }
            """.trimIndent()

        assertEquals(expected, snippet)
    }

    @Test
    fun testDelimiterStrippingFromEnclosingRegion() {
        val code =
            """
            // [START outer_tag]
            fun outerFunction() {
                // [START inner_tag]
                println("Inside inner")
                // [END inner_tag]
            }
            // [END outer_tag]
            """.trimIndent()

        val outerSnippet = SnippetExtractor.parseRegion(code, "outer_tag")
        val expectedOuter =
            """
            fun outerFunction() {
                println("Inside inner")
            }
            """.trimIndent()

        assertEquals(expectedOuter, outerSnippet)
    }

    /**
     * Tests indentation normalization removing common leading whitespace.
     */
    @Test
    fun testIndentationNormalizationAuto() {
        val indentedCode =
            """
                // [START indented_sample]
                val a = 1
                val b = 2
                if (a < b) {
                    println(a)
                }
                // [END indented_sample]
            """.trimIndent()

        val snippet = SnippetExtractor.parseRegion(indentedCode, "indented_sample")
        val expected =
            """
            val a = 1
            val b = 2
            if (a < b) {
                println(a)
            }
            """.trimIndent()

        assertEquals(expected, snippet)
    }

    @Test
    fun testMultipleRegionsInOneFile() {
        val code =
            """
            package com.example
            
            // [START region_one]
            fun first() = 1
            // [END region_one]
            
            fun intermediate() = 0
            
            // [START region_two]
            fun second() = 2
            // [END region_two]
            """.trimIndent()

        val regions = SnippetExtractor.extractRegions(code.split("\n"))
        assertEquals(2, regions.size)
        assertEquals("fun first() = 1", regions["region_one"])
        assertEquals("fun second() = 2", regions["region_two"])
    }

    @Test
    fun testUnclosedExcludeInOneRegionDoesNotCorruptSubsequentRegions() {
        val code =
            """
            // [START first_region]
            val visibleInFirst = 1
            // [START_EXCLUDE]
            val hiddenAtEnd = 2
            // [END first_region]

            // [START second_region]
            val visibleInSecond = 3
            // [END second_region]
            """.trimIndent()

        val warnings = mutableListOf<String>()
        val regions = SnippetExtractor.extractRegions(code.lines(), onWarning = { warnings.add(it) })

        assertEquals("val visibleInFirst = 1\n// ...", regions["first_region"])
        assertEquals("val visibleInSecond = 3", regions["second_region"])
        assertEquals(1, warnings.size)
        assertTrue(warnings[0].contains("unclosed [START_EXCLUDE] block"))
    }

    @Test
    fun testExcludeTagInKdocOutsideRegionIsIgnored() {
        val code =
            """
            /**
             * Excluded from public docs via `[START_EXCLUDE silent]`.
             */
            fun helper() {}

            // [START after_kdoc]
            val visible = 42
            // [END after_kdoc]
            """.trimIndent()

        val warnings = mutableListOf<String>()
        val regions = SnippetExtractor.extractRegions(code.lines(), onWarning = { warnings.add(it) })

        assertEquals("val visible = 42", regions["after_kdoc"])
        assertEquals(0, warnings.size)
    }

    @Test
    fun testNonExistentTagReturnsNull() {
        val code =
            """
            // [START some_tag]
            val x = 10
            // [END some_tag]
            """.trimIndent()

        val snippet = SnippetExtractor.parseRegion(code, "non_existent_tag")
        assertNull(snippet)
    }

    @Test
    fun testParseRegionWithWindowsCrlfLineEndings() {
        val code = "// [START crlf_sample]\r\nfun crlf() {\r\n    println(\"CRLF\")\r\n}\r\n// [END crlf_sample]\r\n"
        val snippet = SnippetExtractor.parseRegion(code, "crlf_sample")
        val expected = "fun crlf() {\n    println(\"CRLF\")\n}"
        assertEquals(expected, snippet)
    }

    @Test
    fun testWarningReportingForUnclosedTag() {
        val code =
            """
            // [START unclosed_tag]
            fun something() = true
            """.trimIndent()

        val warnings = mutableListOf<String>()
        SnippetExtractor.parseRegion(code, "unclosed_tag", onWarning = { warnings.add(it) })
        assertEquals(1, warnings.size)
        assertTrue(warnings[0].contains("unclosed region tag '[START unclosed_tag]'"))
    }

    @Test
    fun testWarningReportingForUnclosedExclude() {
        val code =
            """
            // [START tag]
            fun calculate(): Int {
                // [START_EXCLUDE]
                return 0
            // [END tag]
            """.trimIndent()

        val warnings = mutableListOf<String>()
        SnippetExtractor.parseRegion(code, "tag", onWarning = { warnings.add(it) })
        assertEquals(1, warnings.size)
        assertTrue(warnings[0].contains("unclosed [START_EXCLUDE] block"))
    }

    @Test
    fun testEndExcludeAndEndRegionOnSameLine() {
        val code =
            """
            // [START my_tag]
            val a = 1
            // [START_EXCLUDE]
            val b = 2
            // [END_EXCLUDE] // [END my_tag]
            """.trimIndent()

        val warnings = mutableListOf<String>()
        val snippet = SnippetExtractor.parseRegion(code, "my_tag", onWarning = { warnings.add(it) })
        assertEquals("val a = 1\n// ...", snippet)
        assertEquals(0, warnings.size)
    }

    @Test
    fun testAnyDelimiterRegexRequiresTagName() {
        // Bare [START] or [END] without a tag name should not be treated as a valid delimiter
        assertFalse(SnippetExtractor.ANY_DELIMITER_REGEX.containsMatchIn("// [START]"))
        assertFalse(SnippetExtractor.ANY_DELIMITER_REGEX.containsMatchIn("// [END]"))

        // Valid region tags and exclude tags should match
        assertTrue(SnippetExtractor.ANY_DELIMITER_REGEX.containsMatchIn("// [START my_tag]"))
        assertTrue(SnippetExtractor.ANY_DELIMITER_REGEX.containsMatchIn("// [END my_tag]"))
        assertTrue(SnippetExtractor.ANY_DELIMITER_REGEX.containsMatchIn("// [START_EXCLUDE]"))
        assertTrue(SnippetExtractor.ANY_DELIMITER_REGEX.containsMatchIn("// [START_EXCLUDE silent]"))
        assertTrue(SnippetExtractor.ANY_DELIMITER_REGEX.containsMatchIn("// [END_EXCLUDE]"))
    }

    @Test
    fun testMultipleExcludeBlocksInSingleRegion() {
        val code =
            """
            // [START multi_exclude]
            import com.example.internal.Secret
            // [START_EXCLUDE]
            import com.example.internal.Hidden
            // [END_EXCLUDE]
            
            fun run() {
                // [START_EXCLUDE]
                val x = Secret()
                // [END_EXCLUDE]
                println("Visible")
            }
            // [END multi_exclude]
            """.trimIndent()

        val snippet = SnippetExtractor.parseRegion(code, "multi_exclude")
        val expected =
            """
            import com.example.internal.Secret
            // ...
            
            fun run() {
                // ...
                println("Visible")
            }
            """.trimIndent()

        assertEquals(expected, snippet)
    }

    @Test
    fun testWarningReportingForNestedExclude() {
        val code =
            """
            // [START tag]
            // [START_EXCLUDE]
            // [START_EXCLUDE]
            val x = 1
            // [END_EXCLUDE]
            // [END tag]
            """.trimIndent()

        val warnings = mutableListOf<String>()
        val snippet = SnippetExtractor.parseRegion(code, "tag", onWarning = { warnings.add(it) })
        assertTrue(warnings.any { it.contains("Nested or duplicate [START_EXCLUDE] found") })
        assertEquals("// ...", snippet)
    }

    @Test
    fun testWarningReportingForOrphanEndExclude() {
        val code =
            """
            // [START tag]
            val x = 1
            // [END_EXCLUDE]
            // [END tag]
            """.trimIndent()

        val warnings = mutableListOf<String>()
        SnippetExtractor.parseRegion(code, "tag", onWarning = { warnings.add(it) })
        assertTrue(warnings.any { it.contains("[END_EXCLUDE] found without matching [START_EXCLUDE]") })
    }

    @Test
    fun testWarningReportingForOrphanEndTag() {
        val code =
            """
            val x = 1
            // [END orphan_tag]
            """.trimIndent()

        val warnings = mutableListOf<String>()
        SnippetExtractor.extractRegions(code.split("\n"), onWarning = { warnings.add(it) })
        assertTrue(warnings.any { it.contains("[END orphan_tag] found without matching [START orphan_tag]") })
    }

    @Test
    fun testTargetTagFilteringIgnoresUnrelatedTags() {
        val code =
            """
            // [START desired_tag]
            val visible = 1
            // [END desired_tag]
            
            // [START unrelated_tag]
            val hidden = 2
            // [END unrelated_tag]
            """.trimIndent()

        val extracted = SnippetExtractor.extractRegions(code.split("\n"), targetTag = "desired_tag")
        assertEquals(1, extracted.size)
        assertTrue(extracted.containsKey("desired_tag"))
        assertFalse(extracted.containsKey("unrelated_tag"))
    }

    @Test
    fun testTaskSkipsBinaryFilesWithNulBytes() {
        val projectDir = tempFolder.newFolder("module-bin")
        val outDir = File(projectDir, "build/extracted-snippets")
        val binaryFile = File(projectDir, "src/main/assets/data").apply {
            parentFile.mkdirs()
            writeBytes(byteArrayOf(0x50, 0x4B, 0x00, 0x01) + "// [START fake_bin]\nval x = 1\n// [END fake_bin]".toByteArray())
        }
        val textFile = File(projectDir, "src/main/digitalAssetLinking/othersnippets").apply {
            parentFile.mkdirs()
            writeText("// [START extless_tag]\nval ok = true\n// [END extless_tag]\n")
        }

        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()
        val task = project.tasks.register("extractSnippets", ExtractSnippetsTask::class.java).get()
        task.projectRootDir.set(projectDir)
        task.sourceFiles.setFrom(binaryFile, textFile)
        task.outputDir.set(outDir)

        task.extract()

        assertFalse(File(outDir, "fake_bin").exists())
        assertEquals("val ok = true", File(outDir, "extless_tag").readText())
    }

    @Test
    fun testTaskDeterministicSortOnBulkCollisionAndFailsOnAmbiguousTargetTag() {
        val projectDir = tempFolder.newFolder("module-dup")
        val outDir = File(projectDir, "build/extracted-snippets")
        val fileA = File(projectDir, "src/main/a/List.kt").apply {
            parentFile.mkdirs()
            writeText("// [START shared_tag]\nval version = \"a\"\n// [END shared_tag]\n")
        }
        val fileB = File(projectDir, "src/main/m3/List.kt").apply {
            parentFile.mkdirs()
            writeText("// [START shared_tag]\nval version = \"m3\"\n// [END shared_tag]\n")
        }

        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()

        // 1. Bulk run (no --tag): succeeds deterministically (sorted path order -> m3 overwrites a)
        val bulkTask = project.tasks.register("extractBulk", ExtractSnippetsTask::class.java).get()
        bulkTask.projectRootDir.set(projectDir)
        bulkTask.sourceFiles.setFrom(fileB, fileA)
        bulkTask.outputDir.set(outDir)
        bulkTask.extract()
        assertEquals("val version = \"m3\"", File(outDir, "shared_tag.kt").readText())

        // 2. Filtered --tag without --package: fails with disambiguation message and cleans up file
        val ambiguousTask = project.tasks.register("extractAmbiguous", ExtractSnippetsTask::class.java).get()
        ambiguousTask.projectRootDir.set(projectDir)
        ambiguousTask.sourceFiles.setFrom(fileB, fileA)
        ambiguousTask.outputDir.set(outDir)
        ambiguousTask.targetTag.set("shared_tag")
        val ex = assertThrows(GradleException::class.java) { ambiguousTask.extract() }
        assertTrue(ex.message!!.contains("Pass --package=<path-substring> to disambiguate"))
        assertFalse(File(outDir, "shared_tag.kt").exists())

        // 3. Filtered --tag WITH --package=a: extracts fileA cleanly
        val disambiguatedTask = project.tasks.register("extractDisambiguated", ExtractSnippetsTask::class.java).get()
        disambiguatedTask.projectRootDir.set(projectDir)
        disambiguatedTask.sourceFiles.setFrom(fileB, fileA)
        disambiguatedTask.outputDir.set(outDir)
        disambiguatedTask.targetTag.set("shared_tag")
        disambiguatedTask.targetPackage.set("src/main/a")
        disambiguatedTask.extract()
        assertEquals("val version = \"a\"", File(outDir, "shared_tag.kt").readText())
    }

    @Test
    fun testDisjointSameTagBlocksConcatenated() {
        val code =
            """
            // [START multi_part]
            import com.example.Helper
            // [END multi_part]

            fun unused() {}

            // [START multi_part]
            fun run() {
                Helper.init()
            }
            // [END multi_part]
            """.trimIndent()

        val warnings = mutableListOf<String>()
        val snippet = SnippetExtractor.parseRegion(code, "multi_part", onWarning = { warnings.add(it) })
        val expected =
            """
            import com.example.Helper
            fun run() {
                Helper.init()
            }
            """.trimIndent()

        assertEquals(expected, snippet)
        assertEquals(0, warnings.size)
    }

    @Test
    fun testNestedDuplicateStartTagWarnsAndPreservesOpenRegion() {
        val code =
            """
            // [START dup_tag]
            val first = 1
            // [START dup_tag]
            val second = 2
            // [END dup_tag]
            """.trimIndent()

        val warnings = mutableListOf<String>()
        val snippet = SnippetExtractor.parseRegion(code, "dup_tag", onWarning = { warnings.add(it) })

        assertEquals("val first = 1\nval second = 2", snippet)
        assertEquals(1, warnings.size)
        assertTrue(warnings[0].contains("Nested or duplicate [START dup_tag] while region 'dup_tag' is already open"))
    }

    @Test
    fun testRegionOpenedInsideOuterExcludeExtractsBody() {
        val code =
            """
            // [START outer]
            class Service {
                // [START_EXCLUDE silent]
                // [START inner]
                fun inner() {}
                // [END inner]
                // [END_EXCLUDE]
            }
            // [END outer]
            """.trimIndent()

        val warnings = mutableListOf<String>()
        val regions = SnippetExtractor.extractRegions(code.lines(), onWarning = { warnings.add(it) })

        assertEquals("class Service {\n}", regions["outer"])
        assertEquals("fun inner() {}", regions["inner"])
        assertEquals(0, warnings.size)
    }

    @Test
    fun testOverlappingRegionsWithPerRegionExcludeTransitions() {
        val code =
            """
            // [START outer]
            val outerStart = 1
            // [START_EXCLUDE]
            val outerHidden = 2
            // [START inner]
            val innerVisible = 3
            // [START_EXCLUDE]
            val bothHidden = 4
            // [END_EXCLUDE]
            val bothVisible = 5
            // [END inner]
            // [END outer]
            """.trimIndent()

        val warnings = mutableListOf<String>()
        val regions = SnippetExtractor.extractRegions(code.lines(), onWarning = { warnings.add(it) })

        assertEquals("val outerStart = 1\n// ...\nval bothVisible = 5", regions["outer"])
        assertEquals("val innerVisible = 3\n// ...\nval bothVisible = 5", regions["inner"])
        assertEquals(1, warnings.size)
        assertTrue(warnings[0].contains("Nested or duplicate [START_EXCLUDE] found in region 'outer'"))
    }

    @Test
    fun testKdocExcludeOpenerEmitsUnclosedCommentWarning() {
        val code =
            """
            // [START kdoc_exclude]
            fun run() {
                /** [START_EXCLUDE]
                 * hidden doc
                 */
                // [END_EXCLUDE]
                println("ok")
            }
            // [END kdoc_exclude]
            """.trimIndent()

        val warnings = mutableListOf<String>()
        val snippet = SnippetExtractor.parseRegion(code, "kdoc_exclude", onWarning = { warnings.add(it) })

        assertEquals("fun run() {\n    /** ...\n    println(\"ok\")\n}", snippet)
        assertEquals(1, warnings.size)
        assertTrue(warnings[0].contains("consider [START_EXCLUDE silent]"))
    }

    @Test
    fun testTaskRepoRelativePackageFilterAndEmptyMatch() {
        val projectDir = tempFolder.newFolder("module-pkg")
        val outDir = File(projectDir, "build/extracted-snippets")
        val fileA = File(projectDir, "src/main/a/Sample.kt").apply {
            parentFile.mkdirs()
            writeText("// [START tag_a]\nval a = 1\n// [END tag_a]\n")
        }
        val fileB = File(projectDir, "src/main/b/Sample.kt").apply {
            parentFile.mkdirs()
            writeText("// [START tag_b]\nval b = 2\n// [END tag_b]\n")
        }

        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()

        val matchingTask = project.tasks.register("extractRoom", ExtractSnippetsTask::class.java).get()
        matchingTask.projectRootDir.set(projectDir)
        matchingTask.projectPathPrefix.set("room")
        matchingTask.sourceFiles.setFrom(fileA, fileB)
        matchingTask.outputDir.set(outDir)
        matchingTask.targetPackage.set("room/src/main/a")
        matchingTask.extract()

        assertEquals("val a = 1", File(outDir, "tag_a.kt").readText())
        assertFalse(File(outDir, "tag_b.kt").exists())

        val emptyTask = project.tasks.register("extractEmpty", ExtractSnippetsTask::class.java).get()
        emptyTask.projectRootDir.set(projectDir)
        emptyTask.projectPathPrefix.set("room")
        emptyTask.sourceFiles.setFrom(fileA, fileB)
        emptyTask.outputDir.set(outDir)
        emptyTask.targetPackage.set("room/src/main/nonexistent")
        emptyTask.extract()

        assertTrue((outDir.listFiles()?.isEmpty()) == true)
    }
}
