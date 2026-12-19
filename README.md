<p align="center">
  <img src="app/src/main/res/drawable/app_logo.png" alt="ReviveLink - Android to Android Screen Mirroring Logo" width="180"/>
</p>

<h1 align="center">ReviveLink</h1>

<p align="center">
  <b>High-Performance Android-to-Android Screen Mirroring & Remote Control Client</b><br/>
  <i>Control a broken phone, second device, or tablet directly from another Android phone over Wi-Fi or USB-C OTG cable — No PC or Root Required. Powered by Scrcpy v4.1.</i>
</p>

<p align="center">
  <a href="https://github.com/bayazidzaman/revivelink/releases/latest">
    <img src="https://img.shields.io/github/v/release/bayazidzaman/revivelink?style=for-the-badge&color=22C55E&label=Latest%20Release" alt="Latest Release"/>
  </a>
  <a href="https://github.com/bayazidzaman/revivelink/releases/download/v2.1.0/ReviveLink-v2.1.0.apk">
    <img src="https://img.shields.io/badge/Download-ReviveLink%20(v2.1.0)-FFFFFF?style=for-the-badge&logo=android&logoColor=09090B" alt="Download ReviveLink APK"/>
  </a>
  <a href="https://github.com/bayazidzaman/revivelink/releases/download/v2.1.0/ReLink-Helper-v1.1.0.apk">
    <img src="https://img.shields.io/badge/Download-ReLink%20Helper%20(v1.1.0)-22C55E?style=for-the-badge&logo=android&logoColor=white" alt="Download ReLink Helper APK"/>
  </a>
  <img src="https://img.shields.io/badge/Platform-Android%208.0+-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Platform: Android"/>
  <img src="https://img.shields.io/badge/Protocol-Scrcpy%20v4.1-FF6F00?style=for-the-badge" alt="Scrcpy v4.1 Protocol"/>
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose"/>
  <img src="https://img.shields.io/badge/License-Apache--2.0-blue?style=for-the-badge" alt="Apache 2.0 License"/>
</p>

---

<p align="center">
  <img src="public/screenshot_1.jpg" width="250" alt="ReviveLink Home Screen" />
  &nbsp;&nbsp;&nbsp;
  <img src="public/screenshot_2.jpg" width="250" alt="ReviveLink Mirror Screen & Slim HUD" />
  &nbsp;&nbsp;&nbsp;
  <img src="public/screenshot_3.jpg" width="250" alt="ReviveLink Wireless QR Pairing" />
</p>

---

## 📑 Table of Contents
- [🌟 What is ReviveLink?](#-what-is-revivelink)
- [🎯 Key Use Cases](#-key-use-cases)
- [✨ Features & Highlights](#-features--highlights)
- [📊 Comparison: ReviveLink vs Other Solutions](#-comparison-revivelink-vs-other-solutions)
- [📱 Step-by-Step Connection Guide](#-step-by-step-connection-guide)
  - [Mode 1: Wireless Wi-Fi Connection](#mode-1-wireless-wi-fi-connection)
  - [Mode 2: Direct USB-C OTG Cable Link](#mode-2-direct-usb-c-otg-cable-link)
  - [Mode 3: Android 11+ Wireless Pairing Assistant](#mode-3-android-11-wireless-pairing-assistant)
  - [Mode 4: Broken Screen Recovery via ReLink Helper](#mode-4-broken-screen-recovery-via-relink-helper)
- [⚙️ Streaming Presets & Performance](#️-streaming-presets--performance)
- [🛠️ Architecture & Technical Design](#️-architecture--technical-design)
- [❓ Frequently Asked Questions (FAQ)](#-frequently-asked-questions-faq)
- [🔧 Troubleshooting Common Issues](#-troubleshooting-common-issues)
- [📦 Building from Source](#-building-from-source)
- [🤝 Acknowledgments & Credits](#-acknowledgments--credits)
- [📄 License](#-license)

---

## 🌟 What is ReviveLink?

**ReviveLink** is an open-source, ultra-low-latency remote control client for Android devices based on the battle-tested **Scrcpy protocol (v4.1)**. 

If you are looking for **"scrcpy for mobile"** or a native **scrcpy Android client**, this is exactly what you need. While the official [scrcpy](https://github.com/Genymobile/scrcpy) project requires a desktop computer (Windows, macOS, or Linux) to act as the host client, **ReviveLink brings the entire scrcpy host pipeline directly into your Android smartphone**. 

With ReviveLink, an Android phone acts as the **master controller**, connecting to any target Android phone or tablet over local **Wi-Fi** (ADB TCP/IP) or a direct **USB-C to USB-C OTG cable**. It dynamically injects the lightweight `scrcpy-server` payload, decodes video frames locally using hardware `MediaCodec`, and renders a super-smooth 60 FPS video stream with interactive multi-touch gestures and remote hardware button controls.

**Key Highlights:**
- 🚫 **No PC Required:** True phone-to-phone screen mirroring anywhere, anytime.
- 🚫 **No Root Required:** Operates strictly within standard Android Debug Bridge (ADB) protocols.
- ⚡ **Near-Zero Latency:** Direct hardware decoding with sub-50ms wireless and sub-20ms wired latency.
- 🔒 **100% Local & Private:** No third-party cloud servers, no account registration, and no tracking.

---

## 🎯 Key Use Cases

| Use Case | Description |
| :--- | :--- |
| 🚑 **Control Broken Screen Phone** | Access files, retrieve 2FA authentication codes, copy WhatsApp messages, and backup data from an Android device with a shattered, unresponsive, or black touchscreen. |
| 🎮 **Remote Mobile Gaming** | Stream and play Android games from a secondary device onto a larger phone or tablet display at 60 FPS with full touch forwarding. |
| 🚗 **Car Dashboard & Media Rig** | Mirror a secondary phone used for GPS navigation or media streaming onto your primary phone or in-car Android tablet. |
| 🛠️ **Remote Support on the Go** | Troubleshoot an elderly relative’s or colleague's phone directly from your smartphone without carrying a laptop. |
| 🔌 **Offline Emergency OTG Link** | Plug a simple USB-C to USB-C cable between two phones in remote areas with zero Wi-Fi or cellular network required. |

---

## ✨ Features & Highlights

- 🔀 **Multi-Device Warm Switching (New in v2.1.0):**
  - Keep multiple Wi-Fi phones connected simultaneously in the background while decoding only the active screen (1 hardware decoder at a time — zero lag or overheating).
  - Switch between phones in 1 tap from the slim Top HUD (`● Device ▾`) or the Home Screen `ACTIVE` strip, and tap `+` anytime to add another phone without disconnecting.
- 🪶 **Headless Companion App — ReLink Helper (Updated in v1.1.0):**
  - Renamed from *ReviveLink Host* to **`ReLink Helper`** (clean short launcher label; same `com.revivelink.host` package for seamless updates).
  - Ultra-lightweight (~849 KB), 0-UI background discovery listener with optional **`WRITE_SECURE_SETTINGS` Auto-Guard** that prevents 7-day ADB key expiry (`adb_allowed_connection_time = 0`) and keeps Wireless Debugging enabled when granted once via ADB.
- ⚡ **Optimized Low-Latency USB Bridge (Updated in v2.1.0):**
  - `TCP_NODELAY`, `256 KB` loopback socket buffers, reusable packet buffers (zero per-packet heap allocations), `64 KB` USB IN reads, `1s` idle timeout, and faster socket tunnel polling.
- 🎯 **Refined Mirror HUD & Controls (Updated in v2.1.0):**
  - Razor-slim single-line Top HUD with standalone `×` disconnect circle, fixed-width tabular FPS readout (zero jitter), rounded switcher card, and direct `+` add-device button.
  - Separated bottom dock: `[ ⏻  ☾ ]` anchored far left, `[ ←  ●  □ ]` mathematically centered, plus draggable Hide/Show eye button.
- 📖 **Minimal Quick Guide & Resilient Update Checker (Updated in v2.1.0):**
  - Concise 4-card Quick Guide inside the `(i)` Info dialog.
  - Automatic fallback to GitHub web redirects when `api.github.com` hits unauthenticated `HTTP 403/429` rate limits on shared networks.
- 📷 **QR Code Wireless Pairing (v2.0.0):**
  - Pair healthy Android 11+ phones in seconds using the built-in QR code (zero IP, port, or PIN typing).
  - Automatic mDNS discovery (`_adb-tls-pairing._tcp` & `_adb-tls-connect._tcp`) activates port `5555` automatically — with zero camera permission required on ReviveLink.
- 📡 **On-Demand Host Auto-Discovery (v1.3.0):**
  - Instant 1-tap radar discovery for remote devices over local Wi-Fi or Mobile Hotspots without manually looking up or typing changing dynamic DHCP IP addresses.
- ⚡ **Zero-Lag Hardware Video Pipeline:** Direct H.264 (AVC) and H.265 (HEVC) hardware decoding via Android's native `MediaCodec` and low-latency `SurfaceView`.
- 🎮 **Full Multi-Touch & Natural Touch Scrolling:**
  - Forward single and multi-touch gestures (tap, swipe, pinch-to-zoom, inertial glide scroll) with 100% full-canvas coverage and zero edge deadzones.
  - Dedicated virtual navigation dock: **Back**, **Home (Minimize)**, **App Switcher (Recents)**, **Power / Screen Wake**, and **Display Off / On**.
  - Seamless native Android back gesture integration (`BackHandler`).
- 📋 **Seamless Clipboard Sync (New in v1.2.0):**
  - Bi-directional clipboard sharing. Text copied on the remote device is automatically synced to the local device, and vice versa.
- 🔄 **Rock-Solid Background Auto-Recovery (New in v1.1.0):**
  - Seamlessly handles app minimizing, multitasking, and screen lock events.
  - Automatically reconstructs the hardware decoder surface and requests a new keyframe instantly.
- 📐 **True Aspect Ratio & Orientation Lock:**
  - Accurately renders remote displays without stretching, squashing, or letterboxing distortion.
  - Locked to portrait orientation by default to eliminate disorienting camera app rotations.
- 🧠 **Smart Device Memory & Saved Chips (Updated in v2.0.0):**
  - Automatically remembers device model names, IP addresses, custom ports, quality presets, and screen-off preferences — switch saved devices with a single tap.
- 🔋 **Physical Display Off (Power Saver):**
  - Mirror and control the target phone while keeping its physical screen completely turned off, dramatically reducing battery drain and device heat.
- 🔌 **Dual Connection Architecture:**
  - **Wi-Fi Mode:** Connect to any phone over your local Wi-Fi network (Port 5555).
  - **USB OTG Mode:** Connect via direct USB-C to USB-C cable with automatic USB host detection and in-memory ADB bridging.
- 🤝 **Integrated Android 11+ Wireless Pairing Assistant:**
  - Enter the target device's 6-digit Wi-Fi pairing code and pairing port directly inside the app to authenticate without needing a computer.
- 🎨 **Stark Monochrome UI (New in v2.0.0):**
  - Built with Jetpack Compose & Material 3 featuring a crisp true-black (`#09090B`) aesthetic, pure white primary CTAs, frosted floating HUD & dock, and live FPS counters.

---

## 📊 Comparison: ReviveLink vs Other Solutions

| Feature | ReviveLink (This App) | Official Scrcpy | TeamViewer / AnyDesk | RustDesk (Android) | ApowerMirror |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Android-to-Android Control** | ✅ **Yes (Native)** | ❌ No (PC Host only) | ⚠️ Cloud Relay Only | ⚠️ Limited Android Host | ⚠️ Paid / Cloud |
| **No PC Required** | ✅ **Yes** | ❌ Requires PC | ✅ Yes | ✅ Yes | ❌ Requires PC/Account |
| **No Root Required** | ✅ **Yes** | ✅ Yes | ⚠️ Requires Add-on | ⚠️ Accessibility hack | ⚠️ Requires Add-on |
| **Sub-50ms Latency** | ✅ **Yes (Direct)** | ✅ Yes (Direct) | ❌ High (150-300ms) | ❌ Variable | ❌ High |
| **USB-C OTG Cable Mode** | ✅ **Yes** | ❌ PC only | ❌ No | ❌ No | ❌ No |
| **100% Private (No Cloud)** | ✅ **Yes** | ✅ Yes | ❌ Cloud routed | ⚠️ Relay server | ❌ Cloud routed |
| **Completely Free & Open Source**| ✅ **Apache-2.0** | ✅ Apache-2.0 | ❌ Commercial / Limited | ✅ AGPL-3.0 | ❌ Subscription |

---

## 📱 Step-by-Step Connection Guide

### Mode 1: Wireless Wi-Fi Connection

1. **Prepare the Target Phone (the phone to control):**
   - Open **Settings** > **About Phone** and tap **Build Number** 7 times to enable Developer Options.
   - Go to **Settings** > **Developer Options** and enable **USB Debugging**.
   - If your device supports it, enable **Wireless Debugging** and note the IP address and port (e.g., `192.168.0.145:5555`).
   - *(Note: If Wireless Debugging isn't available, connect once via USB OTG or PC to execute `adb tcpip 5555`).*
2. **On the Controller Phone (running ReviveLink):**
   - Launch **ReviveLink** and select the **Wi-Fi** tab.
   - Choose your preferred streaming preset (e.g., *Ultra Low-Lag 720p @ 60fps*).
   - Select your target IP from the history dropdown or type it in.
   - Tap **Connect via Wi-Fi**.
   - When the authorization pop-up appears on the target phone, check **Always allow from this computer** and tap **Allow**.

### Mode 2: Direct USB-C OTG Cable Link

1. Connect both phones using a standard **USB-C to USB-C cable** (or USB OTG adapter).
2. Ensure **USB Debugging** is toggled ON in Developer Options on the target phone.
3. Open **ReviveLink** on the controller phone and select the **USB Cable** tab.
4. Tap **Connect via USB**. Grant the Android USB Host permission prompt when asked.
5. ReviveLink will establish a local high-speed ADB bridge and initiate the stream instantly with zero wireless packet loss!

### Mode 3: Android 11+ Wireless Pairing Assistant

1. On the target phone, navigate to **Settings** > **Developer Options** > **Wireless Debugging** > **Pair device with pairing code**.
2. Note the **6-digit pairing code**, **IP address**, and the dynamic **pairing port**.
3. In ReviveLink, tap the **Pair Device** button.
4. Input the IP, pairing port, and 6-digit code, then tap **Pair Device**.
5. Once pairing succeeds, tap **Connect Now** to begin mirroring immediately.

### Mode 4: Broken Screen Recovery via ReLink Helper

For devices with completely broken or unresponsive screens where you cannot check changing DHCP IP addresses:

1. **One-Time Setup (while you have temporary PC/ADB access):**
   - Install **ReLink Helper** onto the broken phone:
     ```bash
     adb install ReLink-Helper-v1.1.0.apk
     adb shell settings put global adb_allowed_connection_time 0
     adb shell pm grant com.revivelink.host android.permission.WRITE_SECURE_SETTINGS
     adb shell dumpsys deviceidle whitelist +com.revivelink.host
     adb shell am start -n com.revivelink.host/.HeadlessTriggerActivity
     ```
     - `adb_allowed_connection_time 0` permanently disables Android's 7-day ADB key revocation (`unauthorized`).
     - `WRITE_SECURE_SETTINGS` lets ReLink Helper maintain that setting and re-enable Wireless Debugging automatically.
     - `deviceidle whitelist` keeps ReLink Helper alive against OEM battery killers.
   - Ensure your controller phone's Wi-Fi hotspot SSID and password are saved on the broken phone.
2. **On the Go (Zero PC Required):**
   - Turn on Mobile Hotspot (or connect to the same Wi-Fi) on your primary phone.
   - Open **ReviveLink** → tap **Find Device** → **FIND PHONE**.
   - Within 1 second, your broken phone's live IP and model appear — tap **Connect**.

---

## ⚙️ Streaming Presets & Performance

ReviveLink offers three fine-tuned streaming presets designed for different hardware and network conditions:

| Preset | Resolution | Video Bitrate | Framerate | Average Latency | Recommended Scenario |
| :--- | :---: | :---: | :---: | :---: | :--- |
| ⚡ **Ultra Low-Lag** | 720p (1280px) | 8 Mbps | 60 FPS | **~15 - 35 ms** | Broken screen recovery, gaming, high-speed UI navigation |
| ⚖️ **Balanced** | 900p (1600px) | 12 Mbps | 60 FPS | **~35 - 50 ms** | General daily tasks, typing, social media, productivity |
| 💎 **High Fidelity**| 1080p (1920px) | 16 Mbps | 60 FPS | **~45 - 65 ms** | Reading fine text, code inspection, photo/video review |

---

## 🛠️ Architecture & Technical Design

```
┌──────────────────────────────────────┐                     ┌──────────────────────────────────────┐
│      Controller Phone (ReviveLink)      │                     │     Target Phone (Remote Device)     │
│                                      │                     │                                      │
│  ┌────────────────────────────────┐  │                     │  ┌────────────────────────────────┐  │
│  │   Jetpack Compose UI           │  │                     │  │        Android OS System       │  │
│  │   (MirrorScreen / Controls)    │  │                     │  │   (SurfaceFlinger / Display)   │  │
│  └───────────────┬────────────────┘  │                     │  └────────────────┬───────────────┘  │
│                  │ Touch / Keys      │                     │                   │ Screen Frame     │
│  ┌───────────────▼────────────────┐  │  ADB Control Socket │  ┌────────────────▼───────────────┐  │
│  │   ScrcpyController             ├──┼─────────────────────┼─►│   scrcpy-server.jar           │  │
│  │   (Binary Protocol Serializer) │  │   (Port 5555 / USB) │  │   (InputManager Injection)    │  │
│  └────────────────────────────────┘  │                     │  └────────────────┬───────────────┘  │
│                                      │                     │                   │ Raw Video Stream │
│  ┌────────────────────────────────┐  │  H.264 / H.265 NAL  │  ┌────────────────▼───────────────┐  │
│  │   VideoDecoder                 │◄─┼─────────────────────┼──┤   MediaCodec Hardware Encoder │  │
│  │   (Hardware MediaCodec Pipe)   │  │  Low-Latency Socket │  │   (Screen Capture Pipeline)   │  │
│  └───────────────┬────────────────┘  │                     │  └────────────────────────────────┘  │
│                  │ Direct Render     │                     │                                      │
│  ┌───────────────▼────────────────┐  │                     │                                      │
│  │   Hardware SurfaceView         │  │                     │                                      │
│  └────────────────────────────────┘  │                     │                                      │
└──────────────────────────────────────┘                     └──────────────────────────────────────┘
```

---

## ❓ Frequently Asked Questions (FAQ)

### Q1: Can I control an Android phone from another Android phone without a computer?
> **Yes!** That is the primary purpose of ReviveLink. ReviveLink executes the client role directly on Android, eliminating the requirement for a PC or external host.

### Q2: Can I use ReviveLink to recover data from a phone with a broken or shattered screen?
> **Yes.** As long as USB debugging is active, you can plug in via USB-C OTG cable or Wi-Fi, view the display in real-time, tap to unlock the phone, and transfer photos, contacts, 2FA credentials, or chat backups.

### Q3: Does ReviveLink require root access?
> **No.** Neither the controlling phone nor the target phone needs root. ReviveLink runs entirely using Android's built-in developer ADB protocol.

### Q4: Does ReviveLink work without an internet connection?
> **Yes.** ReviveLink operates 100% locally. In Wi-Fi mode, it connects over your local LAN router without touching the internet. In USB OTG cable mode, it requires neither Wi-Fi nor internet.

### Q5: How does ReviveLink prevent black screens when multitasking or locking the screen?
> Starting in **v1.1.0**, ReviveLink features a specialized lifecycle manager that safely recycles the hardware `MediaCodec` instance and transmits a `ControlMessage.TYPE_RESET_VIDEO` packet upon resume, compelling the server to produce an instantaneous IDR keyframe.

---

## 🔧 Troubleshooting Common Issues

- **"Device unauthorized" error:**
  - Unlock the target phone and look for the dialog asking: *"Allow USB debugging?"*. Check *"Always allow"* and tap **OK**.
- **Wi-Fi connection fails with "Connection refused":**
  - Verify that both devices are on the exact same Wi-Fi subnet.
  - Ensure ADB over TCP/IP is activated on port 5555 on the target device.
- **USB OTG device not recognized:**
  - Verify your cable supports data transfer (some budget cables are charge-only).
  - Make sure OTG is enabled in your phone's system settings (some brands like OnePlus, Oppo, Vivo have a manual "OTG Connection" toggle in Settings).

---

## 📦 Building from Source

### Prerequisites
- **Android Studio Ladybug (2024.2+)** or newer
- **JDK 17** or JDK 21
- **Android SDK Platform 35** / Build Tools 35.0.0

### Build Instructions
```bash
# Clone the repository
git clone https://github.com/bayazidzaman/revivelink.git
cd revivelink

# Compile and build the release APK
./gradlew assembleRelease

# The generated signed APK will be located at:
# app/build/outputs/apk/release/ReviveLink-v1.1.0-release.apk
```

---

## 🤝 Acknowledgments & Credits

- **[Genymobile / scrcpy](https://github.com/Genymobile/scrcpy)** by Romain Vimont — The gold standard for open-source Android screen mirroring.
- **[mobile-dev-inc / dadb](https://github.com/mobile-dev-inc/dadb)** — High-performance pure Kotlin ADB client.
- **[Jetpack Compose](https://developer.android.com/jetpack/compose)** — Android's modern declarative UI toolkit.

---

## 📄 License

This project is licensed under the **Apache License 2.0**. See the [LICENSE](LICENSE) file for terms and conditions.

<p align="center">
  <b>Made with ❤️ for the open-source Android community.</b>
</p>
