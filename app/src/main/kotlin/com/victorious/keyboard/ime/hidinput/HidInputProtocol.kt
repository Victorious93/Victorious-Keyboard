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

/**
 * Bound Messenger contract VictorLaunch uses to drive a connected USB or Bluetooth HID link.
 * Names here are the contract: do not rename them.
 */
object HidInputProtocol {
    const val ACTION = "com.victorious.keyboard.action.HID_INPUT"

    const val MOVE = 1
    const val CLICK = 2
    const val SCROLL = 3
    const val TEXT = 4
    const val KEY = 5
    const val STATUS = 6

    const val KEY_DX = "dx"
    const val KEY_DY = "dy"
    const val KEY_BUTTON = "button"
    const val KEY_DOWN = "down"
    const val KEY_UP = "up"
    const val KEY_WHEEL = "wheel"
    const val KEY_TEXT = "text"
    const val KEY_KEYCODE = "keycode"
    const val KEY_META = "meta"
    const val KEY_TRANSPORT = "transport"
    const val KEY_CONNECTED = "connected"
    const val KEY_ENABLED = "enabled"

    const val TRANSPORT_USB = "usb"
    const val TRANSPORT_BLUETOOTH = "bluetooth"
    const val TRANSPORT_NONE = "none"

    const val BUTTON_LEFT = 1
    const val BUTTON_RIGHT = 2
    const val BUTTON_MIDDLE = 3

    const val RATE_LIMIT_PER_SECOND = 250
    const val MAX_TEXT = 256

    val allowedPackages = setOf("com.victorious.launch", "com.victorious.launch.debug")

    /**
     * UID stamped on a Messenger message while the binder call is still running.
     * [android.os.Message.UID_NONE] is -1. After the message is posted to the main
     * looper, `Binder.getCallingUid()` is this process, so a missing stamp must
     * not be replaced with it.
     */
    fun callerUid(sendingUid: Int): Int? = if (sendingUid >= 0) sendingUid else null
}
