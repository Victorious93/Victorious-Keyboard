/* Copyright (C) 2026 Victorious Keyboard Contributors
 * Licensed under the Apache License, Version 2.0. See LICENSE.
 */
package com.victorious.keyboard.ime.usb

/**
 * What the shared keyboard-and-touchpad panel can ask a HID mode to send. The USB mode and the Bluetooth mode both
 * implement it, so the panel, the US key mapping and the report formats exist once.
 *
 * Every Boolean is true only when the input was validated in full AND handed over for sending; false means nothing
 * was sent, so the caller keeps its draft.
 */
interface HidInputSink {
    fun sendText(text: String): Boolean
    fun key(key: UsbKey, modifiers: Int = 0): Boolean
    fun modifierTap(modifiers: Int): Boolean
    fun chord(key: Char, modifiers: Int): Boolean
    fun release(): Boolean
    fun click(button: Int): Boolean
    fun move(dx: Int = 0, dy: Int = 0, wheel: Int = 0)
}
