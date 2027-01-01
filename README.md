<div align="center">

<img src="https://raw.githubusercontent.com/neverleftdevs/DeviceInfo/main/screenshots/file_00000000b6788208b85deb1c0e8975f4.png" width="110" alt="Bonnet App Icon" />

<h1>BONNET</h1>

<p>
  <strong>Precision Android hardware, system &amp; APK diagnostics — fast, local, and bloat-free.</strong><br />
  <sub>Formerly <b>DeviceInfo</b> · <code>dev.neverleft.deviceinfo</code> · Supports Android 7 – 17</sub>
</p>

<p>
  <a href="https://github.com/neverleftdevs/DeviceInfo/releases/latest">
    <img src="https://img.shields.io/github/v/release/neverleftdevs/DeviceInfo?style=for-the-badge&label=Release&labelColor=0d1117&color=238636" alt="Latest Release" />
  </a>
  <a href="https://github.com/neverleftdevs/DeviceInfo/releases">
    <img src="https://img.shields.io/github/downloads/neverleftdevs/DeviceInfo/total?style=for-the-badge&label=Downloads&labelColor=0d1117&color=1f6feb" alt="Total Downloads" />
  </a>
  <a href="https://github.com/neverleftdevs/DeviceInfo/stargazers">
    <img src="https://img.shields.io/github/stars/neverleftdevs/DeviceInfo?style=for-the-badge&label=Stars&labelColor=0d1117&color=d29922" alt="GitHub Stars" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/github/license/neverleftdevs/DeviceInfo?style=for-the-badge&label=License&labelColor=0d1117&color=8957e5" alt="Apache-2.0 License" />
  </a>
</p>

<p>
  <a href="#screenshots">Screenshots</a> &nbsp;·&nbsp;
  <a href="#features">Features</a> &nbsp;·&nbsp;
  <a href="#download">Download</a> &nbsp;·&nbsp;
  <a href="#privacy--security">Privacy</a> &nbsp;·&nbsp;
  <a href="#build-from-source">Build</a> &nbsp;·&nbsp;
  <a href="#support">Support</a>
</p>

<p>
  <a href="https://rookieenough.github.io/Orion-Data/app/?id=deviceinfo">
    <img src="https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png" alt="Get it on Orion Store" height="52" />
  </a>
  &nbsp;
  <a href="https://github.com/neverleftdevs/DeviceInfo/releases/latest">
    <img src="https://img.shields.io/badge/Download_APK-GitHub_Releases-0d1117?style=for-the-badge&logo=github&logoColor=white" height="52" alt="Download from GitHub Releases" />
  </a>
</p>

</div>

> [!TIP]
> **Upgrading from DeviceInfo?** Bonnet keeps the exact same package ID (`dev.neverleft.deviceinfo`), so updates install cleanly right over your existing app without losing settings.

---

## Screenshots

<div align="center">
  <img src="https://github.com/user-attachments/assets/cd90f053-878d-4e6e-b978-ad78d2ce8834" width="30%" alt="Bonnet Overview Dashboard" />&nbsp;&nbsp;
  <img src="https://github.com/user-attachments/assets/39773ada-703b-4e55-8a63-a41386a52c13" width="30%" alt="Bonnet Hardware & SoC" />&nbsp;&nbsp;
  <img src="https://github.com/user-attachments/assets/fd05d12b-466d-4949-9d28-5f29a58ca5c7" width="30%" alt="Bonnet Battery & Thermals" />
  <br /><br />
  <img src="https://github.com/user-attachments/assets/af2eb789-303e-4e36-b373-11be40a923b1" width="30%" alt="Bonnet Sensors & Display" />&nbsp;&nbsp;
  <img src="https://github.com/user-attachments/assets/e2e88112-b396-47f9-b636-00a5d2d0ae00" width="30%" alt="Bonnet Tools & Apps" />&nbsp;&nbsp;
  <img src="https://github.com/user-attachments/assets/3a75c56f-f88c-48c4-9ab5-83efe4a5f8c0" width="30%" alt="Bonnet Settings & Themes" />
</div>

---

## Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>📊 Live Hardware &amp; Sensor Engine</h3>
      Inspect <b>CPU</b> (per-core clocks, governors, ABIs), <b>GPU</b> (OpenGL ES / Vulkan), <b>RAM &amp; ZRAM</b>, and <b>Display</b> (resolution, DPI, refresh rate, HDR) alongside a reworked <b>Sensor Engine</b> that streams real-time readings grouped cleanly with duplicates removed.
    </td>
    <td width="50%" valign="top">
      <h3>🛠️ System, Kernel &amp; Connectivity</h3>
      Deep readouts for Android version, API level, security patch, bootloader, SELinux, Treble/VNDK, kernel &amp; ART/VM details—plus live <b>Wi-Fi</b>, <b>Cellular/SIM</b>, <b>Bluetooth</b>, and network interface inspection.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🔋 Battery, Thermals &amp; Storage</h3>
      Track live charge wattage, voltage, temperature, battery health, capacity/cycle metrics, thermal zones, and internal/external storage partition &amp; filesystem breakdowns.
    </td>
    <td width="50%" valign="top">
      <h3>📦 Apps Analyzer &amp; APK Decompiler</h3>
      Audit installed user &amp; system apps, granted permissions, SDK targets, and signing certificates—or unpack any <code>.apk</code> locally to inspect decoded <code>AndroidManifest.xml</code>, <code>classes.dex</code> (Java pseudocode &amp; Smali), strings, and resources.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>✨ ATLAS AI (Optional BYOK)</h3>
      Built-in Gemini specialist powered by your own API key (encrypted via <b>Android Keystore</b>). Toggle live hardware context &amp; passive Root/Shizuku status to troubleshoot specs and thermal behavior on demand.
    </td>
    <td width="50%" valign="top">
      <h3>🛡️ Root, Shizuku &amp; ADB Bridge</h3>
      Passive root detection (Magisk, KernelSU, APatch, <code>su</code>), ADB debugging status, and optional <b>Shizuku / Sui</b> integration for deeper telemetry, per-app storage metrics, and silent APK updates.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🌐 Speed Test &amp; PDF Reports</h3>
      Run quick HTTPS download, upload, and latency tests with IP masking built in. Export full on-device <b>PDF diagnostic reports</b> (IP-masked by default) and configure <b>Tap-to-Copy</b> (Everything / Important / None).
    </td>
    <td width="50%" valign="top">
      <h3>🎨 Material 3 &amp; Workspace Control</h3>
      Pure Kotlin &amp; Jetpack Compose with Light, Dark, <b>AMOLED Black (<code>#000000</code>)</b>, and Material You Dynamic Color. Drag-and-drop tabs and cards, switch between floating or docked nav bars, and update seamlessly via GitHub Releases (Stable &amp; Pre-release).
    </td>
  </tr>
</table>

---

## Download

1. Install directly from [**Orion Store**](https://rookieenough.github.io/Orion-Data/app/?id=deviceinfo) or grab the latest signed APK from [**GitHub Releases**](https://github.com/neverleftdevs/DeviceInfo/releases/latest).
2. *(Optional)* Grant **Shizuku** access inside Bonnet to unlock extended per-app storage telemetry and one-tap silent updates.

---

## Privacy & Security

- **Zero Ads. Zero Trackers.** No analytics SDKs, no telemetry, and no background network calls.
- **Local-First Diagnostics:** APK decompilation, speed checks, and PDF report exports run locally with IP masking enabled by default.
- **Hardware-Backed BYOK:** If you enable ATLAS AI, your Gemini API key is encrypted with Android Keystore, excluded from cloud backups, and never shared with third parties.
- **Verified Releases:** In-app updater checks official GitHub Releases and verifies APK signatures before installation.

---

## Build from Source

<details>
<summary><b>Show build instructions</b> (Android Studio / JDK 17+)</summary>

```bash
git clone https://github.com/neverleftdevs/DeviceInfo.git
cd DeviceInfo
./gradlew assembleRelease
```

The compiled release APK will be generated at `app/build/outputs/apk/release/`.

</details>

---

## Contributors & Support

<div align="center">
  <a href="https://github.com/neverleftdevs/DeviceInfo/graphs/contributors">
    <img src="https://contrib.rocks/image?repo=neverleftdevs/DeviceInfo" alt="Bonnet Contributors" />
  </a>
</div>

<br />

<details>
<summary><b>Star History</b></summary>
<br />
<a href="https://www.star-history.com/?repos=neverleftdevs%2Fdeviceinfo&type=date&legend=top-left">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=neverleftdevs/deviceinfo&type=date&theme=dark&legend=top-left" />
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=neverleftdevs/deviceinfo&type=date&legend=top-left" />
    <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=neverleftdevs/deviceinfo&type=date&legend=top-left" />
  </picture>
</a>
</details>

<br />

<div id="support" align="center">
  <sub>
    ⭐ Star the repo if Bonnet helps you · 🐛 <a href="https://github.com/neverleftdevs/DeviceInfo/issues">Report an issue</a> · 💳 Optional UPI support inside the app<br /><br />
    Crafted by <a href="https://github.com/neverleftdevs"><b>neverleftdevs</b></a> &nbsp;·&nbsp;
    <a href="https://neverleftdevs.github.io/neverleftdevs/">Website</a> &nbsp;·&nbsp;
    <a href="https://instagram.com/rather_jahanzeb">Instagram</a> &nbsp;·&nbsp;
    <a href="LICENSE">Apache-2.0 License</a>
  </sub>
</div>
