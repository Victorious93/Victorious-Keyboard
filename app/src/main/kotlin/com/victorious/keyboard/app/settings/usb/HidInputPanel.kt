/* Copyright (C) 2026 Victorious Keyboard Contributors
 * Licensed under the Apache License, Version 2.0. See LICENSE.
 */
package com.victorious.keyboard.app.settings.usb

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.victorious.keyboard.R
import com.victorious.keyboard.ime.usb.HidInputSink
import com.victorious.keyboard.ime.usb.UsbHidKeyboard
import com.victorious.keyboard.ime.usb.UsbHidMouse
import com.victorious.keyboard.ime.usb.UsbKey
import kotlin.math.roundToInt
import org.florisboard.lib.compose.stringRes

/** The draft, shortcut key and modifiers of the panel. Memory only: never saved or backed up. */
@Stable
class HidPanelState {
    var draft by mutableStateOf("")
    var modifiers by mutableIntStateOf(0)
    var shortcutKey by mutableStateOf("")
    var invalidText by mutableStateOf(false)

    fun clear() {
        draft = ""
        shortcutKey = ""
        modifiers = 0
        invalidText = false
    }
}

/**
 * Touchpad, scroll strip, click buttons, text draft, special keys and shortcuts. Shared by the USB and the Bluetooth
 * screens; only [sink] decides how the reports travel. Nothing is sent unless [active].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HidInputPanel(active: Boolean, sink: HidInputSink, panel: HidPanelState) {
    val scrollStep = with(LocalDensity.current) { 24.dp.toPx() }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringRes(R.string.usb_keyboard_touchpad_help))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                Box(Modifier.fillMaxWidth().height(180.dp)
                    .pointerInput(active) {
                        if (active) detectTapGestures(
                            onTap = { sink.click(UsbHidMouse.LEFT) },
                            onLongPress = { sink.click(UsbHidMouse.RIGHT) },
                        )
                    }
                    .pointerInput(active) {
                        var remainderX = 0f
                        var remainderY = 0f
                        if (active) detectDragGestures(onDrag = { change, amount ->
                            change.consume()
                            remainderX += amount.x * 1.5f
                            remainderY += amount.y * 1.5f
                            val x = remainderX.roundToInt()
                            val y = remainderY.roundToInt()
                            remainderX -= x
                            remainderY -= y
                            sink.move(x, y)
                        })
                    }, contentAlignment = Alignment.Center) {
                    Text(stringRes(R.string.usb_keyboard_touchpad))
                }
            }
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.medium) {
                Box(Modifier.width(64.dp).height(180.dp).pointerInput(active, scrollStep) {
                    var remainder = 0f
                    if (active) detectVerticalDragGestures(onVerticalDrag = { change, amount ->
                        change.consume()
                        remainder -= amount / scrollStep
                        val steps = remainder.toInt()
                        if (steps != 0) { remainder -= steps; sink.move(wheel = steps) }
                    })
                }, contentAlignment = Alignment.Center) { Text(stringRes(R.string.usb_keyboard_scroll)) }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((label, button) in listOf(R.string.usb_keyboard_left_click to UsbHidMouse.LEFT,
                R.string.usb_keyboard_right_click to UsbHidMouse.RIGHT, R.string.usb_keyboard_middle_click to UsbHidMouse.MIDDLE)) {
                OutlinedButton(onClick = { sink.click(button) }, enabled = active) { Text(stringRes(label)) }
            }
            OutlinedButton(onClick = { sink.move(wheel = 3) }, enabled = active) { Text(stringRes(R.string.usb_keyboard_scroll_up)) }
            OutlinedButton(onClick = { sink.move(wheel = -3) }, enabled = active) { Text(stringRes(R.string.usb_keyboard_scroll_down)) }
        }
        Text(stringRes(R.string.usb_keyboard_text_help))
        OutlinedTextField(
            value = panel.draft,
            onValueChange = { if (it.length <= UsbHidKeyboard.MAX_TEXT) { panel.draft = it; panel.invalidText = false } },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringRes(R.string.usb_keyboard_draft)) },
            enabled = active,
            isError = panel.invalidText,
            supportingText = { Text(stringRes(if (panel.invalidText) R.string.usb_keyboard_ascii_only else R.string.usb_keyboard_text_limit)) },
            maxLines = 4,
        )
        Button(onClick = {
            // Validate everything first; the draft is cleared only once it was actually handed over,
            // and a failed transmission is never retried automatically.
            if (!UsbHidKeyboard.isSupported(panel.draft)) panel.invalidText = true
            else if (sink.sendText(panel.draft)) panel.draft = ""
        }, enabled = active && panel.draft.isNotEmpty()) { Text(stringRes(R.string.usb_keyboard_send)) }
        Text(stringRes(R.string.usb_keyboard_keys_help))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((label, bit) in listOf("Ctrl" to UsbHidKeyboard.CTRL, "Shift" to UsbHidKeyboard.SHIFT,
                "Alt" to UsbHidKeyboard.ALT, "Super" to UsbHidKeyboard.SUPER)) {
                FilterChip(selected = panel.modifiers and bit != 0, onClick = { panel.modifiers = panel.modifiers xor bit },
                    enabled = active, label = { Text(label) })
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (key in UsbKey.entries) {
                OutlinedButton(onClick = { sink.key(key, panel.modifiers); panel.modifiers = 0 }, enabled = active) {
                    Text(when (key) {
                        UsbKey.PAGE_UP -> "PgUp"
                        UsbKey.PAGE_DOWN -> "PgDn"
                        else -> key.name.lowercase().replaceFirstChar { it.uppercase() }
                    })
                }
            }
        }
        Text(stringRes(R.string.usb_keyboard_shortcut_help))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = panel.shortcutKey,
                onValueChange = { panel.shortcutKey = it.takeLast(1) },
                modifier = Modifier.width(96.dp),
                label = { Text(stringRes(R.string.usb_keyboard_shortcut_key)) },
                enabled = active,
                singleLine = true,
            )
            Button(onClick = {
                val key = panel.shortcutKey.firstOrNull() ?: return@Button
                if (runCatching { UsbHidKeyboard.chord(key, panel.modifiers) }.isSuccess) {
                    sink.chord(key, panel.modifiers)
                    panel.modifiers = 0
                } else panel.invalidText = true
            }, enabled = active && panel.shortcutKey.isNotEmpty()) { Text(stringRes(R.string.usb_keyboard_shortcut_send)) }
            OutlinedButton(onClick = { sink.modifierTap(panel.modifiers); panel.modifiers = 0 }, enabled = active && panel.modifiers != 0) {
                Text(stringRes(R.string.usb_keyboard_modifier_tap))
            }
        }
        OutlinedButton(onClick = { panel.modifiers = 0; sink.release() }, enabled = active) {
            Text(stringRes(R.string.usb_keyboard_release))
        }
    }
}
