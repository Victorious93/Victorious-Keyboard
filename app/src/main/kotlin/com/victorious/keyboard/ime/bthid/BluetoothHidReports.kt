/* Copyright (C) 2026 Victorious Keyboard Contributors
 * Licensed under the Apache License, Version 2.0. See LICENSE.
 */
package com.victorious.keyboard.ime.bthid

import com.victorious.keyboard.ime.usb.UsbHidKeyboard

/**
 * The Bluetooth mode presents the same HID device as the USB mode: report ID 1 is the keyboard (modifier byte,
 * reserved byte, six key usages) and report ID 2 is the relative mouse (buttons, X, Y, wheel). The descriptor bytes
 * are identical to the USB helper's (`assets/usb/keyboard.sh`); `BluetoothHidReportsTest` compares them.
 *
 * Android's `BluetoothHidDevice.sendReport` takes the report ID separately, so the payloads here never include it.
 */
object BluetoothHidReports {
    const val KEYBOARD_ID = 1
    const val MOUSE_ID = 2
    const val KEYBOARD_SIZE = 8
    const val MOUSE_SIZE = 4

    private val DESCRIPTOR_INTS = intArrayOf(
        // Keyboard, report ID 1: 8 modifier bits, 1 reserved byte, 5 LED output bits + 3 padding, 6 key usages 0..0x65.
        0x05, 0x01, 0x09, 0x06, 0xA1, 0x01, 0x85, 0x01, 0x05, 0x07, 0x19, 0xE0, 0x29, 0xE7, 0x15, 0x00,
        0x25, 0x01, 0x75, 0x01, 0x95, 0x08, 0x81, 0x02, 0x95, 0x01, 0x75, 0x08, 0x81, 0x03, 0x95, 0x05,
        0x75, 0x01, 0x05, 0x08, 0x19, 0x01, 0x29, 0x05, 0x91, 0x02, 0x95, 0x01, 0x75, 0x03, 0x91, 0x03,
        0x95, 0x06, 0x75, 0x08, 0x15, 0x00, 0x25, 0x65, 0x05, 0x07, 0x19, 0x00, 0x29, 0x65, 0x81, 0x00,
        0xC0,
        // Mouse, report ID 2: 3 buttons + 5 padding bits, then X, Y and wheel as signed bytes -127..127.
        0x05, 0x01, 0x09, 0x02, 0xA1, 0x01, 0x85, 0x02, 0x09, 0x01, 0xA1, 0x00, 0x05, 0x09, 0x19, 0x01,
        0x29, 0x03, 0x15, 0x00, 0x25, 0x01, 0x95, 0x03, 0x75, 0x01, 0x81, 0x02, 0x95, 0x01, 0x75, 0x05,
        0x81, 0x03, 0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x38, 0x15, 0x81, 0x25, 0x7F, 0x75, 0x08,
        0x95, 0x03, 0x81, 0x06, 0xC0, 0xC0,
    )

    /** A fresh copy each call, so no caller can change the descriptor that is registered with Android. */
    fun descriptor(): ByteArray = ByteArray(DESCRIPTOR_INTS.size) { DESCRIPTOR_INTS[it].toByte() }

    /** An 8-byte keyboard payload from [UsbHidKeyboard]; anything else is refused rather than padded. */
    fun keyboard(payload: ByteArray): Report {
        require(payload.size == KEYBOARD_SIZE) { "Keyboard payload must be 8 bytes." }
        return Report(KEYBOARD_ID, payload.copyOf())
    }

    /** A 5-byte USB mouse report (ID 2 first) from `UsbHidMouse`, sent over Bluetooth without the ID byte. */
    fun mouse(usbReport: ByteArray): Report {
        require(usbReport.size == MOUSE_SIZE + 1 && usbReport[0].toInt() == MOUSE_ID) { "Not a mouse report." }
        return Report(MOUSE_ID, usbReport.copyOfRange(1, usbReport.size))
    }

    /** The all-released reports for both IDs, for a host's GET_REPORT and for releasing everything. */
    fun idle(id: Int): ByteArray? = when (id) {
        KEYBOARD_ID -> ByteArray(KEYBOARD_SIZE)
        MOUSE_ID -> ByteArray(MOUSE_SIZE)
        else -> null
    }

    class Report(val id: Int, val data: ByteArray)
}
