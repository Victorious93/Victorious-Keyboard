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

package com.victorious.keyboard.hidinput

import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import com.victorious.keyboard.app.FlorisPreferenceStore
import com.victorious.keyboard.ime.hidinput.HidInputCaller
import com.victorious.keyboard.ime.hidinput.HidInputDispatcher
import com.victorious.keyboard.ime.hidinput.HidInputMessage
import com.victorious.keyboard.ime.hidinput.HidInputProtocol
import com.victorious.keyboard.ime.hidinput.HidInputRateLimiter
import com.victorious.keyboard.ime.hidinput.HidLinkRegistry
import com.victorious.keyboard.lib.fleet.CertDigest

/**
 * Bound Messenger for VictorLaunch's home-screen trackpad. The caller's UID is the one Messenger
 * stamped on the message. Reading it later on this handler would see this process instead of the caller.
 * Only `com.victorious.launch` and `com.victorious.launch.debug` with the fleet-theme certificate pin
 * are accepted. The toggle is off by default; while it is off nothing is sent to the PC.
 */
class HidInputService : Service() {
    private val prefs by FlorisPreferenceStore
    private val messenger = Messenger(Incoming())
    private val limiter = HidInputRateLimiter()
    private val dispatcher = HidInputDispatcher(
        enabled = {
            try {
                prefs.fleet.victorLaunchMouse.get()
            } catch (_: Exception) {
                false
            }
        },
        links = { HidLinkRegistry.snapshot() },
    )

    override fun onBind(intent: Intent?): IBinder? {
        if (intent?.action != HidInputProtocol.ACTION) return null
        return messenger.binder
    }

    private inner class Incoming : Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            val callerUid = HidInputProtocol.callerUid(msg.sendingUid) ?: return
            if (!authorized(callerUid)) return
            if (!limiter.allow(callerUid)) return
            val incoming = read(msg) ?: return
            val status = dispatcher.handle(incoming) ?: return
            val replyTo = msg.replyTo ?: return
            val outgoing = Message.obtain(null, HidInputProtocol.STATUS)
            outgoing.data = Bundle().apply {
                putString(HidInputProtocol.KEY_TRANSPORT, status.transport)
                putBoolean(HidInputProtocol.KEY_CONNECTED, status.connected)
                putBoolean(HidInputProtocol.KEY_ENABLED, status.enabled)
            }
            try {
                replyTo.send(outgoing)
            } catch (_: Exception) {
                // The caller is already gone.
            }
        }
    }

    private fun authorized(callingUid: Int): Boolean {
        val identity = Binder.clearCallingIdentity()
        try {
            val packages = packageManager.getPackagesForUid(callingUid)?.toList().orEmpty()
            return HidInputCaller.authorized(packages) { packageName -> certificates(packageName) }
        } catch (_: Exception) {
            return false
        } finally {
            Binder.restoreCallingIdentity(identity)
        }
    }

    private fun certificates(packageName: String): List<String> {
        return try {
            val encoded = if (Build.VERSION.SDK_INT >= 28) {
                val info = packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                info.signingInfo?.apkContentsSigners?.map { it.toByteArray() }.orEmpty()
            } else {
                @Suppress("DEPRECATION")
                val info = packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                info.signatures?.map { it.toByteArray() }.orEmpty()
            }
            encoded.map { CertDigest.sha256(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun read(msg: Message): HidInputMessage? {
        val data = msg.data ?: Bundle()
        return try {
            HidInputMessage(
                what = msg.what,
                dx = data.getInt(HidInputProtocol.KEY_DX),
                dy = data.getInt(HidInputProtocol.KEY_DY),
                button = data.getInt(HidInputProtocol.KEY_BUTTON),
                hasDown = data.containsKey(HidInputProtocol.KEY_DOWN),
                down = data.getBoolean(HidInputProtocol.KEY_DOWN),
                hasUp = data.containsKey(HidInputProtocol.KEY_UP),
                up = data.getBoolean(HidInputProtocol.KEY_UP),
                wheel = data.getInt(HidInputProtocol.KEY_WHEEL),
                text = data.getString(HidInputProtocol.KEY_TEXT),
                keycode = data.getInt(HidInputProtocol.KEY_KEYCODE),
                meta = data.getInt(HidInputProtocol.KEY_META),
            )
        } catch (_: Exception) {
            null
        }
    }
}
