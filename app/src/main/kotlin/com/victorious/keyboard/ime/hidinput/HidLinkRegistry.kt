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

import com.victorious.keyboard.ime.bthid.BluetoothHidController
import com.victorious.keyboard.ime.usb.HidInputSink
import com.victorious.keyboard.ime.usb.UsbKeyboardController

/**
 * Process-wide view of the HID links the USB and Bluetooth screens already own.
 * USB wins when both are connected. A link that is not active is treated as absent.
 */
object HidLinkRegistry {
    @Volatile private var usb: UsbKeyboardController? = null
    @Volatile private var bluetooth: BluetoothHidController? = null

    fun attachUsb(controller: UsbKeyboardController) {
        usb = controller
    }

    fun attachBluetooth(controller: BluetoothHidController) {
        bluetooth = controller
    }

    fun snapshot(): HidLinkSnapshot {
        val usbSink = usb?.takeIf { usbConnected(it) }
        if (usbSink != null) {
            return HidLinkSnapshot(HidInputProtocol.TRANSPORT_USB, connected = true, sink = usbSink)
        }
        val btSink = bluetooth?.takeIf { bluetoothConnected(it) }
        if (btSink != null) {
            return HidLinkSnapshot(HidInputProtocol.TRANSPORT_BLUETOOTH, connected = true, sink = btSink)
        }
        return HidLinkSnapshot(HidInputProtocol.TRANSPORT_NONE, connected = false, sink = null)
    }

    private fun usbConnected(controller: UsbKeyboardController): Boolean {
        val phase = controller.state.value.phase
        return phase == UsbKeyboardController.Phase.ACTIVE || phase == UsbKeyboardController.Phase.SENDING
    }

    private fun bluetoothConnected(controller: BluetoothHidController): Boolean {
        val phase = controller.state.value.phase
        return phase == BluetoothHidController.Phase.CONNECTED || phase == BluetoothHidController.Phase.SENDING
    }
}

data class HidLinkSnapshot(
    val transport: String,
    val connected: Boolean,
    val sink: HidInputSink?,
)
