# Bluetooth keyboard and mouse

By Victorious — Victorious Framework

## Use

Open **Settings → Tools → Bluetooth keyboard and mouse** and tap **Start Bluetooth keyboard**. The first time, Android
asks for the **Nearby devices** permission (Android 12 and newer). Then:

- **A new PC or phone:** tap **Make phone visible (2 min)**, confirm Android's prompt, and pick this phone in the other
  device's Bluetooth settings (Windows: Settings → Bluetooth & devices → Add device → Bluetooth). Confirm the pairing
  on both devices.
- **A device paired before:** connect from its own Bluetooth settings, or tap **Connect** next to it in the list.

Once it shows **Connected to: …**, the same panel as the USB mode works: touchpad (slide to move, tap for left click,
long-press for right click), scroll strip, click and scroll buttons, a text draft sent with **Send text**, special keys,
Ctrl/Shift/Alt/Super, shortcuts and modifier taps. A touch that starts on the touchpad or scroll strip stays
there, so the page never scrolls under it; before you connect, the pad says so and sends nothing. Use the **US English** keyboard layout on the device you control.
Text rules are the USB mode's: US ASCII letters, numbers, punctuation, tabs and newlines, up to 256 characters, and a
draft with any unsupported character is not sent at all. See `docs/USB_KEYBOARD_MOUSE.md` for the panel itself.

**Stop**, leaving the screen, rotating or locking the phone ends the session: the Bluetooth keyboard is unregistered and
the other device sees it disconnect. Start again to reconnect. The pairing stays, so the next connection needs no new
pairing.

## Requirements and limitations

- Android 9 or newer (`BluetoothHidDevice`, API 28). On Android 8 the screen says so and offers the USB mode.
- The phone maker must have kept Android's **HID device** Bluetooth profile switched on. Some builds remove or disable
  it. The app detects this (Android refuses the profile, or never connects it within 5 seconds) and says
  *This phone cannot act as a Bluetooth keyboard* instead of pretending. **Which phones do this is not known here.**
- Only one app at a time can be a Bluetooth keyboard. If another app holds the role, starting fails with a message,
  and if another app takes it over during a session, the session ends with a message.
- This is a report-ID HID device (keyboard ID 1, mouse ID 2, the same report descriptor as the USB mode). It does not
  offer boot protocol, so it will not work in a PC's BIOS or boot menu.
- No delivery acknowledgement from the other device. If a send fails part-way, the app stops sending, tries to release
  every key and button, and says *The last keys or clicks may not have reached the device*. Nothing is resent.
- One host at a time. Connecting a second device while one is connected is not supported.

## Permissions and privacy

| Permission | Android | Why |
|---|---|---|
| `BLUETOOTH_CONNECT` | 12+ (runtime) | Register the HID app, list paired devices and their names, connect, send reports |
| `BLUETOOTH_ADVERTISE` | 12+ (runtime) | Android's own *make this phone visible* prompt |
| `BLUETOOTH` (`maxSdkVersion=30`) | 9–11 (install time) | The same calls on older Android |

No `BLUETOOTH_SCAN` and no location permission: the app never searches for devices; the other device pairs from its own
settings. No `BLUETOOTH_ADMIN`. `android.hardware.bluetooth` is declared as not required, so the app still installs on
phones without Bluetooth.

Off by default. Nothing starts in the background, at boot or from the hub bridge. The HID app is registered only while
this screen is open and only after Start is confirmed. Only explicit input on this screen is sent, and only to the
connected device. Normal IME typing, other apps, passwords and the clipboard are never captured for it. The draft is
memory-only, cleared on sending and when leaving the screen, and is not backed up. Reports, typed text and device names
are not logged. No internet use. `BluetoothHidReportsTest` checks the permission set and that this code does not reach
the IME, the clipboard or a logger.

## For VictorLaunch

The manifest has `<meta-data android:name="com.victorious.keyboard.feature.BLUETOOTH_HID" android:value="true"/>` and
the screen's deep link is `ui://florisboard/settings/bluetooth-keyboard`. VictorLaunch's *PC keyboard & mouse* widget
opens this screen when the flag is present and the USB screen otherwise.

VictorLaunch can also drive a connected Bluetooth (or USB) link from its home-screen trackpad through
`com.victorious.keyboard.action.HID_INPUT`, after **Let VictorLaunch control the mouse** is turned on.
See `docs/HID_INPUT.md`.

## Code

| File | Role |
|---|---|
| `ime/usb/HidInputSink.kt` | What the shared panel can send; the USB and Bluetooth controllers both implement it |
| `ime/bthid/BluetoothHidReports.kt` | Descriptor (same bytes as `assets/usb/keyboard.sh`), payloads without the ID byte |
| `ime/bthid/BluetoothHidController.kt` | Pure-Kotlin session, ordering, motion coalescing, stale-event guard |
| `ime/bthid/AndroidBluetoothHidLink.kt` | `BluetoothHidDevice` shell: profile proxy, SDP registration, GET/SET_REPORT replies |
| `app/settings/usb/HidInputPanel.kt` | The touchpad and keys panel, shared by both screens |
| `app/settings/bluetooth/BluetoothKeyboardScreen.kt` | The screen, permissions and Android's visible/enable prompts |

## Validation

JVM tests: `BluetoothHidControllerTest` (fake link: session states, report IDs and bytes, whole-draft rejection,
bounded motion, failed sends, double taps, disconnects, reconnecting paired hosts, failures, stop and stale events) and
`BluetoothHidReportsTest` (descriptor equals the USB helper's bytes, declared report sizes, payload checks, manifest
permissions, no IME/clipboard/logging). The Android shell and the screen are compiled by CI, **never run on a phone**.

Phone tests still needed: pair and type with Windows, macOS or Linux and with another Android phone; every special key
and modifier; touchpad, clicks and scroll; reconnect from the paired list and from the PC; the visible prompt; walking
out of range mid-send; Stop, leaving, rotating and locking; Bluetooth turned off during a session; another Bluetooth
keyboard app holding the role; a phone whose maker disabled the profile.
