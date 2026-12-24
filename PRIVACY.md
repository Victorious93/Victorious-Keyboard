# Privacy

Applies to the code in this repository. Statements are checked against the source; items not yet built are labelled
**planned** and must not be read as current behaviour. Last reviewed: Phase 3.

## What the app does with your data today

* **Network:** the app declares the `INTERNET` permission for **one** purpose: the optional pack update check
  (Settings → Tools → Pack updates). It is **off until you turn it on**, and even then it runs only when you tap
  *Check now*. It makes one HTTPS request for one small file, the project's list of available packs
  (`packs/index.json` on GitHub), and nothing else. The request carries **no** identifier, no device or app version, no
  list of what you installed, and nothing you type, copy or save. GitHub sees your IP address and the time, as any web
  server does. The reply is size-limited, checked as untrusted input and kept only in memory. The check downloads no pack
  and installs nothing, never follows a redirect, and never runs in the background. Cleartext traffic is blocked for the
  whole app. Apart from that and the opt-in PC microphone stream below, nothing else in the app opens a connection (a test checks this in the source). The app can also ask Android
  to open a link in your browser (for example "Privacy policy", "Project repository", or a pack page); that is a browser
  action you trigger.
* **PC microphone (opt-in, owner request 2026-11-21):** off until you open *PC microphone* (toolbar tile or Settings → Tools),
  paste the one-time offer line your own PC printed, and grant microphone access on that screen. While sharing, the
  phone sends **live microphone audio only** to **that one PC**, over TLS that accepts only the PC's pinned certificate and
  a session secret bound to that PC, this phone and this app. An ongoing notification names the PC and has Stop and Mute;
  Android's microphone indicator and privacy switch apply, and a call or another app silencing the microphone is reported
  to the PC as "silenced" (nothing is sent). Audio is held in a 400 ms in-memory buffer only; it is never written to disk,
  logged, backed up or sent anywhere else. **Nothing you type, no surrounding text and no clipboard content is sent** by
  this feature, it does not read the keyboard's input connection, and it is separate from voice typing and USB keyboard/mouse
  mode. It does not start at boot, and sharing ends when you tap Stop, the PC revokes it, the offer expires, or the app is
  closed by Android. This feature declares `RECORD_AUDIO` and `FOREGROUND_SERVICE_MICROPHONE`. *(Implemented; compiled and
  JVM-tested against the real PC receiver; never run on a device.)*
* **Analytics / telemetry / ads:** none.
* **Typed text:** processed in memory to insert text and (once implemented) to produce suggestions. It is not
  uploaded anywhere. The keyboard does not record keystrokes to a log.
* **Personal dictionary:** words you add are stored in a local database (`floris_user_dictionary`).
* **Clipboard history:** off until you turn it on (*Settings → Clipboard*); that switch is also the pause control.
  When on, copied text is stored on the device only, **encrypted at rest** (AES-256-GCM; the key is wrapped by the
  Android Keystore and kept outside Android backup). Text that looks like a password, API key or card number is **not
  saved** unless you allow it; the keyboard's Copy/Cut keys refuse to work in password fields. Items Android marks
  sensitive are masked. History can be paused, searched, edited, deleted or cleared at any time. See `CLIPBOARD.md`
  for exactly what this does and does not protect against. *(Implemented and unit-tested; not yet verified on a
  device.)*
* **Clipboard backups:** only when you ask. You choose the destination with the system file picker; encrypted backups
  need a password you set, which is never stored. Nothing is uploaded by the app.
* **Crash reports:** if the app crashes it shows a local crash screen containing a stack trace and device info. Nothing
  is sent automatically; you choose whether to copy it into an issue. Check it for private text before sharing.
* **Android auto-backup:** the app allows Android's backup service to include only: settings (`jetpref_datastore`),
  the `files/ime` folder (keyboard/theme extensions), and the personal-dictionary database. Clipboard history and
  clipboard images (stored in `noBackupFilesDir`) are **not** included. If you do not want settings or your personal
  dictionary in a device/cloud backup, disable backup for the app in Android settings.
* **In-app backup/restore (inherited):** creates an unencrypted ZIP of settings, extensions and (optionally)
  clipboard images/videos that you save where you choose. Clipboard **text** is deliberately excluded from this
  archive because it is not encrypted.

## Planned (not implemented yet)

* Optional AI integrations: off by default, no network use until you enable a provider (that would be a separate decision and a change to this page), nothing sent without
  an explicit action each time, credentials in Android Keystore-backed storage.
* Voice typing through Android's speech recogniser only when you tap the microphone. Which service processes audio
  depends on your device's recogniser, not on this app.

## Things this app will not do

No keylogging beyond what is needed to type, no background uploads, no use of Accessibility Services or root to read
other apps, no sale or sharing of data.

## Upstream

This project is derived from FlorisBoard. Its privacy policy (<https://florisboard.org/legal/privacy/>) describes the
upstream project, not this one.

## Optional Bluetooth keyboard and mouse

When you start the Bluetooth keyboard and mouse screen, the phone registers as a Bluetooth keyboard and mouse until you stop or leave the screen. Only the draft, key buttons and touchpad input on that screen are sent, and only to the Bluetooth device that connects. No normal IME typing, password field or clipboard content is captured for it, nothing is logged or saved, and there is no internet use or background start. Paired device names are shown on the screen and not stored by the app. It uses `BLUETOOTH_CONNECT` and `BLUETOOTH_ADVERTISE` (Android 12+) or `BLUETOOTH` (Android 9–11), and never scans for devices or asks for location. See `docs/BLUETOOTH_KEYBOARD_MOUSE.md`.

## Optional USB keyboard and mouse

When you explicitly start the USB keyboard and mouse screen, its draft, key-button and touchpad input is sent to the PC attached by USB. No normal IME typing or clipboard content is captured for USB, and there is no network transmission, logging, background start or saved draft. The memory-only draft is cleared on submission and backgrounding. Stop or leave the screen to end the session and restore USB. This feature requires owner-granted root access and a compatible kernel. See `docs/USB_KEYBOARD_MOUSE.md`.
