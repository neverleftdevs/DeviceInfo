<div align="center">

<img src="https://raw.githubusercontent.com/neverleftdevs/DeviceInfo/main/screenshots/file_00000000b6788208b85deb1c0e8975f4.png" width="108" alt="Bonnet App Icon" />

<h1>BONNET</h1>

<p>
  <strong>Precision Android hardware &amp; system diagnostics — fast, local, and bloat-free.</strong><br />
  <sub>Formerly <b>DeviceInfo</b> · <code>dev.neverleft.deviceinfo</code> · Android 7 – 17</sub>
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
  <a href="#privacy">Privacy</a> &nbsp;·&nbsp;
  <a href="#build-from-source">Build</a>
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
> **Upgrading from DeviceInfo?** Bonnet keeps the same package ID (`dev.neverleft.deviceinfo`), so updates install cleanly right over your existing app without losing preferences.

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
      <h3>⚡ Material 3 &amp; AMOLED Black</h3>
      Built with Kotlin &amp; Jetpack Compose for zero-lag scrolling, Material You dynamic color, Light/Dark/AMOLED themes, and a floating or docked navigation bar.
    </td>
    <td width="50%" valign="top">
      <h3>🧩 Customizable Workspace</h3>
      Drag and reorder tabs, navigation items, and dashboard cards to keep the hardware metrics you check most right up front.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>📊 Live Hardware &amp; Sensors</h3>
      Real-time SoC, GPU, RAM, storage, battery health &amp; voltage, display specs, thermals, and a grouped sensor engine without duplicate clutter.
    </td>
    <td width="50%" valign="top">
      <h3>📦 Apps &amp; APK Decompiler</h3>
      Inspect installed packages, permissions, and signatures—or unpack APKs locally to view <code>AndroidManifest.xml</code>, DEX pseudocode/Smali, and resources.
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🌐 Masked Speed Test &amp; PDF Export</h3>
      Run quick HTTPS download/upload checks with IP masking, export local PDF diagnostic reports, and configure tap-to-copy (All / Important / None).
    </td>
    <td width="50%" valign="top">
      <h3>✨ ATLAS AI &amp; Shizuku Bridge</h3>
      Optional Gemini-powered assistant (BYOK, encrypted in Android Keystore), passive root detection, Shizuku telemetry, and silent in-app updates.
    </td>
  </tr>
</table>

---

## Download

1. Install via [**Orion Store**](https://rookieenough.github.io/Orion-Data/app/?id=deviceinfo) or grab the latest signed APK from [**GitHub Releases**](https://github.com/neverleftdevs/DeviceInfo/releases/latest).
2. *(Optional)* Grant **Shizuku** access inside Bonnet for extended per-app storage metrics and seamless one-tap update installs.

---

## Privacy

- **Zero Trackers:** No ads, no analytics SDKs, and no background telemetry.
- **Local-First:** PDF exports, APK inspection, and diagnostics run entirely on-device with IP masking enabled by default.
- **Keystore-Protected BYOK:** If you enable ATLAS AI, your Gemini API key is encrypted via Android Keystore and excluded from cloud backups.

---

## Build from Source

<details>
<summary><b>Show build instructions</b> (Android Studio / JDK 17+)</summary>

```bash
git clone https://github.com/neverleftdevs/DeviceInfo.git
cd DeviceInfo
./gradlew assembleRelease
```

The output APK is generated at `app/build/outputs/apk/release/`.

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

<div align="center">
  <sub>
    ⭐ Star the repo if Bonnet helps you · 🐛 <a href="https://github.com/neverleftdevs/DeviceInfo/issues">Report an issue</a> · 💳 Optional UPI support inside the app<br /><br />
    Crafted by <a href="https://github.com/neverleftdevs"><b>neverleftdevs</b></a> &nbsp;·&nbsp;
    <a href="https://neverleftdevs.github.io/neverleftdevs/">Website</a> &nbsp;·&nbsp;
    <a href="https://instagram.com/rather_jahanzeb">Instagram</a> &nbsp;·&nbsp;
    <a href="LICENSE">Apache-2.0 License</a>
  </sub>
</div>
