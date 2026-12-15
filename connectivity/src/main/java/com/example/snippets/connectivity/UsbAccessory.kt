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

package com.example.snippets.connectivity

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbAccessory
import android.hardware.usb.UsbManager
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.core.app.PendingIntentCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import java.io.FileInputStream
import java.io.FileOutputStream

private const val TAG = "UsbAccessory"

private class UsbAccessoryActivity : ComponentActivity() {

    private fun obtainUsbManager() {
        // [START android_connectivity_usb_accessory_get_manager]
        val manager = getSystemService(Context.USB_SERVICE) as UsbManager
        // [END android_connectivity_usb_accessory_get_manager]
        Log.d(
            TAG,
            "Obtained $manager (${R.xml.accessory_filter}, ${R.xml.accessory_filter_discover})"
        )
    }

    private fun obtainAccessoryFromIntent() {
        // [START android_connectivity_usb_accessory_from_intent]
        val accessory = IntentCompat.getParcelableExtra(
            intent,
            UsbManager.EXTRA_ACCESSORY,
            UsbAccessory::class.java
        )
        // [END android_connectivity_usb_accessory_from_intent]
        Log.d(TAG, "Accessory from intent: $accessory")
    }

    private fun discoverAccessoryFromIntent() {
        // [START android_connectivity_usb_accessory_discover_intent]
        val accessory = IntentCompat.getParcelableExtra(
            intent,
            UsbManager.EXTRA_ACCESSORY,
            UsbAccessory::class.java
        )
        // [END android_connectivity_usb_accessory_discover_intent]
        Log.d(TAG, "Discovered accessory: $accessory")
    }

    private fun enumerateAccessories() {
        // [START android_connectivity_usb_accessory_enumerate]
        val manager = getSystemService(Context.USB_SERVICE) as UsbManager
        val accessoryList: Array<out UsbAccessory> = manager.accessoryList
        // [END android_connectivity_usb_accessory_enumerate]
        Log.d(TAG, "Accessories: ${accessoryList.size}")
    }

    private fun requestAccessoryPermission(
        usbManager: UsbManager,
        permissionIntent: PendingIntent
    ) {
        // [START android_connectivity_usb_accessory_request_permission]
        lateinit var accessory: UsbAccessory
        // [START_EXCLUDE]
        accessory = usbManager.accessoryList?.firstOrNull() ?: return
        // [END_EXCLUDE]
        usbManager.requestPermission(accessory, permissionIntent)
        // [END android_connectivity_usb_accessory_request_permission]
    }
}

private object PermissionReceiverSnippet {
    // [START android_connectivity_usb_accessory_permission_receiver]
    private const val ACTION_USB_PERMISSION = "com.android.example.USB_PERMISSION"

    private val usbReceiver = object : BroadcastReceiver() {

        override fun onReceive(context: Context, intent: Intent) {
            if (ACTION_USB_PERMISSION == intent.action) {
                synchronized(this) {
                    val accessory: UsbAccessory? = IntentCompat.getParcelableExtra(
                        intent,
                        UsbManager.EXTRA_ACCESSORY,
                        UsbAccessory::class.java
                    )

                    if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                        accessory?.apply {
                            // call method to set up accessory communication
                        }
                    } else {
                        Log.d(TAG, "permission denied for accessory $accessory")
                    }
                }
            }
        }
    }
    // [END android_connectivity_usb_accessory_permission_receiver]
}

private class RegisterReceiverActivity : ComponentActivity() {
    private var permissionIntent: PendingIntent? = null
    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {}
    }

    companion object {
        // [START android_connectivity_usb_accessory_register_receiver]
        private const val ACTION_USB_PERMISSION = "com.android.example.USB_PERMISSION"
        // [START_EXCLUDE]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // [END_EXCLUDE]
        val manager = getSystemService(Context.USB_SERVICE) as UsbManager
        // [START_EXCLUDE]
        Log.d(TAG, "Obtained $manager")
        // [END_EXCLUDE]
        permissionIntent = PendingIntentCompat.getBroadcast(
            this,
            0,
            Intent(ACTION_USB_PERMISSION).setPackage(packageName),
            0,
            true
        )
        val filter = IntentFilter(ACTION_USB_PERMISSION)
        ContextCompat.registerReceiver(
            this,
            usbReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        // [END android_connectivity_usb_accessory_register_receiver]
    }
}

private class OpenAccessorySnippet(
    private val usbManager: UsbManager
) : Runnable {
    // [START android_connectivity_usb_accessory_open]
    private lateinit var accessory: UsbAccessory
    private var fileDescriptor: ParcelFileDescriptor? = null
    private var inputStream: FileInputStream? = null
    private var outputStream: FileOutputStream? = null
    // [START_EXCLUDE]
    override fun run() {}
    // [END_EXCLUDE]

    private fun openAccessory() {
        Log.d(TAG, "openAccessory: $accessory")
        fileDescriptor = usbManager.openAccessory(accessory)
        fileDescriptor?.fileDescriptor?.also { fd ->
            inputStream = FileInputStream(fd)
            outputStream = FileOutputStream(fd)
            val thread = Thread(null, this, "AccessoryThread")
            thread.start()
        }
    }
    // [END android_connectivity_usb_accessory_open]
}

private object DetachedReceiverSnippet {
    // [START android_connectivity_usb_accessory_detached_receiver]
    var usbReceiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {

            if (UsbManager.ACTION_USB_ACCESSORY_DETACHED == intent.action) {
                val accessory: UsbAccessory? = IntentCompat.getParcelableExtra(
                    intent,
                    UsbManager.EXTRA_ACCESSORY,
                    UsbAccessory::class.java
                )
                accessory?.apply {
                    // call your method that cleans up and closes communication with the accessory
                }
            }
        }
    }
    // [END android_connectivity_usb_accessory_detached_receiver]
}
