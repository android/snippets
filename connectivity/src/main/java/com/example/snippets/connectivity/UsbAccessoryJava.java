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

package com.example.snippets.connectivity;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.usb.UsbAccessory;
import android.hardware.usb.UsbManager;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import androidx.activity.ComponentActivity;
import androidx.core.app.PendingIntentCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.IntentCompat;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;

class UsbAccessoryJava {
    private static final String TAG = "UsbAccessory";

    private static class UsbAccessoryActivity extends ComponentActivity {

        private void obtainUsbManager() {
            // [START android_connectivity_usb_accessory_get_manager_java]
            UsbManager manager = (UsbManager) getSystemService(Context.USB_SERVICE);
            // [END android_connectivity_usb_accessory_get_manager_java]
            Log.d(TAG, "Obtained " + manager);
        }

        private void obtainAccessoryFromIntent() {
            Intent intent = getIntent();
            // [START android_connectivity_usb_accessory_from_intent_java]
            UsbAccessory accessory = IntentCompat.getParcelableExtra(
                    intent,
                    UsbManager.EXTRA_ACCESSORY,
                    UsbAccessory.class);
            // [END android_connectivity_usb_accessory_from_intent_java]
            Log.d(TAG, "Accessory from intent: " + accessory);
        }

        private void discoverAccessoryFromIntent() {
            Intent intent = getIntent();
            // [START android_connectivity_usb_accessory_discover_intent_java]
            UsbAccessory accessory = IntentCompat.getParcelableExtra(
                    intent,
                    UsbManager.EXTRA_ACCESSORY,
                    UsbAccessory.class);
            // [END android_connectivity_usb_accessory_discover_intent_java]
            Log.d(TAG, "Discovered accessory: " + accessory);
        }

        private void enumerateAccessories() {
            // [START android_connectivity_usb_accessory_enumerate_java]
            UsbManager manager = (UsbManager) getSystemService(Context.USB_SERVICE);
            UsbAccessory[] accessoryList = manager.getAccessoryList();
            // [END android_connectivity_usb_accessory_enumerate_java]
            Log.d(TAG, "Accessories: " + (accessoryList != null ? accessoryList.length : 0));
        }

        private void requestAccessoryPermission(
                UsbManager usbManager, PendingIntent permissionIntent) {
            // [START android_connectivity_usb_accessory_request_permission_java]
            UsbAccessory accessory;
            // [START_EXCLUDE]
            UsbAccessory[] accessories = usbManager.getAccessoryList();
            if (accessories == null || accessories.length == 0) {
                return;
            }
            accessory = accessories[0];
            // [END_EXCLUDE]
            usbManager.requestPermission(accessory, permissionIntent);
            // [END android_connectivity_usb_accessory_request_permission_java]
        }
    }

    private static class PermissionReceiverSnippet {
        // [START android_connectivity_usb_accessory_permission_receiver_java]
        private static final String ACTION_USB_PERMISSION =
            "com.android.example.USB_PERMISSION";
        private final BroadcastReceiver usbReceiver = new BroadcastReceiver() {

            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (ACTION_USB_PERMISSION.equals(action)) {
                    synchronized (this) {
                        UsbAccessory accessory = IntentCompat.getParcelableExtra(
                                intent,
                                UsbManager.EXTRA_ACCESSORY,
                                UsbAccessory.class);

                        if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                            if(accessory != null){
                                // call method to set up accessory communication
                            }
                        }
                        else {
                            Log.d(TAG, "permission denied for accessory " + accessory);
                        }
                    }
                }
            }
        };
        // [END android_connectivity_usb_accessory_permission_receiver_java]
    }

    private static class RegisterReceiverActivity extends ComponentActivity {
        private PendingIntent permissionIntent;
        private final BroadcastReceiver usbReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {}
        };

        // Aligned to 12 spaces to match onCreate() body so adjust_indentation="auto" dedents cleanly.
        // [START android_connectivity_usb_accessory_register_receiver_java]
            private static final String ACTION_USB_PERMISSION =
                "com.android.example.USB_PERMISSION";
            // [START_EXCLUDE]
        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            // [END_EXCLUDE]
            UsbManager usbManager = (UsbManager) getSystemService(Context.USB_SERVICE);
            permissionIntent = PendingIntentCompat.getBroadcast(
                    this,
                    0,
                    new Intent(ACTION_USB_PERMISSION).setPackage(getPackageName()),
                    0,
                    true);
            IntentFilter filter = new IntentFilter(ACTION_USB_PERMISSION);
            ContextCompat.registerReceiver(
                    this,
                    usbReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED);
            // [END android_connectivity_usb_accessory_register_receiver_java]
            Log.d(TAG, "Obtained " + usbManager);
        }
    }

    private static class OpenAccessorySnippet implements Runnable {
        private final UsbManager usbManager;

        OpenAccessorySnippet(UsbManager usbManager) {
            this.usbManager = usbManager;
        }

        // [START android_connectivity_usb_accessory_open_java]
        UsbAccessory accessory;
        ParcelFileDescriptor fileDescriptor;
        FileInputStream inputStream;
        FileOutputStream outputStream;
        // ...

        private void openAccessory() {
            Log.d(TAG, "openAccessory: " + accessory);
            fileDescriptor = usbManager.openAccessory(accessory);
            if (fileDescriptor != null) {
                FileDescriptor fd = fileDescriptor.getFileDescriptor();
                inputStream = new FileInputStream(fd);
                outputStream = new FileOutputStream(fd);
                Thread thread = new Thread(null, this, "AccessoryThread");
                thread.start();
            }
        }
        // [END android_connectivity_usb_accessory_open_java]

        @Override
        public void run() {}
    }

    private static class DetachedReceiverSnippet {
        // [START android_connectivity_usb_accessory_detached_receiver_java]
        BroadcastReceiver usbReceiver = new BroadcastReceiver() {
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();

                if (UsbManager.ACTION_USB_ACCESSORY_DETACHED.equals(action)) {
                    UsbAccessory accessory = IntentCompat.getParcelableExtra(
                            intent,
                            UsbManager.EXTRA_ACCESSORY,
                            UsbAccessory.class);
                    if (accessory != null) {
                        // call your method that cleans up and closes communication with the accessory
                    }
                }
            }
        };
        // [END android_connectivity_usb_accessory_detached_receiver_java]
    }
}
