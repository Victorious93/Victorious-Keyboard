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

import com.victorious.keyboard.ime.usb.UsbHidKeyboard

/**
 * Android [keycode] and [meta] to a USB HID keyboard usage and modifier bits. US layout.
 * Integers match `android.view.KeyEvent` so this file stays free of Android imports.
 */
object HidKeyMap {
    data class Stroke(val usage: Int, val modifiers: Int)

    fun map(keycode: Int, meta: Int): Stroke? {
        val extra = modifiersFromMeta(meta)
        modifierUsage(keycode)?.let { bit ->
            return Stroke(0, extra or bit)
        }
        val mapped = KEY_USAGE[keycode] ?: return null
        return Stroke(mapped.usage, extra or mapped.modifiers)
    }

    fun modifiersFromMeta(meta: Int): Int {
        var bits = 0
        if (meta and META_CTRL != 0 || meta and META_CTRL_LEFT != 0 || meta and META_CTRL_RIGHT != 0) {
            bits = bits or UsbHidKeyboard.CTRL
        }
        if (meta and META_SHIFT != 0 || meta and META_SHIFT_LEFT != 0 || meta and META_SHIFT_RIGHT != 0) {
            bits = bits or UsbHidKeyboard.SHIFT
        }
        if (meta and META_ALT != 0 || meta and META_ALT_LEFT != 0 || meta and META_ALT_RIGHT != 0) {
            bits = bits or UsbHidKeyboard.ALT
        }
        if (meta and META_META != 0 || meta and META_META_LEFT != 0 || meta and META_META_RIGHT != 0) {
            bits = bits or UsbHidKeyboard.SUPER
        }
        return bits
    }

    private fun modifierUsage(keycode: Int): Int? = when (keycode) {
        KEYCODE_CTRL_LEFT, KEYCODE_CTRL_RIGHT -> UsbHidKeyboard.CTRL
        KEYCODE_SHIFT_LEFT, KEYCODE_SHIFT_RIGHT -> UsbHidKeyboard.SHIFT
        KEYCODE_ALT_LEFT, KEYCODE_ALT_RIGHT -> UsbHidKeyboard.ALT
        KEYCODE_META_LEFT, KEYCODE_META_RIGHT -> UsbHidKeyboard.SUPER
        else -> null
    }

    private data class Mapped(val usage: Int, val modifiers: Int = 0)

    private val KEY_USAGE: Map<Int, Mapped> = buildMap {
        for (i in 0 until 26) put(KEYCODE_A + i, Mapped(4 + i))
        for (i in 1..9) put(KEYCODE_0 + i, Mapped(29 + i))
        put(KEYCODE_0, Mapped(39))
        put(KEYCODE_ENTER, Mapped(40))
        put(KEYCODE_ESCAPE, Mapped(41))
        put(KEYCODE_DEL, Mapped(42))
        put(KEYCODE_TAB, Mapped(43))
        put(KEYCODE_SPACE, Mapped(44))
        put(KEYCODE_MINUS, Mapped(45))
        put(KEYCODE_EQUALS, Mapped(46))
        put(KEYCODE_LEFT_BRACKET, Mapped(47))
        put(KEYCODE_RIGHT_BRACKET, Mapped(48))
        put(KEYCODE_BACKSLASH, Mapped(49))
        put(KEYCODE_SEMICOLON, Mapped(51))
        put(KEYCODE_APOSTROPHE, Mapped(52))
        put(KEYCODE_GRAVE, Mapped(53))
        put(KEYCODE_COMMA, Mapped(54))
        put(KEYCODE_PERIOD, Mapped(55))
        put(KEYCODE_SLASH, Mapped(56))
        put(KEYCODE_AT, Mapped(31, UsbHidKeyboard.SHIFT))
        put(KEYCODE_PLUS, Mapped(46, UsbHidKeyboard.SHIFT))
        put(KEYCODE_STAR, Mapped(37, UsbHidKeyboard.SHIFT))
        put(KEYCODE_POUND, Mapped(32, UsbHidKeyboard.SHIFT))
        for (i in 0 until 12) put(KEYCODE_F1 + i, Mapped(58 + i))
        put(KEYCODE_INSERT, Mapped(73))
        put(KEYCODE_MOVE_HOME, Mapped(74))
        put(KEYCODE_PAGE_UP, Mapped(75))
        put(KEYCODE_FORWARD_DEL, Mapped(76))
        put(KEYCODE_MOVE_END, Mapped(77))
        put(KEYCODE_PAGE_DOWN, Mapped(78))
        put(KEYCODE_DPAD_RIGHT, Mapped(79))
        put(KEYCODE_DPAD_LEFT, Mapped(80))
        put(KEYCODE_DPAD_DOWN, Mapped(81))
        put(KEYCODE_DPAD_UP, Mapped(82))
        put(KEYCODE_CAPS_LOCK, Mapped(57))
    }

    const val META_SHIFT = 0x00000001
    const val META_ALT = 0x00000002
    const val META_CTRL = 0x00001000
    const val META_META = 0x00010000
    const val META_ALT_LEFT = 0x00000010
    const val META_ALT_RIGHT = 0x00000020
    const val META_SHIFT_LEFT = 0x00000040
    const val META_SHIFT_RIGHT = 0x00000080
    const val META_CTRL_LEFT = 0x00002000
    const val META_CTRL_RIGHT = 0x00004000
    const val META_META_LEFT = 0x00020000
    const val META_META_RIGHT = 0x00040000

    const val KEYCODE_0 = 7
    const val KEYCODE_1 = 8
    const val KEYCODE_A = 29
    const val KEYCODE_COMMA = 55
    const val KEYCODE_PERIOD = 56
    const val KEYCODE_ALT_LEFT = 57
    const val KEYCODE_ALT_RIGHT = 58
    const val KEYCODE_SHIFT_LEFT = 59
    const val KEYCODE_SHIFT_RIGHT = 60
    const val KEYCODE_TAB = 61
    const val KEYCODE_SPACE = 62
    const val KEYCODE_ENTER = 66
    const val KEYCODE_DEL = 67
    const val KEYCODE_GRAVE = 68
    const val KEYCODE_MINUS = 69
    const val KEYCODE_EQUALS = 70
    const val KEYCODE_LEFT_BRACKET = 71
    const val KEYCODE_RIGHT_BRACKET = 72
    const val KEYCODE_BACKSLASH = 73
    const val KEYCODE_SEMICOLON = 74
    const val KEYCODE_APOSTROPHE = 75
    const val KEYCODE_SLASH = 76
    const val KEYCODE_AT = 77
    const val KEYCODE_PLUS = 81
    const val KEYCODE_PAGE_UP = 92
    const val KEYCODE_PAGE_DOWN = 93
    const val KEYCODE_ESCAPE = 111
    const val KEYCODE_FORWARD_DEL = 112
    const val KEYCODE_CTRL_LEFT = 113
    const val KEYCODE_CTRL_RIGHT = 114
    const val KEYCODE_CAPS_LOCK = 115
    const val KEYCODE_META_LEFT = 117
    const val KEYCODE_META_RIGHT = 118
    const val KEYCODE_MOVE_HOME = 122
    const val KEYCODE_MOVE_END = 123
    const val KEYCODE_INSERT = 124
    const val KEYCODE_DPAD_UP = 19
    const val KEYCODE_DPAD_DOWN = 20
    const val KEYCODE_DPAD_LEFT = 21
    const val KEYCODE_DPAD_RIGHT = 22
    const val KEYCODE_F1 = 131
    const val KEYCODE_STAR = 17
    const val KEYCODE_POUND = 18
}
