<p align="center">
  <img src="app/src/main/res/drawable/app_logo.png" alt="ReviveLink Logo" width="128"/>
</p>

<h1 align="center">ReviveLink</h1>

<p align="center">
  Android-to-Android screen mirroring and remote control over Wi-Fi or USB-C OTG.<br/>
  A native Scrcpy v4.1 client for Android — no PC or root required.
</p>

<p align="center">
  <a href="https://github.com/bayazidzaman/ReviveLink/releases/latest">
    <img src="https://img.shields.io/github/v/release/bayazidzaman/ReviveLink?style=flat-square&color=18181B&label=release" alt="Latest Release"/>
  </a>
  <a href="https://github.com/bayazidzaman/ReviveLink/releases">
    <img src="https://img.shields.io/github/downloads/bayazidzaman/ReviveLink/total?style=flat-square&color=27272A&label=downloads" alt="Total Downloads"/>
  </a>
  <a href="https://github.com/bayazidzaman/ReviveLink/releases/download/v2.3.1/ReviveLink-v2.3.1.apk">
    <img src="https://img.shields.io/badge/ReviveLink-v2.3.1-FFFFFF?style=flat-square&logo=android&logoColor=09090B" alt="Download ReviveLink v2.3.1"/>
  </a>
  <a href="https://github.com/bayazidzaman/ReviveLink/releases/download/v2.3.1/ReLink-Helper-v1.1.0.apk">
    <img src="https://img.shields.io/badge/ReLink%20Helper-v1.1.0-22C55E?style=flat-square&logo=android&logoColor=white" alt="Download ReLink Helper v1.1.0"/>
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/license-Apache--2.0-3B82F6?style=flat-square" alt="License: Apache-2.0"/>
  </a>
</p>

<p align="center">
  <img src="public/screenshot_1.jpg" width="240" alt="Home screen"/>
  &nbsp;&nbsp;
  <img src="public/screenshot_2.jpg" width="240" alt="Mirror screen"/>
  &nbsp;&nbsp;
  <img src="public/screenshot_3.jpg" width="240" alt="Wireless QR pairing"/>
</p>

---

## Overview

**ReviveLink** is an open-source **scrcpy client for Android** that lets you view and control another Android phone (such as a device with a broken or unresponsive screen) directly from your smartphone over local Wi-Fi or a USB-C OTG cable. All traffic stays on your local network or cable — there is no cloud relay, account, or telemetry.

## Features

- **Wi-Fi and USB-C OTG modes** — Connect over local Wi-Fi/Hotspot (ADB TCP/IP) or a direct data cable using an in-memory loopback ADB bridge (`TCP_NODELAY`, `256 KB` socket buffers, reusable packet buffers).
- **Android 11+ Wireless Pairing** — Pair via QR code or 6-digit pairing code using mDNS (`_adb-tls-pairing._tcp` / `_adb-tls-connect._tcp`). No camera permission is required on ReviveLink.
- **Multi-device warm switching** — Keep multiple Wi-Fi devices connected in the background and switch full-screen in one tap from the top HUD (`● Device ▾`) or the Home screen `ACTIVE` strip. Only the visible device runs a `MediaCodec` decoder.
- **ReLink Helper companion app** — Lightweight (~849 KB) headless APK (`com.revivelink.host`) for broken-screen devices. Responds to on-demand UDP discovery queries and includes an optional `WRITE_SECURE_SETTINGS` auto-guard to disable the 7-day ADB key timeout and keep Wireless Debugging enabled.
- **Hardware video pipeline** — H.264/H.265 decoding with `MediaCodec` (`KEY_LOW_LATENCY`) rendering directly to a `SurfaceView`.
- **Full touch, volume, and rotation controls** — Multi-touch forwarding, optional Auto-rotate (Landscape) mode for TV boxes/tablets/gaming, physical Volume Up/Down forwarding + on-screen Volume slider button, physical display off/on toggle, bidirectional clipboard sync, slim top HUD with fixed-width tabular FPS readout, separated bottom dock (`Power`, `Display Off/On`, `Back`, `Home`, `Recents`, `Volume`), and draggable hide/show toggle.
- **In-app update checker and quick guide** — Checks GitHub Releases (with automatic fallback to public web redirects on `HTTP 403/429` API rate limits) and includes a short 4-card Quick Guide inside the Info dialog.

## Quality and FPS Options

Resolution and FPS are configured independently in [ConnectionModels.kt](app/src/main/java/com/revivelink/ui/ConnectionModels.kt), with automatic bitrate and keyframe interval tuning:

| Quality | `30 FPS` | `60 FPS` | `90 FPS` | `i-frame-interval` |
| :--- | :---: | :---: | :---: | :---: |
| `360p` | `0.8 Mbps` | `1.2 Mbps` | `1.6 Mbps` | `4` |
| `480p` | `1.2 Mbps` | `1.8 Mbps` | `2.4 Mbps` | `4` |
| `720p` | `2.5 Mbps` | `4 Mbps` | `5.5 Mbps` | `2` |
| `1080p` | `6 Mbps` | `8 Mbps` | `10 Mbps` | `2` |
| `Max` (native) | `8 Mbps` | `12 Mbps` | `16 Mbps` | `2` |

## Setup

### 1. Wi-Fi (Android 11+ Pairing)

1. On the target phone, enable **Developer Options** and turn on **Wireless debugging**.
2. Open **ReviveLink** on the controller phone and tap **Pair Device**.
3. On the target phone, choose **Pair device with QR code** and scan the QR code shown in ReviveLink (or switch to **Pairing Code** and enter the IP, pairing port, and 6-digit code).
4. Once paired, select a quality preset and tap **Connect**.

*For Android 8.0–10 or devices without Wireless Debugging, run `adb tcpip 5555` once from a PC or via USB OTG, then connect to `<target-ip>:5555`.*

### 2. USB-C OTG

1. Enable **USB debugging** on the target phone.
2. Connect both phones with a data-capable USB-C cable (or OTG adapter).
3. Switch ReviveLink to the **USB** tab, grant the Android USB permission prompt, and tap **Connect**.

### 3. Broken-Screen Phone (ReLink Helper)

Install **ReLink Helper** once while you have temporary PC/ADB access:

```bash
adb install ReLink-Helper-v1.1.0.apk
adb shell settings put global adb_allowed_connection_time 0
adb shell pm grant com.revivelink.host android.permission.WRITE_SECURE_SETTINGS
adb shell dumpsys deviceidle whitelist +com.revivelink.host
adb shell am start -n com.revivelink.host/.HeadlessTriggerActivity
```

- `adb_allowed_connection_time 0` disables Android's default 7-day ADB key revocation (`unauthorized`).
- `WRITE_SECURE_SETTINGS` allows ReLink Helper to maintain that setting and re-enable Wireless Debugging (`adb_wifi_enabled = 1`).
- `deviceidle whitelist` exempts the service from Doze background restrictions.

After setup, turn on your controller phone's Wi-Fi hotspot (or join the same Wi-Fi), open **ReviveLink**, tap **Find Device** → **FIND PHONE**, and tap **Connect**.

## Known Limitations

- **OEM USB role restrictions:** Some phone combinations (for example, certain HyperOS and One UI builds) block USB-C OTG data-role negotiation between two phones even with data cables. In those cases, use Wi-Fi mode instead.
- **Reboot behavior:** `adb tcpip 5555` is stored in RAM and clears on reboot. On Android 11+, Wireless Debugging uses a dynamic TLS port after reboot.
- **File-Based Encryption (FBE):** After a full reboot, Android requires unlocking the lock screen once before most background services start.
- **First-time authorization:** Connecting a brand-new controller key always requires one-time approval on the target phone.

## Architecture

```
Controller Phone (ReviveLink)              Target Phone
-----------------------------              ------------
Jetpack Compose UI (MirrorScreen)          Android OS / SurfaceFlinger
        |                                         |
        v                                         v
ScrcpyController  --- ADB control --->  scrcpy-server.jar (v4.1)
VideoDecoder      <-- H.264/H.265 ----  MediaCodec hardware encoder
        |
        v
   SurfaceView
```

## Building from Source

- **Requirements:** JDK 17+, Android SDK (`compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`).
- **Gradle:** Uses the included wrapper (`gradle-9.4.1`).

```bash
git clone https://github.com/bayazidzaman/ReviveLink.git
cd ReviveLink

# Build both release APKs
./gradlew :app:assembleRelease :host:assembleRelease
```

Outputs:
- `app/build/outputs/apk/release/app-release.apk` (ReviveLink)
- `host/build/outputs/apk/release/host-release.apk` (ReLink Helper)

*(To sign release builds with your own key, provide a `keystore.properties` file at the repository root. Without it, Gradle falls back to unsigned/debug signing.)*

## Support

ReviveLink is free and open source with no ads or locked features.

- **International:** [Patreon](https://www.patreon.com/bayazidzaman)
- **Bangladesh (Bangla QR):**

<p>
  <img src="app/src/main/res/drawable/bangla_donate_qr.png" alt="Bangla QR — Bayazid Zaman (kothbel)" width="160"/>
</p>

Bayazid Zaman · Merchant: `kothbel` (optional)

## Credits

- [Genymobile/scrcpy](https://github.com/Genymobile/scrcpy)
- [mobile-dev-inc/dadb](https://github.com/mobile-dev-inc/dadb)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)

## License

Licensed under the [Apache License 2.0](LICENSE).
