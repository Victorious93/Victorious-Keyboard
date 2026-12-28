# HID input for VictorLaunch

VictorLaunch's home-screen trackpad can drive a PC through this keyboard's USB HID link or Bluetooth HID link. The keyboard hosts a bound Messenger service. Nothing here uses the internet. Nothing here has been run on a phone.

## Bind

| Piece | Value |
|---|---|
| Intent action | `com.victorious.keyboard.action.HID_INPUT` |
| Transport | Bound `Messenger`. Reply on `msg.replyTo` when a reply is needed. |
| Caller | `msg.sendingUid`. A missing stamp (`UID_NONE`, `-1`) is refused. Do not replace it with `Binder.getCallingUid()` after the message is posted: that would be this keyboard's own UID. |
| Packages | `com.victorious.launch` and `com.victorious.launch.debug` only |
| Certificate | SHA-256 must match the VictorLaunch pin already used for the fleet theme (`FleetThemeContract.PROVIDER_CERT_SHA256`). A matching package with any other certificate is refused. |
| Toggle | Settings → Tools → Fleet link → **Let VictorLaunch control the mouse**. Off by default. |

The existing hub bridge only checks that a certificate exists. This service compares the digest. The keyboard queries VictorLaunch's bridge action and the HOME category so it can read that certificate on Android 11 and newer. The manifest does not name the package.

## Messages

`what` codes and Bundle keys:

| what | Name | Bundle |
|---|---|---|
| 1 | MOVE | `dx` Int, `dy` Int |
| 2 | CLICK | `button` Int: 1 left, 2 right, 3 middle. Optional `down` Boolean and `up` Boolean for drag. Neither present: a full click. |
| 3 | SCROLL | `wheel` Int |
| 4 | TEXT | `text` String. US ASCII, at most 256 characters. |
| 5 | KEY | `keycode` Int Android `KeyEvent` code, `meta` Int Android meta state. Mapped to a HID key and modifiers, US layout. |
| 6 | STATUS | Reply: `transport` String `"usb"` \| `"bluetooth"` \| `"none"`, `connected` Boolean, `enabled` Boolean |

STATUS is the only message that needs a reply.

## Routing

Input goes to whichever HID link is currently connected. USB is used if both are connected. If none is connected, nothing is sent and STATUS reports `connected: false` and `transport: "none"`.

Start USB or Bluetooth keyboard and mouse first (Settings → Tools). While **Let VictorLaunch control the mouse** is on, leaving that screen does not end the session, so the home-screen trackpad can keep driving the PC. Stop on that screen still ends it. While the toggle is off, leaving the screen ends the session as before, the service sends nothing to the PC, and STATUS reports `enabled: false`.

## Limits

About 250 messages per second per caller. Extra messages are dropped. Text and keys are not logged.

`versionCode` 154.
