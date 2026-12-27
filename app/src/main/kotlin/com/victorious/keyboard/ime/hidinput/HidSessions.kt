/*
 * Copyright (C) 2026 Victorious Keyboard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.victorious.keyboard.ime.hidinput

import android.content.Context
import android.os.Build
import com.victorious.keyboard.ime.bthid.AndroidBluetoothHidLink
import com.victorious.keyboard.ime.bthid.BluetoothHidController
import com.victorious.keyboard.ime.usb.UsbKeyboardController
import kotlinx.coroutines.Dispatchers

/**
 * Owns the USB and Bluetooth HID controllers for the process so a connected session can outlive
 * the settings screen while VictorLaunch is allowed to drive the mouse.
 */
object HidSessions {
    @Volatile private var usb: UsbKeyboardController? = null
    @Volatile private var bluetooth: BluetoothHidController? = null

    @Synchronized
    fun usb(context: Context): UsbKeyboardController {
        usb?.let { return it }
        val script = context.applicationContext.assets.open("usb/keyboard.sh").bufferedReader().use { it.readText() }
        return UsbKeyboardController(script).also {
            usb = it
            HidLinkRegistry.attachUsb(it)
        }
    }

    @Synchronized
    fun bluetooth(context: Context): BluetoothHidController? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        bluetooth?.let { return it }
        return BluetoothHidController(
            AndroidBluetoothHidLink(context.applicationContext),
            Dispatchers.IO.limitedParallelism(1),
        ).also {
            bluetooth = it
            HidLinkRegistry.attachBluetooth(it)
        }
    }
}
