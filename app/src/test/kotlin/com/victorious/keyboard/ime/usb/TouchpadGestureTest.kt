/* Copyright (C) 2026 Victorious Keyboard Contributors
 * Licensed under the Apache License, Version 2.0. See LICENSE.
 */
package com.victorious.keyboard.ime.usb

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class TouchpadGestureTest : FunSpec({
    test("a short still touch is a left click") {
        val g = TouchpadGesture(slopPx = 10f)
        g.down(100f, 100f, 0)
        g.move(104f, 103f) shouldBe null
        g.up() shouldBe TouchpadOutput.Click(UsbHidMouse.LEFT)
    }

    test("a still hold is one right click and no left click") {
        val g = TouchpadGesture(slopPx = 10f, longPressMs = 500)
        g.down(0f, 0f, 0)
        g.hold(400) shouldBe null
        g.hold(500) shouldBe TouchpadOutput.Click(UsbHidMouse.RIGHT)
        g.hold(900) shouldBe null
        g.move(30f, 0f) shouldBe null
        g.up() shouldBe null
    }

    test("a drag moves the pointer from where the finger landed, with no click") {
        val g = TouchpadGesture(slopPx = 10f, gain = 1f)
        g.down(0f, 0f, 0)
        g.move(5f, 0f) shouldBe null
        g.move(12f, 0f) shouldBe TouchpadOutput.Move(12, 0)
        g.move(12f, -8f) shouldBe TouchpadOutput.Move(0, -8)
        g.hold(5_000) shouldBe null
        g.up() shouldBe null
    }

    test("vertical drags move the pointer up and down") {
        val g = TouchpadGesture(slopPx = 10f, gain = 1.5f)
        g.down(50f, 50f, 0)
        g.move(50f, 70f) shouldBe TouchpadOutput.Move(0, 30)
        g.move(50f, 60f) shouldBe TouchpadOutput.Move(0, -15)
    }

    test("small moves add up instead of being lost") {
        val g = TouchpadGesture(slopPx = 1f, gain = 1f)
        g.down(0f, 0f, 0)
        g.move(1.4f, 0f) shouldBe TouchpadOutput.Move(1, 0)
        g.move(1.45f, 0f) shouldBe null
        g.move(2.2f, 0f) shouldBe TouchpadOutput.Move(1, 0)
    }

    test("a cancelled touch sends nothing") {
        val g = TouchpadGesture(slopPx = 10f)
        g.down(0f, 0f, 0)
        g.cancel()
        g.move(50f, 50f) shouldBe null
        g.up() shouldBe null
    }

    test("the scroll strip turns travel into wheel steps, up is positive") {
        val s = ScrollStripGesture(stepPx = 24f)
        s.move(-30f) shouldBe 1
        s.move(-20f) shouldBe 1
        s.move(48f) shouldBe -1
        s.reset()
        s.move(-10f) shouldBe 0
    }
})
