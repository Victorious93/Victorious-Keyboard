/* Copyright (C) 2026 Victorious Keyboard Contributors
 * Licensed under the Apache License, Version 2.0. See LICENSE.
 */
package com.victorious.keyboard.ime.bthid

import com.victorious.keyboard.ime.bthid.BluetoothHidLink.Reason
import com.victorious.keyboard.ime.usb.HidInputSink
import com.victorious.keyboard.ime.usb.UsbHidKeyboard
import com.victorious.keyboard.ime.usb.UsbHidMouse
import com.victorious.keyboard.ime.usb.UsbKey
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Bluetooth keyboard and mouse for a PC or another phone, through Android's HID device profile. No root, no cable.
 * Visible-screen only, like the USB mode: no IME hook, persistence, clipboard access or bridge entry point.
 *
 * [dispatcher] must run one task at a time: it keeps reports in order without a lock.
 */
class BluetoothHidController(
    private val link: BluetoothHidLink,
    dispatcher: CoroutineDispatcher,
) : HidInputSink {
    enum class Phase { IDLE, STARTING, WAITING, CONNECTING, CONNECTED, SENDING, STOPPING, ERROR }

    /** [error] in WAITING or CONNECTED is a notice about the last action; in ERROR it is why the session ended. */
    data class State(val phase: Phase = Phase.IDLE, val host: String? = null, val error: String? = null)

    private val mutableState = MutableStateFlow(State())
    val state = mutableState.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val stateLock = Any()
    private val generation = AtomicInteger()
    private val moving = AtomicBoolean()
    private val pendingX = AtomicInteger()
    private val pendingY = AtomicInteger()
    private val pendingWheel = AtomicInteger()
    private val heldButtons = AtomicInteger()

    private val phase get() = mutableState.value.phase

    fun start() {
        val session = synchronized(stateLock) {
            if (phase !in listOf(Phase.IDLE, Phase.ERROR)) return
            mutableState.value = State(Phase.STARTING)
            generation.incrementAndGet()
        }
        // On the serial dispatcher, so a close() queued by an earlier stop or failure always runs first.
        scope.launch {
            if (generation.get() != session) return@launch
            try {
                link.open(events(session))
            } catch (_: SecurityException) {
                fail(session, Reason.PERMISSION_DENIED)
            } catch (_: RuntimeException) {
                fail(session, Reason.HID_DEVICE_UNSUPPORTED)
            }
        }
    }

    fun pairedHosts(): List<BluetoothHidLink.Host> = runCatching { link.pairedHosts() }.getOrDefault(emptyList())

    /** Reconnect a host that was paired before. A new host pairs from its own Bluetooth settings instead. */
    fun connect(address: String) {
        val session = synchronized(stateLock) {
            if (phase != Phase.WAITING) return
            mutableState.value = State(Phase.CONNECTING)
            generation.get()
        }
        scope.launch {
            val accepted = runCatching { link.connect(address) }.getOrDefault(false)
            if (!accepted) synchronized(stateLock) {
                if (generation.get() == session && phase == Phase.CONNECTING) {
                    mutableState.value = State(Phase.WAITING, error = Reason.CONNECT_FAILED)
                }
            }
        }
    }

    override fun sendText(text: String): Boolean {
        val payloads = try { UsbHidKeyboard.text(text) } catch (_: IllegalArgumentException) { return false }
        return send(payloads.map(BluetoothHidReports::keyboard))
    }

    override fun key(key: UsbKey, modifiers: Int) =
        send(UsbHidKeyboard.stroke(key, modifiers).map(BluetoothHidReports::keyboard))

    override fun usage(usage: Int, modifiers: Int): Boolean {
        val payloads = try { UsbHidKeyboard.strokeUsage(usage, modifiers) } catch (_: IllegalArgumentException) { return false }
        return send(payloads.map(BluetoothHidReports::keyboard))
    }

    override fun modifierTap(modifiers: Int) =
        send(UsbHidKeyboard.modifierTap(modifiers).map(BluetoothHidReports::keyboard))

    override fun chord(key: Char, modifiers: Int): Boolean {
        val payloads = try { UsbHidKeyboard.chord(key, modifiers) } catch (_: IllegalArgumentException) { return false }
        return send(payloads.map(BluetoothHidReports::keyboard))
    }

    override fun release() = send(releaseAll())

    override fun click(button: Int) = send(UsbHidMouse.click(button).map(BluetoothHidReports::mouse))

    override fun buttons(mask: Int): Boolean {
        if (mask !in 0..7) return false
        heldButtons.set(mask)
        return send(listOf(BluetoothHidReports.mouse(UsbHidMouse.report(buttons = mask))))
    }

    /** Coalesce pointer input while a report is being sent, instead of queuing unbounded gesture events. */
    override fun move(dx: Int, dy: Int, wheel: Int) {
        if (phase != Phase.CONNECTED) return
        pendingX.updateAndGet { (it + dx.coerceIn(-4096, 4096)).coerceIn(-4096, 4096) }
        pendingY.updateAndGet { (it + dy.coerceIn(-4096, 4096)).coerceIn(-4096, 4096) }
        pendingWheel.updateAndGet { (it + wheel.coerceIn(-127, 127)).coerceIn(-127, 127) }
        drainMotion()
    }

    private fun drainMotion() {
        if (!moving.compareAndSet(false, true)) return
        val session = generation.get()
        scope.launch {
            try {
                while (generation.get() == session && phase == Phase.CONNECTED) {
                    val x = pendingX.getAndUpdate { it - it.coerceIn(-127, 127) }.coerceIn(-127, 127)
                    val y = pendingY.getAndUpdate { it - it.coerceIn(-127, 127) }.coerceIn(-127, 127)
                    val wheel = pendingWheel.getAndUpdate { it - it.coerceIn(-127, 127) }.coerceIn(-127, 127)
                    if (x == 0 && y == 0 && wheel == 0) break
                    val report = BluetoothHidReports.mouse(UsbHidMouse.report(x, y, wheel, heldButtons.get()))
                    if (!sendSafely(report)) {
                        clearMotion()
                        synchronized(stateLock) {
                            if (generation.get() == session && phase == Phase.CONNECTED) {
                                mutableState.value = mutableState.value.copy(error = Reason.SEND_FAILED)
                            }
                        }
                        break
                    }
                }
            } finally {
                moving.set(false)
                if (generation.get() == session && phase == Phase.CONNECTED &&
                    (pendingX.get() != 0 || pendingY.get() != 0 || pendingWheel.get() != 0)
                ) drainMotion()
            }
        }
    }

    private fun send(reports: List<BluetoothHidReports.Report>): Boolean {
        // Claim the link atomically: two taps in the same frame must not both start a transmission.
        val session = synchronized(stateLock) {
            val current = mutableState.value
            if (current.phase != Phase.CONNECTED) return false
            mutableState.value = State(Phase.SENDING, current.host)
            generation.get()
        }
        clearMotion()
        if (reports.any { it.id == BluetoothHidReports.MOUSE_ID && it.data.firstOrNull() == 0.toByte() }) {
            heldButtons.set(0)
        }
        scope.launch {
            if (generation.get() != session) return@launch
            var failed = false
            for (report in reports) {
                if (generation.get() != session) return@launch
                if (!sendSafely(report)) { failed = true; break }
            }
            // A key may be left down on the host if a press went out and its release did not. Try to release it.
            if (failed) releaseAll().forEach { sendSafely(it) }
            synchronized(stateLock) {
                if (generation.get() == session && phase == Phase.SENDING) {
                    mutableState.value = State(
                        Phase.CONNECTED, mutableState.value.host, if (failed) Reason.SEND_FAILED else null,
                    )
                }
            }
        }
        return true
    }

    private fun sendSafely(report: BluetoothHidReports.Report) =
        runCatching { link.send(report.id, report.data) }.getOrDefault(false)

    private fun releaseAll() = listOf(
        BluetoothHidReports.keyboard(UsbHidKeyboard.release()),
        BluetoothHidReports.mouse(UsbHidMouse.report()),
    )

    private fun clearMotion() {
        pendingX.set(0)
        pendingY.set(0)
        pendingWheel.set(0)
    }

    private fun clearButtons() {
        heldButtons.set(0)
    }

    private fun events(session: Int) = object : BluetoothHidLink.Events {
        override fun registered() {
            synchronized(stateLock) {
                if (generation.get() == session && phase == Phase.STARTING) mutableState.value = State(Phase.WAITING)
            }
        }

        override fun connected(hostName: String) {
            synchronized(stateLock) {
                if (generation.get() == session && phase in listOf(Phase.WAITING, Phase.CONNECTING, Phase.STARTING)) {
                    mutableState.value = State(Phase.CONNECTED, hostName.take(MAX_HOST_NAME))
                }
            }
        }

        override fun disconnected() {
            synchronized(stateLock) {
                if (generation.get() != session) return
                when (phase) {
                    Phase.CONNECTED, Phase.SENDING -> { clearMotion(); clearButtons(); mutableState.value = State(Phase.WAITING) }
                    Phase.CONNECTING -> mutableState.value = State(Phase.WAITING, error = Reason.CONNECT_FAILED)
                    else -> Unit
                }
            }
        }

        override fun failed(reason: String) = fail(session, reason)
    }

    private fun fail(session: Int, reason: String) {
        synchronized(stateLock) {
            if (generation.get() != session || phase in listOf(Phase.IDLE, Phase.STOPPING)) return
            generation.incrementAndGet() // Late events and queued sends of this session are now ignored.
            clearMotion()
            clearButtons()
            mutableState.value = State(Phase.ERROR, error = reason)
        }
        scope.launch { runCatching { link.close() } }
    }

    fun stop(dispose: Boolean = false) {
        synchronized(stateLock) {
            generation.incrementAndGet() // Invalidate pending events and queued sends immediately.
            clearMotion()
            clearButtons()
            mutableState.value = State(Phase.STOPPING)
        }
        scope.launch {
            runCatching { link.close() }
            synchronized(stateLock) { if (phase == Phase.STOPPING) mutableState.value = State() }
            if (dispose) scope.cancel()
        }
    }

    private companion object {
        const val MAX_HOST_NAME = 64
    }
}
