/* Copyright (C) 2026 Victorious Keyboard Contributors
 * Licensed under the Apache License, Version 2.0. See LICENSE.
 */
package com.victorious.keyboard.app.settings.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.victorious.keyboard.R
import com.victorious.keyboard.app.FlorisPreferenceStore
import com.victorious.keyboard.app.LocalNavController
import com.victorious.keyboard.app.Routes
import com.victorious.keyboard.app.settings.usb.HidInputPanel
import com.victorious.keyboard.app.settings.usb.HidPanelState
import com.victorious.keyboard.ime.bthid.BluetoothHidController
import com.victorious.keyboard.ime.bthid.BluetoothHidController.Phase
import com.victorious.keyboard.ime.bthid.BluetoothHidLink.Reason
import com.victorious.keyboard.ime.hidinput.HidSessions
import com.victorious.keyboard.lib.compose.FlorisScreen
import dev.patrickgold.jetpref.datastore.model.observeAsState
import org.florisboard.lib.compose.stringRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BluetoothKeyboardScreen() = FlorisScreen {
    title = stringRes(R.string.bt_keyboard_title)
    previewFieldVisible = false
    val context = LocalContext.current
    val navController = LocalNavController.current
    val prefs by FlorisPreferenceStore
    val keepAlive by prefs.fleet.victorLaunchMouse.observeAsState()
    // Creating the controller registers nothing; Bluetooth is only touched after Start is confirmed.
    val controller = remember { HidSessions.bluetooth(context) }
    val owner = LocalLifecycleOwner.current
    val panel = remember { HidPanelState() } // Never saved or backed up.
    var confirm by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) controller?.start() else permissionDenied = true
    }

    DisposableEffect(owner, controller, keepAlive) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                panel.clear()
                if (keepAlive != true) controller?.stop()
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            if (keepAlive != true) controller?.stop()
        }
    }

    content {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringRes(R.string.bt_keyboard_intro))
            if (controller == null) {
                Text(stringRes(R.string.bt_keyboard_too_old))
                OutlinedButton(onClick = { navController.navigate(Routes.Settings.UsbKeyboard) }) {
                    Text(stringRes(R.string.bt_keyboard_use_usb))
                }
            } else {
                BluetoothControls(controller, panel, permissionDenied, onStart = { permissionDenied = false; confirm = true })
            }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(stringRes(R.string.bt_keyboard_start)) },
        text = { Text(stringRes(R.string.bt_keyboard_confirm)) },
        confirmButton = {
            TextButton(onClick = {
                confirm = false
                val missing = missingPermissions(context)
                if (missing.isEmpty()) controller?.start() else permissions.launch(missing)
            }) { Text(stringRes(R.string.bt_keyboard_start)) }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringRes(R.string.action__cancel)) } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BluetoothControls(controller: BluetoothHidController, panel: HidPanelState, permissionDenied: Boolean, onStart: () -> Unit) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val state by controller.state.collectAsState()
    val active = state.phase == Phase.CONNECTED
    val running = state.phase !in listOf(Phase.IDLE, Phase.ERROR)
    if (permissionDenied && !running) {
        Text(stringRes(R.string.bt_keyboard_permission), color = MaterialTheme.colorScheme.error)
    }
    when (state.phase) {
        Phase.CONNECTED, Phase.SENDING -> {
            // The host's name is shown as given and never passed through a format string.
            Text(stringRes(R.string.bt_keyboard_connected_to) + " " + (state.host ?: ""), style = MaterialTheme.typography.titleMedium)
            Text(stringRes(if (state.phase == Phase.SENDING) R.string.bt_keyboard_sending else R.string.bt_keyboard_connected_help))
        }
        else -> Text(stringRes(phaseText(state.phase, state.error)))
    }
    if (state.error != null && state.phase in listOf(Phase.WAITING, Phase.CONNECTED)) {
        Text(stringRes(errorText(state.error)), color = MaterialTheme.colorScheme.error)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onStart, enabled = !running) {
            Text(stringRes(R.string.bt_keyboard_start))
        }
        OutlinedButton(onClick = { panel.modifiers = 0; controller.stop() }, enabled = running && state.phase != Phase.STOPPING) {
            Text(stringRes(R.string.bt_keyboard_stop))
        }
        if (state.phase == Phase.ERROR && state.error == Reason.BLUETOOTH_OFF) {
            OutlinedButton(onClick = { askToEnable(context) }) { Text(stringRes(R.string.bt_keyboard_turn_on)) }
        }
        if (state.phase == Phase.WAITING) {
            OutlinedButton(onClick = { askToBeVisible(context) }) { Text(stringRes(R.string.bt_keyboard_make_visible)) }
        }
    }
    if (state.phase == Phase.WAITING) {
        val hosts = remember(state.phase) { controller.pairedHosts() }
        Text(stringRes(R.string.bt_keyboard_paired), style = MaterialTheme.typography.titleSmall)
        if (hosts.isEmpty()) Text(stringRes(R.string.bt_keyboard_paired_none))
        for (host in hosts) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(host.name, Modifier.weight(1f))
                OutlinedButton(onClick = { controller.connect(host.address) }) { Text(stringRes(R.string.bt_keyboard_connect)) }
            }
        }
    }
    HidInputPanel(active = active, sink = controller, panel = panel)
    OutlinedButton(onClick = { navController.navigate(Routes.Settings.UsbKeyboard) }, enabled = !running) {
        Text(stringRes(R.string.bt_keyboard_use_usb))
    }
}

private fun phaseText(phase: Phase, error: String?): Int = when (phase) {
    Phase.IDLE -> R.string.bt_keyboard_idle
    Phase.STARTING -> R.string.bt_keyboard_starting
    Phase.WAITING -> R.string.bt_keyboard_waiting
    Phase.CONNECTING -> R.string.bt_keyboard_connecting
    Phase.CONNECTED -> R.string.bt_keyboard_connected_help
    Phase.SENDING -> R.string.bt_keyboard_sending
    Phase.STOPPING -> R.string.bt_keyboard_stopping
    Phase.ERROR -> errorText(error)
}

private fun errorText(error: String?): Int = when (error) {
    Reason.BLUETOOTH_UNAVAILABLE -> R.string.bt_keyboard_no_bluetooth
    Reason.BLUETOOTH_OFF -> R.string.bt_keyboard_off
    Reason.PERMISSION_DENIED -> R.string.bt_keyboard_permission
    Reason.HID_DEVICE_UNSUPPORTED -> R.string.bt_keyboard_unsupported
    Reason.REGISTER_FAILED -> R.string.bt_keyboard_register_failed
    Reason.HID_TAKEN -> R.string.bt_keyboard_taken
    Reason.CONNECT_FAILED -> R.string.bt_keyboard_connect_failed
    Reason.SEND_FAILED -> R.string.bt_keyboard_send_failed
    else -> R.string.bt_keyboard_error
}

/** Android 12+ asks at runtime; older versions grant the install-time BLUETOOTH permission (maxSdkVersion 30). */
private fun missingPermissions(context: Context): Array<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE)
            .filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
            .toTypedArray()
    } else emptyArray()

// Both are Android's own confirmation dialogs; the user decides there. Permissions were requested before Start.
@SuppressLint("MissingPermission")
private fun askToBeVisible(context: Context) {
    val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
        .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 120)
    try { context.startActivity(intent) } catch (_: ActivityNotFoundException) { } catch (_: SecurityException) { }
}

@SuppressLint("MissingPermission")
private fun askToEnable(context: Context) {
    try { context.startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) } catch (_: ActivityNotFoundException) { } catch (_: SecurityException) { }
}
