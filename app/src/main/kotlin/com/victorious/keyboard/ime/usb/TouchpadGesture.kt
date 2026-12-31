/* Copyright (C) 2026 Victorious Keyboard Contributors
 * Licensed under the Apache License, Version 2.0. See LICENSE.
 */
package com.victorious.keyboard.ime.usb

import kotlin.math.hypot
import kotlin.math.roundToInt

/** What one touch on the touchpad turns into. */
sealed interface TouchpadOutput {
    data class Move(val dx: Int, val dy: Int) : TouchpadOutput
    data class Click(val button: Int) : TouchpadOutput
}

/**
 * Turns one finger on the touchpad into pointer moves and clicks. A short touch that stays
 * within [slopPx] is a left click, a still hold of [longPressMs] a right click, and anything
 * that travels past [slopPx] moves the pointer, starting from where the finger first landed so
 * no motion is lost. Pure, so the screen can hand it every touch and tests can drive it.
 */
class TouchpadGesture(
    private val slopPx: Float,
    private val longPressMs: Long = 500,
    private val gain: Float = 1.5f,
) {
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var downAt = 0L
    private var dragging = false
    private var longFired = false
    private var tracking = false
    private var remainderX = 0f
    private var remainderY = 0f

    fun down(x: Float, y: Float, timeMs: Long) {
        downX = x; downY = y; lastX = x; lastY = y; downAt = timeMs
        dragging = false; longFired = false; tracking = true
        remainderX = 0f; remainderY = 0f
    }

    fun move(x: Float, y: Float): TouchpadOutput.Move? {
        if (!tracking) return null
        if (!dragging) {
            if (longFired || hypot(x - downX, y - downY) <= slopPx) return null
            dragging = true
            lastX = downX; lastY = downY
        }
        remainderX += (x - lastX) * gain
        remainderY += (y - lastY) * gain
        lastX = x; lastY = y
        val dx = remainderX.roundToInt()
        val dy = remainderY.roundToInt()
        remainderX -= dx
        remainderY -= dy
        return if (dx == 0 && dy == 0) null else TouchpadOutput.Move(dx, dy)
    }

    /** Called while the finger is down and still; a long enough hold is a right click, once. */
    fun hold(timeMs: Long): TouchpadOutput.Click? {
        if (!tracking || dragging || longFired || timeMs - downAt < longPressMs) return null
        longFired = true
        return TouchpadOutput.Click(UsbHidMouse.RIGHT)
    }

    fun up(): TouchpadOutput.Click? {
        if (!tracking) return null
        tracking = false
        return if (!dragging && !longFired) TouchpadOutput.Click(UsbHidMouse.LEFT) else null
    }

    /** The touch was taken away (another app's window, the screen going off): send nothing more. */
    fun cancel() {
        tracking = false
    }
}

/** The scroll strip: finger travel in pixels to wheel steps, up the strip being wheel up. */
class ScrollStripGesture(private val stepPx: Float) {
    private var remainder = 0f

    fun reset() {
        remainder = 0f
    }

    fun move(dy: Float): Int {
        remainder -= dy / stepPx
        val steps = remainder.toInt()
        remainder -= steps
        return steps
    }
}
