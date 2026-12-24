/* Copyright (C) 2026 Victorious Keyboard Contributors
 * Licensed under the Apache License, Version 2.0. See LICENSE.
 */
package com.victorious.keyboard.ime.bthid

import com.victorious.keyboard.ime.bthid.BluetoothHidController.Phase
import com.victorious.keyboard.ime.bthid.BluetoothHidLink.Reason
import com.victorious.keyboard.ime.usb.UsbHidKeyboard
import com.victorious.keyboard.ime.usb.UsbHidMouse
import com.victorious.keyboard.ime.usb.UsbKey
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers

private class FakeLink : BluetoothHidLink {
    var events: BluetoothHidLink.Events? = null
    val sent = mutableListOf<Pair<Int, List<Byte>>>()
    var opens = 0
    var closes = 0
    var acceptSend = true
    var failSendAfter = Int.MAX_VALUE
    var acceptConnect = true
    var openThrows: RuntimeException? = null
    val connectRequests = mutableListOf<String>()
    var onSend: (() -> Unit)? = null

    override fun open(events: BluetoothHidLink.Events) {
        opens++
        openThrows?.let { throw it }
        this.events = events
    }
    override fun pairedHosts() = listOf(BluetoothHidLink.Host("Desk PC", "00:11:22:33:44:55"))
    override fun connect(address: String): Boolean { connectRequests += address; return acceptConnect }
    override fun send(reportId: Int, data: ByteArray): Boolean {
        onSend?.invoke()
        if (!acceptSend || sent.size >= failSendAfter) return false
        sent += reportId to data.toList()
        return true
    }
    override fun close() { closes++ }
}

private fun connectedController(link: FakeLink = FakeLink()): Pair<BluetoothHidController, FakeLink> {
    val controller = BluetoothHidController(link, Dispatchers.Unconfined)
    controller.start()
    link.events!!.registered()
    link.events!!.connected("Desk PC")
    return controller to link
}

class BluetoothHidControllerTest : FunSpec({
    test("start registers, waits for a host, and becomes active only once a host connects") {
        val link = FakeLink()
        val controller = BluetoothHidController(link, Dispatchers.Unconfined)
        controller.state.value.phase shouldBe Phase.IDLE
        controller.start()
        controller.state.value.phase shouldBe Phase.STARTING
        controller.key(UsbKey.A) shouldBe false
        link.events!!.registered()
        controller.state.value.phase shouldBe Phase.WAITING
        controller.sendText("a") shouldBe false
        link.events!!.connected("Desk PC")
        controller.state.value shouldBe BluetoothHidController.State(Phase.CONNECTED, "Desk PC")
        link.sent.shouldBeEmpty()
    }

    test("text goes out as keyboard report ID 1 press and release pairs, without the USB ID byte") {
        val (controller, link) = connectedController()
        controller.sendText("Hi") shouldBe true
        link.sent shouldBe listOf(
            1 to listOf<Byte>(2, 0, 11, 0, 0, 0, 0, 0), 1 to List(8) { 0.toByte() },
            1 to listOf<Byte>(0, 0, 12, 0, 0, 0, 0, 0), 1 to List(8) { 0.toByte() },
        )
        controller.state.value.phase shouldBe Phase.CONNECTED
    }

    test("an unsupported draft sends nothing at all") {
        val (controller, link) = connectedController()
        controller.sendText("ok é") shouldBe false
        controller.chord('!', UsbHidKeyboard.CTRL) shouldBe false
        link.sent.shouldBeEmpty()
    }

    test("clicks are mouse report ID 2 with a release, and movement is split into bounded reports") {
        val (controller, link) = connectedController()
        controller.click(UsbHidMouse.LEFT) shouldBe true
        controller.move(300, -10, 0)
        link.sent shouldBe listOf(
            2 to listOf<Byte>(1, 0, 0, 0), 2 to listOf<Byte>(0, 0, 0, 0),
            2 to listOf<Byte>(0, 127, -10, 0), 2 to listOf<Byte>(0, 127, 0, 0), 2 to listOf<Byte>(0, 46, 0, 0),
        )
    }

    test("a failed send stops the rest, tries to release every key, and says so without ending the session") {
        val link = FakeLink().apply { failSendAfter = 1 }
        val (controller, _) = connectedController(link)
        controller.sendText("ab") shouldBe true
        link.sent.size shouldBe 1
        controller.state.value shouldBe BluetoothHidController.State(Phase.CONNECTED, "Desk PC", Reason.SEND_FAILED)
        // The next successful action clears the notice.
        link.failSendAfter = Int.MAX_VALUE
        controller.key(UsbKey.ENTER) shouldBe true
        controller.state.value.error shouldBe null
    }

    test("two taps in the same frame cannot both start a transmission") {
        val link = FakeLink()
        val (controller, _) = connectedController(link)
        var second: Boolean? = null
        link.onSend = { if (second == null) second = controller.key(UsbKey.B) }
        controller.key(UsbKey.A) shouldBe true
        second shouldBe false
        link.sent.size shouldBe 2
    }

    test("the host disconnecting returns to waiting and drops pending motion") {
        val (controller, link) = connectedController()
        link.events!!.disconnected()
        controller.state.value shouldBe BluetoothHidController.State(Phase.WAITING)
        controller.move(10, 10)
        controller.click(UsbHidMouse.LEFT) shouldBe false
        link.sent.shouldBeEmpty()
        link.events!!.connected("Phone")
        controller.state.value.host shouldBe "Phone"
    }

    test("reconnecting a paired host: accepted waits for the event, refused or dropped says connect failed") {
        val link = FakeLink()
        val controller = BluetoothHidController(link, Dispatchers.Unconfined)
        controller.start()
        link.events!!.registered()
        controller.pairedHosts().map { it.name } shouldBe listOf("Desk PC")
        controller.connect("00:11:22:33:44:55")
        controller.state.value.phase shouldBe Phase.CONNECTING
        link.connectRequests shouldBe listOf("00:11:22:33:44:55")
        link.events!!.disconnected()
        controller.state.value shouldBe BluetoothHidController.State(Phase.WAITING, error = Reason.CONNECT_FAILED)
        link.acceptConnect = false
        controller.connect("00:11:22:33:44:55")
        controller.state.value shouldBe BluetoothHidController.State(Phase.WAITING, error = Reason.CONNECT_FAILED)
    }

    test("a link failure ends the session with its reason, closes the link and ignores later events") {
        val link = FakeLink()
        val controller = BluetoothHidController(link, Dispatchers.Unconfined)
        controller.start()
        val events = link.events!!
        events.failed(Reason.HID_DEVICE_UNSUPPORTED)
        controller.state.value shouldBe BluetoothHidController.State(Phase.ERROR, error = Reason.HID_DEVICE_UNSUPPORTED)
        link.closes shouldBe 1
        events.registered()
        events.connected("Late PC")
        controller.state.value.phase shouldBe Phase.ERROR
        // Starting again after an error opens a fresh session.
        controller.start()
        link.opens shouldBe 2
        controller.state.value.phase shouldBe Phase.STARTING
    }

    test("stop closes the link and events from the stopped session cannot revive it") {
        val (controller, link) = connectedController()
        val old = link.events!!
        controller.stop()
        controller.state.value shouldBe BluetoothHidController.State()
        link.closes shouldBe 1
        old.registered()
        old.connected("Desk PC")
        old.failed(Reason.SEND_FAILED)
        controller.state.value shouldBe BluetoothHidController.State()
        controller.key(UsbKey.A) shouldBe false
    }

    test("a permission or platform exception while opening becomes an error, not a crash") {
        val link = FakeLink().apply { openThrows = SecurityException() }
        val controller = BluetoothHidController(link, Dispatchers.Unconfined)
        controller.start()
        controller.state.value.error shouldBe Reason.PERMISSION_DENIED
        link.openThrows = IllegalStateException()
        controller.start()
        controller.state.value.error shouldBe Reason.HID_DEVICE_UNSUPPORTED
    }

    test("a host name is bounded before it is shown") {
        val link = FakeLink()
        val controller = BluetoothHidController(link, Dispatchers.Unconfined)
        controller.start()
        link.events!!.registered()
        link.events!!.connected("x".repeat(500))
        controller.state.value.host!!.length shouldBe 64
    }

    test("release sends an all-released keyboard and mouse report") {
        val (controller, link) = connectedController()
        controller.release() shouldBe true
        link.sent shouldBe listOf(1 to List(8) { 0.toByte() }, 2 to List(4) { 0.toByte() })
    }
})
