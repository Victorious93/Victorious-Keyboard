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

package com.victorious.keyboard.ime.fleettheme

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The latest theme decision. Nothing is written to preferences or to the provider.
 *
 * [raw] is what the VictorLaunch read decided. [state] is what the keyboard and Settings paint: the same as [raw]
 * while the person follows VictorLaunch's colors, and [FleetThemeState.Absent] (their own theme) once they turn
 * that off, for example by tapping the Theme quick button.
 */
object FleetThemeRuntime {
    private val _raw = MutableStateFlow<FleetThemeState>(FleetThemeState.Absent)
    val raw: StateFlow<FleetThemeState> = _raw.asStateFlow()

    private val _follow = MutableStateFlow(true)
    val follow: StateFlow<Boolean> = _follow.asStateFlow()

    private val _state = MutableStateFlow<FleetThemeState>(FleetThemeState.Absent)
    val state: StateFlow<FleetThemeState> = _state.asStateFlow()

    fun publish(next: FleetThemeState) {
        _raw.value = next
        recompute()
    }

    fun setFollow(follow: Boolean) {
        _follow.value = follow
        recompute()
    }

    @Synchronized
    private fun recompute() {
        _state.value = FleetThemeGate.effective(_raw.value, _follow.value)
    }
}

object FleetThemeGate {
    /** While [follow] is false the person's own theme and colors are used, whatever VictorLaunch publishes. */
    fun effective(raw: FleetThemeState, follow: Boolean): FleetThemeState =
        if (follow) raw else FleetThemeState.Absent

    /** True when VictorLaunch's colors are painted over the person's own choice right now. */
    fun overridesOwnTheme(raw: FleetThemeState, follow: Boolean): Boolean =
        effective(raw, follow) !is FleetThemeState.Absent
}
