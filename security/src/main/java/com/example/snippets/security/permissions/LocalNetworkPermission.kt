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

package com.example.snippets.security.permissions

import android.Manifest
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

// [START android_security_local_network_permission_request]
class LocalNetworkPermissionActivity : ComponentActivity() {

    private val requestLocalNetworkPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                startLocalNetworkOperations()
            } else {
                Log.w(TAG, "Local network permission denied.")
            }
        }

    fun checkAndRequestLocalNetworkPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN) {
            // ACCESS_LOCAL_NETWORK is enforced starting on Android 17 (API level 37).
            startLocalNetworkOperations()
            return
        }

        val permission = Manifest.permission.ACCESS_LOCAL_NETWORK
        when {
            // 1. Check if permission is already granted (or auto-granted via NEARBY_DEVICES)
            ContextCompat.checkSelfPermission(this, permission) ==
                PackageManager.PERMISSION_GRANTED -> {
                startLocalNetworkOperations()
            }

            // 2. Provide UI rationale if necessary
            shouldShowRequestPermissionRationale(permission) -> {
                showPermissionRationaleDialog(permission)
            }

            // 3. Request the permission
            else -> {
                requestLocalNetworkPermissionLauncher.launch(permission)
            }
        }
    }

    private fun showPermissionRationaleDialog(permission: String) {
        AlertDialog.Builder(this)
            .setTitle("Local network access required")
            .setMessage("Allow local network access to discover and connect to nearby devices.")
            .setPositiveButton("Continue") { _, _ ->
                requestLocalNetworkPermissionLauncher.launch(permission)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun startLocalNetworkOperations() {
        // Perform local network operations after permission is granted.
    }

    companion object {
        private const val TAG = "LocalNetworkPermission"
    }
}
// [END android_security_local_network_permission_request]
