/* Copyright (C) 2026 Victorious Keyboard Contributors
 * Licensed under the Apache License, Version 2.0. See LICENSE.
 */
package com.victorious.keyboard.app.settings.usb

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.victorious.keyboard.R
import com.victorious.keyboard.app.FlorisPreferenceStore
import com.victorious.keyboard.ime.hidinput.HidSessions
import com.victorious.keyboard.ime.usb.UsbKeyboardController.Phase
import com.victorious.keyboard.lib.compose.FlorisScreen
import dev.patrickgold.jetpref.datastore.model.observeAsState
import org.florisboard.lib.compose.stringRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UsbKeyboardScreen() = FlorisScreen {
    title = stringRes(R.string.usb_keyboard_title)
    previewFieldVisible = false
    val context = LocalContext.current
    val prefs by FlorisPreferenceStore
    val keepAlive by prefs.fleet.victorLaunchMouse.observeAsState()
    // Process-wide so a connected session can stay up for VictorLaunch while that switch is on.
    val controller = remember { HidSessions.usb(context) }
    val state by controller.state.collectAsState()
    val owner = LocalLifecycleOwner.current
    val panel = remember { HidPanelState() } // Never saved or backed up.
    var confirm by remember { mutableStateOf(false) }
    val active = state.phase == Phase.ACTIVE
    val running = state.phase in listOf(Phase.STARTING, Phase.ACTIVE, Phase.SENDING, Phase.STOPPING)

    DisposableEffect(owner, controller, keepAlive) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                panel.clear()
                if (keepAlive != true) controller.stop()
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            if (keepAlive != true) controller.stop()
        }
    }

    content {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringRes(R.string.usb_keyboard_intro))
            Text(stringRes(when (state.phase) {
                Phase.IDLE -> R.string.usb_keyboard_idle
                Phase.STARTING -> R.string.usb_keyboard_starting
                Phase.ACTIVE -> R.string.usb_keyboard_active
                Phase.SENDING -> R.string.usb_keyboard_sending
                Phase.STOPPING -> R.string.usb_keyboard_stopping
                Phase.ERROR -> when (state.error) {
                    "CONFIGFS_MISSING", "UDC_MISSING", "HID_UNSUPPORTED", "HID_NODE_MISSING" -> R.string.usb_keyboard_unsupported
                    "HOST_NOT_CONFIGURED" -> R.string.usb_keyboard_no_host
                    "RESTORE_FAILED", "STALE_GADGET" -> R.string.usb_keyboard_restore_failed
                    "ROOT_REQUIRED", "HELPER_EXITED", "TIMEOUT" -> R.string.usb_keyboard_root_error
                    "NO_ACTIVE_GADGET", "MULTIPLE_GADGETS", "USB_BUSY", "USB_BIND", "AMBIGUOUS_NODE" -> R.string.usb_keyboard_usb_busy
                    else -> R.string.usb_keyboard_error
                }
            }))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { confirm = true }, enabled = !running) { Text(stringRes(R.string.usb_keyboard_start)) }
                OutlinedButton(onClick = { panel.modifiers = 0; controller.stop() }, enabled = running && state.phase != Phase.STOPPING) {
                    Text(stringRes(R.string.usb_keyboard_stop))
                }
            }
            HidInputPanel(active = active, sink = controller, panel = panel)
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(stringRes(R.string.usb_keyboard_start)) },
        text = { Text(stringRes(R.string.usb_keyboard_confirm)) },
        confirmButton = { TextButton(onClick = { confirm = false; controller.start() }) { Text(stringRes(R.string.usb_keyboard_start)) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringRes(R.string.action__cancel)) } },
    )
}
