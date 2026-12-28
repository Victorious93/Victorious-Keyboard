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

import com.victorious.keyboard.ime.usb.HidInputSink
import com.victorious.keyboard.ime.usb.UsbHidMouse

/** One incoming Messenger payload, already copied out of the Bundle. */
data class HidInputMessage(
    val what: Int,
    val dx: Int = 0,
    val dy: Int = 0,
    val button: Int = 0,
    val hasDown: Boolean = false,
    val down: Boolean = false,
    val hasUp: Boolean = false,
    val up: Boolean = false,
    val wheel: Int = 0,
    val text: String? = null,
    val keycode: Int = 0,
    val meta: Int = 0,
)

data class HidInputStatus(
    val transport: String,
    val connected: Boolean,
    val enabled: Boolean,
)

/**
 * Applies the toggle, the connected HID link, and one message. Never logs text or keys.
 * Returns a [HidInputStatus] only for [HidInputProtocol.STATUS]; other messages return null.
 */
class HidInputDispatcher(
    private val enabled: () -> Boolean,
    private val links: () -> HidLinkSnapshot,
) {
    fun handle(message: HidInputMessage): HidInputStatus? {
        val on = try { enabled() } catch (_: Exception) { false }
        val link = try { links() } catch (_: Exception) {
            HidLinkSnapshot(HidInputProtocol.TRANSPORT_NONE, connected = false, sink = null)
        }
        if (message.what == HidInputProtocol.STATUS) {
            return HidInputStatus(link.transport, link.connected, on)
        }
        if (!on) return null
        val sink = link.sink ?: return null
        if (!link.connected) return null
        try {
            apply(sink, message)
        } catch (_: Exception) {
            // Optional features must never crash the IME or the bound service.
        }
        return null
    }

    private fun apply(sink: HidInputSink, message: HidInputMessage) {
        when (message.what) {
            HidInputProtocol.MOVE -> sink.move(message.dx, message.dy, 0)
            HidInputProtocol.CLICK -> click(sink, message)
            HidInputProtocol.SCROLL -> sink.move(0, 0, message.wheel)
            HidInputProtocol.TEXT -> {
                val text = message.text ?: return
                if (text.length > HidInputProtocol.MAX_TEXT) return
                sink.sendText(text)
            }
            HidInputProtocol.KEY -> {
                val stroke = HidKeyMap.map(message.keycode, message.meta) ?: return
                sink.usage(stroke.usage, stroke.modifiers)
            }
            else -> Unit
        }
    }

    private fun click(sink: HidInputSink, message: HidInputMessage) {
        val mask = hidButton(message.button) ?: return
        val down = message.hasDown && message.down
        val up = message.hasUp && message.up
        when {
            !message.hasDown && !message.hasUp -> sink.click(mask)
            down && up -> sink.click(mask)
            down -> sink.buttons(mask)
            up -> sink.buttons(0)
            else -> Unit
        }
    }

    private fun hidButton(button: Int): Int? = when (button) {
        HidInputProtocol.BUTTON_LEFT -> UsbHidMouse.LEFT
        HidInputProtocol.BUTTON_RIGHT -> UsbHidMouse.RIGHT
        HidInputProtocol.BUTTON_MIDDLE -> UsbHidMouse.MIDDLE
        else -> null
    }
}
