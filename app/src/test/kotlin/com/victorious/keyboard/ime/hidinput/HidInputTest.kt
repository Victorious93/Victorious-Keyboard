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

import com.victorious.keyboard.ime.fleettheme.FleetThemeContract
import com.victorious.keyboard.ime.usb.HidInputSink
import com.victorious.keyboard.ime.usb.UsbHidKeyboard
import com.victorious.keyboard.ime.usb.UsbHidMouse
import com.victorious.keyboard.ime.usb.UsbKey
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.io.File

private class RecordingSink : HidInputSink {
    val moves = mutableListOf<Triple<Int, Int, Int>>()
    val clicks = mutableListOf<Int>()
    val buttons = mutableListOf<Int>()
    val texts = mutableListOf<String>()
    val usages = mutableListOf<Pair<Int, Int>>()

    override fun sendText(text: String): Boolean {
        texts += text
        return true
    }
    override fun key(key: UsbKey, modifiers: Int) = true
    override fun modifierTap(modifiers: Int) = true
    override fun chord(key: Char, modifiers: Int) = true
    override fun release() = true
    override fun click(button: Int): Boolean {
        clicks += button
        return true
    }
    override fun move(dx: Int, dy: Int, wheel: Int) {
        moves += Triple(dx, dy, wheel)
    }
    override fun usage(usage: Int, modifiers: Int): Boolean {
        usages += usage to modifiers
        return true
    }
    override fun buttons(mask: Int): Boolean {
        buttons += mask
        return true
    }
}

class HidInputTest : FunSpec({
    val pin = FleetThemeContract.PROVIDER_CERT_SHA256
    val wrongCert = "00:11:22:33:44:55:66:77:88:99:AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99:AA:BB:CC:DD:EE:FF"

    test("caller check refuses a wrong package, a right package with the wrong cert, and accepts the pin") {
        HidInputCaller.authorized(listOf("com.example.other")) { listOf(pin) } shouldBe false
        HidInputCaller.authorized(listOf("com.victorious.launch")) { listOf(wrongCert) } shouldBe false
        HidInputCaller.authorized(listOf("com.victorious.launch.debug")) { listOf(wrongCert) } shouldBe false
        HidInputCaller.authorized(listOf("com.victorious.launch")) { listOf(pin) } shouldBe true
        HidInputCaller.authorized(listOf("com.victorious.launch.debug")) { listOf(pin) } shouldBe true
        HidInputCaller.authorized(emptyList()) { listOf(pin) } shouldBe false
        HidInputCaller.authorized(listOf("com.victorious.launch", "com.example.other")) { listOf(pin) } shouldBe false
        HidInputProtocol.callerUid(-1) shouldBe null
        HidInputProtocol.callerUid(10_123) shouldBe 10_123
    }

    test("the pin is the fleet theme pin, not a second copy of the digest") {
        val caller = File("src/main/kotlin/com/victorious/keyboard/ime/hidinput/HidInputCaller.kt").readText()
        caller shouldContain "FleetThemeAccess.certificatePinned"
        caller shouldNotContain "B9:9A:AF"
        val service = File("src/main/kotlin/com/victorious/keyboard/hidinput/HidInputService.kt").readText()
        service shouldContain "sendingUid"
        service shouldNotContain "getCallingUid"
        service shouldContain "HidInputCaller.authorized"
        service shouldContain "CertDigest.sha256"
        service shouldNotContain "B9:9A:AF"
        service shouldNotContain "Log."
        service shouldNotContain "println"
    }

    test("toggle off sends nothing and STATUS reports enabled false") {
        val sink = RecordingSink()
        var enabled = false
        val dispatcher = HidInputDispatcher(
            enabled = { enabled },
            links = { HidLinkSnapshot(HidInputProtocol.TRANSPORT_USB, true, sink) },
        )
        dispatcher.handle(HidInputMessage(HidInputProtocol.MOVE, dx = 4, dy = -2))
        sink.moves shouldBe emptyList()
        dispatcher.handle(HidInputMessage(HidInputProtocol.STATUS)) shouldBe HidInputStatus("usb", true, false)
        enabled = true
        dispatcher.handle(HidInputMessage(HidInputProtocol.MOVE, dx = 4, dy = -2))
        sink.moves shouldBe listOf(Triple(4, -2, 0))
        dispatcher.handle(HidInputMessage(HidInputProtocol.STATUS)) shouldBe HidInputStatus("usb", true, true)
    }

    test("each message type maps to the sink") {
        val sink = RecordingSink()
        val dispatcher = HidInputDispatcher(
            enabled = { true },
            links = { HidLinkSnapshot(HidInputProtocol.TRANSPORT_BLUETOOTH, true, sink) },
        )
        dispatcher.handle(HidInputMessage(HidInputProtocol.MOVE, dx = 3, dy = 5))
        dispatcher.handle(HidInputMessage(HidInputProtocol.CLICK, button = HidInputProtocol.BUTTON_LEFT))
        dispatcher.handle(HidInputMessage(HidInputProtocol.CLICK, button = HidInputProtocol.BUTTON_RIGHT))
        dispatcher.handle(HidInputMessage(HidInputProtocol.CLICK, button = HidInputProtocol.BUTTON_MIDDLE))
        dispatcher.handle(
            HidInputMessage(HidInputProtocol.CLICK, button = HidInputProtocol.BUTTON_LEFT, hasDown = true, down = true),
        )
        dispatcher.handle(
            HidInputMessage(HidInputProtocol.CLICK, button = HidInputProtocol.BUTTON_LEFT, hasUp = true, up = true),
        )
        dispatcher.handle(HidInputMessage(HidInputProtocol.SCROLL, wheel = -2))
        dispatcher.handle(HidInputMessage(HidInputProtocol.TEXT, text = "Hi"))
        dispatcher.handle(HidInputMessage(HidInputProtocol.KEY, keycode = HidKeyMap.KEYCODE_A, meta = HidKeyMap.META_CTRL))
        sink.moves shouldBe listOf(Triple(3, 5, 0), Triple(0, 0, -2))
        sink.clicks shouldBe listOf(UsbHidMouse.LEFT, UsbHidMouse.RIGHT, UsbHidMouse.MIDDLE)
        sink.buttons shouldBe listOf(UsbHidMouse.LEFT, 0)
        sink.texts shouldBe listOf("Hi")
        sink.usages shouldBe listOf(4 to UsbHidKeyboard.CTRL)
        dispatcher.handle(HidInputMessage(HidInputProtocol.STATUS)) shouldBe
            HidInputStatus(HidInputProtocol.TRANSPORT_BLUETOOTH, true, true)
    }

    test("no connected link sends nothing and STATUS reports none") {
        val sink = RecordingSink()
        val dispatcher = HidInputDispatcher(
            enabled = { true },
            links = { HidLinkSnapshot(HidInputProtocol.TRANSPORT_NONE, false, null) },
        )
        dispatcher.handle(HidInputMessage(HidInputProtocol.MOVE, dx = 1, dy = 1))
        dispatcher.handle(HidInputMessage(HidInputProtocol.TEXT, text = "secret"))
        sink.moves shouldBe emptyList()
        sink.texts shouldBe emptyList()
        dispatcher.handle(HidInputMessage(HidInputProtocol.STATUS)) shouldBe
            HidInputStatus(HidInputProtocol.TRANSPORT_NONE, false, true)
    }

    test("rate limit drops the excess for one caller and leaves another caller alone") {
        var now = 1_000L
        val limiter = HidInputRateLimiter(clockMs = { now }, limit = 250, windowMs = 1_000L)
        repeat(250) { limiter.allow(7) shouldBe true }
        limiter.allow(7) shouldBe false
        limiter.allow(8) shouldBe true
        now = 2_000L
        limiter.allow(7) shouldBe true
    }

    test("US layout maps letters, enter, and Android meta bits") {
        HidKeyMap.map(HidKeyMap.KEYCODE_A, 0) shouldBe HidKeyMap.Stroke(4, 0)
        HidKeyMap.map(HidKeyMap.KEYCODE_A, HidKeyMap.META_SHIFT) shouldBe HidKeyMap.Stroke(4, UsbHidKeyboard.SHIFT)
        HidKeyMap.map(HidKeyMap.KEYCODE_ENTER, 0) shouldBe HidKeyMap.Stroke(40, 0)
        HidKeyMap.map(HidKeyMap.KEYCODE_1, HidKeyMap.META_SHIFT) shouldBe HidKeyMap.Stroke(30, UsbHidKeyboard.SHIFT)
        HidKeyMap.map(9999, 0) shouldBe null
    }

    test("the service is exported for the HID_INPUT action and the toggle label is exact") {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        manifest shouldContain "com.victorious.keyboard.hidinput.HidInputService"
        manifest shouldContain HidInputProtocol.ACTION
        val block = manifest.substringAfter("HidInputService").substringBefore("</service>")
        block shouldContain "android:exported=\"true\""
        val strings = File("src/main/res/values/strings.xml").readText()
        strings shouldContain "Let VictorLaunch control the mouse"
        val prefs = File("src/main/kotlin/com/victorious/keyboard/app/AppPrefs.kt").readText()
        prefs shouldContain "fleet__victor_launch_mouse"
        prefs shouldContain "default = false"
    }
})
