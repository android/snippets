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

package com.example.snippets.security.dcl

import android.util.Log
import java.io.File

// [START android_security_dcl_read_only_native_load]
fun safelyLoadNativeLibrary(libraryFile: File) {
    val tag = "NativeLibLoader"

    // 1. Verify the path is an existing regular file before proceeding
    if (!libraryFile.isFile) {
        Log.e(tag, "Native library file does not exist: ${libraryFile.absolutePath}")
        return
    }

    // 2. Mark the file read-only before loading; abort if it remains writable
    try {
        val successReadOnly = libraryFile.setReadOnly()
        if (!successReadOnly && !libraryFile.canWrite()) {
            Log.w(
                tag,
                "setReadOnly() returned false, but ${libraryFile.absolutePath} is already read-only."
            )
        }
        if (libraryFile.canWrite()) {
            Log.e(
                tag,
                "Unable to set file permissions to read-only on ${libraryFile.absolutePath}."
            )
            return
        }
    } catch (e: SecurityException) {
        Log.e(
            tag,
            "Failed to set read-only permissions on ${libraryFile.absolutePath}: ${e.message}",
            e
        )
        return
    }

    // 3. Load the read-only native library
    try {
        System.load(libraryFile.absolutePath)
        Log.i(tag, "Successfully loaded native library: ${libraryFile.name}")
    } catch (e: UnsatisfiedLinkError) {
        Log.e(
            tag,
            "System blocked loading the library. Verify that the file is not writable " +
                "and is stored in a secure location (e.g., context.filesDir).",
            e
        )
    }
}
// [END android_security_dcl_read_only_native_load]
