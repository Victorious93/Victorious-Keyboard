/* Copyright (C) 2026 Victorious Keyboard Contributors
 * Licensed under the Apache License, Version 2.0. See LICENSE.
 */
package com.victorious.keyboard.ime.bthid

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import com.victorious.keyboard.ime.bthid.BluetoothHidLink.Reason
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Android's HID device profile (API 28+). The screen asks for BLUETOOTH_CONNECT and BLUETOOTH_ADVERTISE before it
 * starts a session, and every Bluetooth call here also treats a SecurityException as "permission denied", which is
 * why lint's MissingPermission check is suppressed for this class only.
 *
 * Nothing here logs report contents, typed text or host names.
 */
@RequiresApi(Build.VERSION_CODES.P)
@SuppressLint("MissingPermission")
class AndroidBluetoothHidLink(context: Context) : BluetoothHidLink {
    private val context = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val lock = Any()
    private var executor: ExecutorService? = null
    @Volatile private var events: BluetoothHidLink.Events? = null
    @Volatile private var hid: BluetoothHidDevice? = null
    @Volatile private var host: BluetoothDevice? = null
    @Volatile private var open = false
    @Volatile private var registeredOnce = false

    private val adapter: BluetoothAdapter?
        get() = context.getSystemService(BluetoothManager::class.java)?.adapter

    override fun open(events: BluetoothHidLink.Events) {
        synchronized(lock) {
            this.events = events
            open = true
            registeredOnce = false
            executor = Executors.newSingleThreadExecutor()
        }
        val adapter = adapter ?: return fail(Reason.BLUETOOTH_UNAVAILABLE)
        try {
            if (!adapter.isEnabled) return fail(Reason.BLUETOOTH_OFF)
            // False here means this Android build has no HID device profile at all (some phone makers remove it).
            if (!adapter.getProfileProxy(context, serviceListener, BluetoothProfile.HID_DEVICE)) {
                return fail(Reason.HID_DEVICE_UNSUPPORTED)
            }
            // Some builds accept the request but never connect the profile service: treat silence as unsupported.
            main.postDelayed(proxyTimeout, PROXY_TIMEOUT_MS)
        } catch (_: SecurityException) {
            fail(Reason.PERMISSION_DENIED)
        }
    }

    private val proxyTimeout = Runnable { if (open && hid == null) fail(Reason.HID_DEVICE_UNSUPPORTED) }

    private val serviceListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            main.removeCallbacks(proxyTimeout)
            val device = proxy as? BluetoothHidDevice
            val runner = executor
            if (!open || device == null || runner == null) {
                runCatching { adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, proxy) }
                return
            }
            hid = device
            val settings = BluetoothHidDeviceAppSdpSettings(
                "Victorious Keyboard", "Keyboard and mouse", "Victorious",
                BluetoothHidDevice.SUBCLASS1_COMBO, BluetoothHidReports.descriptor(),
            )
            val accepted = try {
                device.registerApp(settings, null, null, runner, callback)
            } catch (_: SecurityException) {
                return fail(Reason.PERMISSION_DENIED)
            }
            if (!accepted) fail(Reason.REGISTER_FAILED)
        }

        override fun onServiceDisconnected(profile: Int) {
            // Bluetooth was turned off, or the Bluetooth process restarted.
            hid = null
            host = null
            if (open) fail(Reason.BLUETOOTH_OFF)
        }
    }

    private val callback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            if (!open) return
            if (registered) {
                registeredOnce = true
                events?.registered()
            } else {
                fail(if (registeredOnce) Reason.HID_TAKEN else Reason.REGISTER_FAILED)
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
            if (!open) return
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    host = device
                    events?.connected(nameOf(device))
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    if (host == null || host == device) {
                        host = null
                        events?.disconnected()
                    }
                }
            }
        }

        override fun onGetReport(device: BluetoothDevice, type: Byte, id: Byte, bufferSize: Int) {
            val d = hid ?: return
            val idle = if (type == BluetoothHidDevice.REPORT_TYPE_INPUT) BluetoothHidReports.idle(id.toInt()) else null
            runCatching {
                if (idle != null) d.replyReport(device, type, id, idle)
                else d.reportError(device, BluetoothHidDevice.ERROR_RSP_INVALID_RPT_ID)
            }
        }

        override fun onSetReport(device: BluetoothDevice, type: Byte, id: Byte, data: ByteArray) {
            // Keyboard LED state from the host. It is acknowledged and not used.
            runCatching { hid?.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS) }
        }

        override fun onVirtualCableUnplug(device: BluetoothDevice) {
            if (!open) return
            host = null
            events?.disconnected()
        }
    }

    private fun nameOf(device: BluetoothDevice): String =
        try { device.name ?: device.address } catch (_: SecurityException) { "Bluetooth device" }

    override fun pairedHosts(): List<BluetoothHidLink.Host> = try {
        adapter?.bondedDevices.orEmpty()
            .map { BluetoothHidLink.Host(nameOf(it), it.address) }
            .sortedBy { it.name.lowercase() }
    } catch (_: SecurityException) {
        emptyList()
    }

    override fun connect(address: String): Boolean {
        val d = hid ?: return false
        return try {
            d.connect(adapter?.getRemoteDevice(address) ?: return false)
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    override fun send(reportId: Int, data: ByteArray): Boolean {
        val d = hid ?: return false
        val h = host ?: return false
        return try { d.sendReport(h, reportId, data) } catch (_: SecurityException) { false }
    }

    private fun fail(reason: String) {
        if (!open) return
        events?.failed(reason)
    }

    override fun close() {
        val device: BluetoothHidDevice?
        val runner: ExecutorService?
        synchronized(lock) {
            open = false
            events = null
            device = hid
            hid = null
            host = null
            runner = executor
            executor = null
        }
        main.removeCallbacks(proxyTimeout)
        if (device != null) {
            runCatching { device.unregisterApp() }
            runCatching { adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, device) }
        }
        runner?.shutdown()
    }

    private companion object {
        const val PROXY_TIMEOUT_MS = 5_000L
    }
}
