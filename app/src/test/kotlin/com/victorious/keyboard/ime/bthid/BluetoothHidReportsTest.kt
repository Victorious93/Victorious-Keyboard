/* Copyright (C) 2026 Victorious Keyboard Contributors
 * Licensed under the Apache License, Version 2.0. See LICENSE.
 */
package com.victorious.keyboard.ime.bthid

import com.victorious.keyboard.ime.usb.UsbHidKeyboard
import com.victorious.keyboard.ime.usb.UsbHidMouse
import com.victorious.keyboard.ime.usb.UsbKey
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.io.File

class BluetoothHidReportsTest : FunSpec({
    test("the Bluetooth descriptor is byte-for-byte the USB helper's descriptor") {
        val script = File("src/main/assets/usb/keyboard.sh").readText()
        val octal = Regex("""printf '((?:\\\d{3})+)' > "\${'$'}g/functions/hid.keyboard/report_desc"""").find(script)!!.groupValues[1]
        val usb = Regex("""\\(\d{3})""").findAll(octal).map { it.groupValues[1].toInt(8).toByte() }.toList()
        BluetoothHidReports.descriptor().toList() shouldBe usb
    }

    test("the descriptor declares 8 keyboard bytes for ID 1 and 4 mouse bytes for ID 2") {
        // Sum Report Size x Report Count over Input items per report ID (short items only, as in this descriptor).
        val d = BluetoothHidReports.descriptor().map { it.toInt() and 0xFF }
        val bits = mutableMapOf<Int, Int>()
        var id = 0; var size = 0; var count = 0; var i = 0
        while (i < d.size) {
            val prefix = d[i]; val len = listOf(0, 1, 2, 4)[prefix and 3]
            val value = (0 until len).fold(0) { acc, k -> acc or (d[i + 1 + k] shl (8 * k)) }
            when (prefix and 0xFC) {
                0x84 -> id = value
                0x74 -> size = value
                0x94 -> count = value
                0x80 -> bits[id] = (bits[id] ?: 0) + size * count
            }
            i += 1 + len
        }
        bits shouldBe mapOf(BluetoothHidReports.KEYBOARD_ID to 64, BluetoothHidReports.MOUSE_ID to 32)
    }

    test("descriptor copies cannot change the registered descriptor") {
        val first = BluetoothHidReports.descriptor()
        first[0] = 0
        BluetoothHidReports.descriptor()[0] shouldBe 0x05.toByte()
    }

    test("keyboard payloads keep the USB bytes and carry report ID 1 separately") {
        val press = UsbHidKeyboard.stroke(UsbKey.A, UsbHidKeyboard.CTRL).first()
        val report = BluetoothHidReports.keyboard(press)
        report.id shouldBe 1
        report.data.toList() shouldBe listOf<Byte>(1, 0, 4, 0, 0, 0, 0, 0)
    }

    test("mouse reports drop the USB report ID byte") {
        val report = BluetoothHidReports.mouse(UsbHidMouse.report(-127, 127, -1, UsbHidMouse.RIGHT))
        report.id shouldBe 2
        report.data.toList() shouldBe listOf<Byte>(2, -127, 127, -1)
    }

    test("wrong-sized or wrong-ID payloads are refused, not padded") {
        shouldThrow<IllegalArgumentException> { BluetoothHidReports.keyboard(ByteArray(7)) }
        shouldThrow<IllegalArgumentException> { BluetoothHidReports.keyboard(byteArrayOf(1) + ByteArray(8)) }
        shouldThrow<IllegalArgumentException> { BluetoothHidReports.mouse(ByteArray(4)) }
        shouldThrow<IllegalArgumentException> { BluetoothHidReports.mouse(byteArrayOf(1, 0, 0, 0, 0)) }
    }

    test("GET_REPORT answers are all-released reports of the declared size, unknown IDs get none") {
        BluetoothHidReports.idle(1)!!.toList() shouldBe List(8) { 0.toByte() }
        BluetoothHidReports.idle(2)!!.toList() shouldBe List(4) { 0.toByte() }
        BluetoothHidReports.idle(3) shouldBe null
    }

    test("manifest: only the Bluetooth permissions the mode needs, and the VictorLaunch feature flag") {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        manifest shouldContain """<uses-permission android:name="android.permission.BLUETOOTH" android:maxSdkVersion="30"/>"""
        manifest shouldContain "android.permission.BLUETOOTH_CONNECT"
        manifest shouldContain "android.permission.BLUETOOTH_ADVERTISE"
        for (p in listOf("BLUETOOTH_SCAN", "BLUETOOTH_ADMIN", "BLUETOOTH_PRIVILEGED", "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION")) {
            withClue(p) { manifest shouldNotContain "android.permission.$p" }
        }
        Regex("""android\.permission\.BLUETOOTH[A-Z_]*""").findAll(manifest).map { it.value }.toSet() shouldBe setOf(
            "android.permission.BLUETOOTH", "android.permission.BLUETOOTH_CONNECT", "android.permission.BLUETOOTH_ADVERTISE",
        )
        manifest shouldContain """<uses-feature android:name="android.hardware.bluetooth" android:required="false"/>"""
        manifest shouldContain """<meta-data android:name="com.victorious.keyboard.feature.BLUETOOTH_HID" android:value="true"/>"""
        File("src/main/kotlin/com/victorious/keyboard/app/Routes.kt").readText() shouldContain """@Deeplink("settings/bluetooth-keyboard")"""
    }

    test("the Bluetooth code never sees the IME, the clipboard or typed text, and logs nothing") {
        val dirs = listOf("src/main/kotlin/com/victorious/keyboard/ime/bthid", "src/main/kotlin/com/victorious/keyboard/app/settings/bluetooth")
        val text = dirs.flatMap { File(it).walkTopDown().filter { f -> f.isFile }.toList() }.joinToString("\n") { it.readText() }
        for (forbidden in listOf("FlorisImeService", "InputConnection", "ClipboardManager", "ClipData", "getSurroundingText",
            "android.util.Log", "Log.d(", "Log.i(", "Log.w(", "Log.e(", "println(", "BroadcastReceiver", "startDiscovery")) {
            withClue(forbidden) { text shouldNotContain forbidden }
        }
    }
})
