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
import com.victorious.keyboard.ime.fleettheme.FleetThemeState

/**
 * What one tap on the Theme ("Next colors") quick button does. Pure, so it is JVM-tested.
 *
 * Before this existed the tap only stored the next preset. While VictorLaunch published a fleet theme, the
 * keyboard painted VictorLaunch's colors (or the built-in black theme when VictorLaunch was not pinned) instead
 * of the stored preset, so the tap changed nothing on screen.
 */
object ThemeQuickAction {
    data class Result(
        /** The preset to store as the keyboard's own colors. */
        val next: KeyboardPalette,
        /** True when the tap must stop following VictorLaunch's colors so [next] can show. */
        val stopFollowingFleet: Boolean,
        /** True when none of the person's own themes take keyboard colors, so [next] cannot show anywhere. */
        val colorsHiddenByTheme: Boolean,
    )

    /**
     * @param ownThemeIds component ids of the person's chosen day and night themes.
     */
    fun tap(
        fleet: FleetThemeState,
        followFleet: Boolean,
        current: KeyboardPalette,
        ownThemeIds: Collection<String>,
    ): Result = Result(
        next = KeyboardPalettes.next(current),
        stopFollowingFleet = FleetThemeGate.overridesOwnTheme(fleet, followFleet),
        colorsHiddenByTheme = ownThemeIds.none { KeyboardColorOverlay.appliesTo(it) },
    )
}
