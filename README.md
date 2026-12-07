# DeviceInfo

**DeviceInfo** is a native, privacy-focused Android hardware, system, access, integrity, power, storage, and connectivity diagnostics application developed by **neverleftdevs**.

Built exclusively with **Kotlin**, **Jetpack Compose**, and **Material 3 Expressive + Material You**, DeviceInfo provides accurate, transparent diagnostics for both everyday Android users and Android enthusiasts.

- **Package Name (`applicationId`)**: `dev.neverleft.deviceinfo`
- **Minimum SDK**: Android 8.0 (API 26)
- **Target SDK**: Android 16 (API 36)
- **License**: Apache License 2.0
- **Organization**: [https://github.com/neverleftdevs](https://github.com/neverleftdevs)
- **Repository**: [https://github.com/neverleftdevs/DeviceInfo](https://github.com/neverleftdevs/DeviceInfo)

---

## Features

### 1. Overview Dashboard
- Device identity hero card (manufacturer, model, device name, codename, Android version, API level, security patch level).
- Live resource gauges for **RAM**, **Internal Storage**, and **Battery**.
- Passive quick-status cards for **Root**, **Shizuku**, and **Android Integrity Check**.
- Complete tap-to-copy device summary table.

### 2. Hardware Diagnostics
- **CPU**: Architecture, supported ABIs, core count, processor/SoC model, hardware platform, governor, and per-core frequencies where readable (with explicit SELinux restriction notes where blocked).
- **GPU**: Offscreen EGL14/GLES20 renderer & vendor probe, OpenGL ES version, GLSL version, max texture size, Vulkan hardware support level, and graphics capabilities.
- **RAM**: Total, used, available memory, usage percentage, and low-memory threshold via `ActivityManager.MemoryInfo`.
- **Display**: Resolution, active & supported refresh rates, pixel density & bucket, physical DPI (`xdpi × ydpi`), estimated diagonal size, HDR capabilities, and Wide Color Gamut support.
- **Sensors**: Searchable catalog of all available sensors with type, vendor, version, power draw (mA), and wake-up indicator.

### 3. System Information & Android Integrity Check
- Expandable categories for **OS & Build**, **Device Identity & Architecture**, **Kernel, Bootloader & Platform**, and **Google Services & Environment** with tap-to-copy values.
- Dedicated **Android Integrity Check** screen covering:
  - Google Play Protect certification indicator & platform limitation notice.
  - Google Play System Update (Project Mainline) module metadata.
  - Android Security Patch level & recency check.
  - Verified Boot (`ro.boot.verifiedbootstate`) & Bootloader lock status where accessible.
  - Official **Google Play Integrity API** integration displaying `MEETS_BASIC_INTEGRITY`, `MEETS_DEVICE_INTEGRITY`, and `MEETS_STRONG_INTEGRITY` states (`Not Configured`, `Unavailable`, `Failed`, `Passed`) without fabricating or locally trusting unverified tokens.

### 4. Access Diagnostics (Root, Shizuku & ADB)
- **Root Status**: Distinguishes between *Root Access Available*, *Root Binary Detected*, *Root Manager Installed*, *Root Not Detected*, and *Unknown*. Detects `su` binary paths, Magisk, KernelSU, APatch, and legacy managers without falsely claiming root from manager packages alone. Never executes `su` automatically—explicit user confirmation is required to verify `uid=0` access.
- **Shizuku Integration**: Uses the official `dev.rikka.shizuku:api` & `provider` libraries to distinguish *Installed*, *Running*, *Authorized*, and *Binder Accessible* states, with user-initiated permission requests when running.
- **ADB & Debugging**: Reports USB Debugging, Wireless Debugging (Android 11+), Developer Options, and accessible ADB system properties while clearly noting Android SELinux restrictions.

### 5. Battery, Storage & Connectivity
- **Battery**: Live percentage, charging status & source, temperature (°C/°F), voltage (V/mV), technology, health, design capacity (explicitly marked estimated or unavailable), instantaneous current, charge counter, and cycle count (API 34+).
- **Storage**: Internal storage totals, used/available space, usage percentage, and external/removable volume details without requesting broad storage permissions.
- **Connectivity**: Active transport, validated connection state, Wi-Fi radio/standard/speed/frequency/RSSI, local IPv4 & IPv6 addresses, metered & VPN flags, and cellular operator/SIM state.

### 6. Material 3 Expressive Settings, About & In-App Updates
- **Theme**: Follow System / Light / Dark + **Material You Dynamic Colour** toggle (Android 12+).
- **In-App Updates**: Queries official stable releases from `https://api.github.com/repos/neverleftdevs/DeviceInfo/releases`, displays release notes, downloads APKs with live progress, verifies published **SHA-256 checksums** and matching **APK signing certificates**, and hands off to Android's standard user-approved APK installer via `FileProvider`.
- **About DeviceInfo**: Developer identity (`neverleftdevs`), build metadata, privacy statement, Apache 2.0 license, third-party acknowledgements, and GitHub links.

---

## Privacy & Permissions

DeviceInfo is designed to work **offline** with zero tracking:
- **Zero telemetry**: No personal data or device diagnostics are ever transmitted to external servers.
- **No analytics or ads**: Zero analytics, tracking, or advertising SDKs.
- **Least-privilege permissions**:
  - `ACCESS_NETWORK_STATE` / `ACCESS_WIFI_STATE`: Local connectivity diagnostics only. Wi-Fi SSID/BSSID are intentionally omitted so Location permission is never required.
  - `INTERNET`: Used solely when the user checks GitHub Releases for app updates or invokes Play Integrity.
  - `REQUEST_INSTALL_PACKAGES`: Checked only when the user explicitly chooses to install a verified DeviceInfo release APK.
  - Scoped `<queries>` entries are used instead of `QUERY_ALL_PACKAGES`.

---

## Android Platform Limitations

Modern Android enforces SELinux and privacy restrictions on untrusted apps. DeviceInfo handles these transparently rather than displaying fake values:
- `/sys/devices/system/cpu/cpu*/cpufreq/*` and certain `ro.boot.*` / ADB system properties may be restricted depending on OEM and Android version.
- Play Protect certification status is not exposed through a public local Android API.
- Google Play Integrity verdicts require a Play Console Cloud Project Number and a backend token-decryption server; open-source builds never locally decode or fabricate verdicts.

---

## Build Instructions

### Prerequisites
- Android Studio Ladybug (or newer) with JDK 17+ / Android SDK 36
- Gradle (Kotlin DSL)

### Build from Source
```bash
git clone https://github.com/neverleftdevs/DeviceInfo.git
cd DeviceInfo
./gradlew :app:assembleDebug
```

### Run Unit Tests
```bash
./gradlew :app:testDebugUnitTest
```

### Installing Updates
Download official signed release APKs and their matching `.sha256` checksum files from:
[https://github.com/neverleftdevs/DeviceInfo/releases](https://github.com/neverleftdevs/DeviceInfo/releases)

---

## Screenshots

See the [`screenshots/`](screenshots/) directory for adding verified device captures before release tagging.

---

## License

```
Copyright 2026 neverleftdevs

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
