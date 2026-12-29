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

package com.victorious.keyboard.ime.theme.colors

import com.victorious.keyboard.ime.fleettheme.FleetThemeGate
import com.victorious.keyboard.ime.fleettheme.FleetThemeRuntime
import com.victorious.keyboard.ime.fleettheme.FleetThemeSnapshot
import com.victorious.keyboard.ime.fleettheme.FleetThemeState
import com.victorious.keyboard.ime.fleettheme.FleetPalette
import com.victorious.keyboard.ime.fleettheme.keyboardPalette
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class ThemeQuickActionTest : FunSpec({
    val applied = FleetThemeState.Applied(
        FleetThemeSnapshot(
            schemaVersion = 1,
            mode = "NEON_FLEET",
            iconStyle = "SYSTEM",
            iconPackPackage = "",
            updatedAtMs = 0L,
            palette = FleetPalette(1, 2, 3, 4, 5, 6, 7, 8, 9),
            keyboard = KeyboardPalette(1, 2, 3, 4, 5, 6),
        ),
    )
    val neonIds = listOf("victorious_black", "victorious_neon")

    test("next walks every preset once and wraps") {
        var palette = KeyboardPalettes.presets.first().palette
        val seen = mutableListOf(palette)
        repeat(KeyboardPalettes.presets.size - 1) {
            palette = KeyboardPalettes.next(palette)
            seen += palette
        }
        seen shouldBe KeyboardPalettes.presets.map { it.palette }
        KeyboardPalettes.next(palette) shouldBe KeyboardPalettes.presets.first().palette
    }

    test("custom colors move to the first preset") {
        val custom = KeyboardPalettes.Black.copy(primary = 0xFF123456.toInt())
        KeyboardPalettes.next(custom) shouldBe KeyboardPalettes.presets.first().palette
    }

    test("every stored preset round-trips so the cycle never sticks") {
        for (preset in KeyboardPalettes.presets) {
            val stored = KeyboardPaletteCodec.decode(KeyboardPaletteCodec.encode(preset.palette))
            KeyboardPalettes.next(stored) shouldNotBe preset.palette
        }
    }

    test("regression: a tap under VictorLaunch's colors stops following them") {
        for (fleet in listOf(applied, FleetThemeState.NotPinned)) {
            val result = ThemeQuickAction.tap(fleet, followFleet = true, current = KeyboardPalettes.Black, neonIds)
            result.stopFollowingFleet shouldBe true
            result.next shouldBe KeyboardPalettes.next(KeyboardPalettes.Black)
            // Once following is off, the keyboard paints the person's own palette again.
            FleetThemeGate.effective(fleet, follow = false).keyboardPalette() shouldBe null
        }
    }

    test("no VictorLaunch, or already not following: the tap only changes colors") {
        ThemeQuickAction.tap(FleetThemeState.Absent, true, KeyboardPalettes.Black, neonIds).stopFollowingFleet shouldBe false
        ThemeQuickAction.tap(applied, false, KeyboardPalettes.Black, neonIds).stopFollowingFleet shouldBe false
    }

    test("themes that ignore keyboard colors are reported") {
        ThemeQuickAction.tap(FleetThemeState.Absent, true, KeyboardPalettes.Black, listOf("floris_day", "floris_night"))
            .colorsHiddenByTheme shouldBe true
        ThemeQuickAction.tap(FleetThemeState.Absent, true, KeyboardPalettes.Black, listOf("floris_day", "victorious_neon"))
            .colorsHiddenByTheme shouldBe false
    }

    test("runtime state follows the switch") {
        try {
            FleetThemeRuntime.setFollow(true)
            FleetThemeRuntime.publish(applied)
            FleetThemeRuntime.state.value shouldBe applied
            FleetThemeRuntime.setFollow(false)
            FleetThemeRuntime.state.value shouldBe FleetThemeState.Absent
            FleetThemeRuntime.raw.value shouldBe applied
        } finally {
            FleetThemeRuntime.setFollow(true)
            FleetThemeRuntime.publish(FleetThemeState.Absent)
        }
    }
})
