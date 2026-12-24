/* Copyright (C) 2026 Victorious Keyboard Contributors
 * Licensed under the Apache License, Version 2.0. See LICENSE.
 */
package com.victorious.keyboard.ime.bthid

/**
 * The Android Bluetooth HID device profile, behind an interface so the controller is testable on the JVM.
 * `AndroidBluetoothHidLink` is the real one. Events may arrive on any thread.
 */
interface BluetoothHidLink {
    data class Host(val name: String, val address: String)

    interface Events {
        /** The HID app is registered: a paired host can connect, or a new host can pair once the phone is visible. */
        fun registered()
        fun connected(hostName: String)
        fun disconnected()
        /** One of the [Reason] codes. The session is over; the controller closes the link. */
        fun failed(reason: String)
    }

    object Reason {
        const val BLUETOOTH_UNAVAILABLE = "BLUETOOTH_UNAVAILABLE"
        const val BLUETOOTH_OFF = "BLUETOOTH_OFF"
        const val PERMISSION_DENIED = "PERMISSION_DENIED"
        /** Android older than 9, or the phone maker removed or disabled the HID device profile. */
        const val HID_DEVICE_UNSUPPORTED = "HID_DEVICE_UNSUPPORTED"
        const val REGISTER_FAILED = "REGISTER_FAILED"
        /** Another app registered as a Bluetooth keyboard and Android dropped this one. */
        const val HID_TAKEN = "HID_TAKEN"
        const val CONNECT_FAILED = "CONNECT_FAILED"
        const val SEND_FAILED = "SEND_FAILED"
    }

    /** Non-blocking. Reports [Events.registered] or [Events.failed] later. */
    fun open(events: Events)

    /** Paired devices, for reconnecting a PC or phone that was paired before. Empty without permission. */
    fun pairedHosts(): List<Host>

    /** Asks Android to connect to a paired host. True means the request was accepted, not that it connected. */
    fun connect(address: String): Boolean

    /** True when Android accepted the report for the connected host. */
    fun send(reportId: Int, data: ByteArray): Boolean

    /** Unregisters and releases everything. Safe to call more than once and after a failure. */
    fun close()
}
