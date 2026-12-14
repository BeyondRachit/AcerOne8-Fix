<div align="center">

# 🛠️ AcerOne8 Fix

**Safe, transparent and recovery-friendly fixes for the Acer One 8 T4-82L-G2**

[![Device](https://img.shields.io/badge/device-Acer_One_8-00A86B?style=for-the-badge&logo=android&logoColor=white)](#-compatibility)
[![Android](https://img.shields.io/badge/Android-16-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#-compatibility)
[![Magisk](https://img.shields.io/badge/Magisk-Rooted-00AF9C?style=for-the-badge&logo=magisk&logoColor=white)](#-installation)
[![License](https://img.shields.io/github/license/BeyondRachit/AcerOne8-Fix?style=for-the-badge&color=5865F2)](LICENSE)

[![Latest commit](https://img.shields.io/github/last-commit/BeyondRachit/AcerOne8-Fix?style=flat-square)](https://github.com/BeyondRachit/AcerOne8-Fix/commits/main)
[![Repository size](https://img.shields.io/github/repo-size/BeyondRachit/AcerOne8-Fix?style=flat-square)](https://github.com/BeyondRachit/AcerOne8-Fix)
[![Issues](https://img.shields.io/github/issues/BeyondRachit/AcerOne8-Fix?style=flat-square)](https://github.com/BeyondRachit/AcerOne8-Fix/issues)

Tested fixes for common bugs found after installing PHH/Treble GSIs. Every fix includes readable source, installation steps, verification and rollback instructions.

[⬇️ Download Bluetooth Fix](releases/AcerOne8-Bluetooth-A2DP-Fix-v4-safe.zip) · [📖 Instructions](fixes/bluetooth-a2dp/README.md) · [🐞 Report a bug](https://github.com/BeyondRachit/AcerOne8-Fix/issues/new)

</div>

---

## ✨ Available fixes

| Fix | Symptom | Status | PC required |
| --- | --- | :---: | :---: |
| 🎧 **Bluetooth A2DP routing** | Earbuds/speaker connect, but sound continues through the tablet | ✅ Verified | ❌ No |

### 🎧 Bluetooth A2DP routing

Some GSIs connect to a Bluetooth media device correctly but fail to register it with Android Audio Policy.

```text
Before:  mBluetoothName=null
         APM failed to make available A2DP device ... error=1

After:   Devices: bt_a2dp
         mBluetoothName=<connected audio device>
```

The module applies the tested MediaTek/PHH compatibility properties and provides a manual **Action** button to refresh Bluetooth routing without a PC.

> [!IMPORTANT]
> This is a properties-only fix. It does not replace system/vendor audio files, install policy overlays or flash a boot image.

## 📦 Installation

1. Download [`AcerOne8-Bluetooth-A2DP-Fix-v4-safe.zip`](releases/AcerOne8-Bluetooth-A2DP-Fix-v4-safe.zip).
2. Open **Magisk → Modules → Install from storage**.
3. Select the downloaded ZIP and reboot once.
4. Connect your Bluetooth earbuds or speaker.
5. If audio remains on the tablet, open the module in Magisk and press **Action**.
6. Wait about 15 seconds for Bluetooth to restart and reconnect.

> [!WARNING]
> Do not press Magisk **Additional setup**, **Reinstall** or **Direct install** for this fix. Those options are unrelated to the module.

## ✅ Compatibility

| Component | Tested configuration |
| --- | --- |
| Device | Acer One 8 T4-82L-G2 |
| Architecture | ARM64 A/B |
| ROM family | PHH/Treble GSI |
| Tested ROM | Infinity X 3.12 |
| Android | 16 |
| Root | Magisk 31.1 |

The installer performs a strict device and PHH environment check. Unsupported devices are rejected instead of receiving untested changes.

## 🔍 Verification

Optional ADB check:

```sh
adb shell dumpsys audio | grep -E "bt_a2dp|mBluetoothName"
```

A successful route contains both `Devices: bt_a2dp` and the connected Bluetooth device name.

## 🛡️ Safety design

- ✅ Readable module source
- ✅ Exact model guard
- ✅ PHH/Treble environment guard
- ✅ Clean uninstall and rollback
- ✅ No automatic reboot from the Action button
- ❌ No boot/init_boot flashing
- ❌ No system/vendor file replacement
- ❌ No MDM, modem, IMEI or NVRAM modification
- ❌ No device backups, credentials or diagnostic identifiers in this repository

Always keep a known-good recovery path before experimenting with root modules or custom ROMs.

## 🗂️ Project structure

```text
AcerOne8-Fix/
├── fixes/
│   └── bluetooth-a2dp/
│       ├── README.md
│       └── module/          # Complete readable source
├── releases/                # Installable verified packages
├── LICENSE
└── README.md
```

Future fixes will live under `fixes/<bug-name>/`, each with its own documentation, source, verification and rollback process.

## 🤝 Contributing

Found another reproducible Acer One 8 GSI bug?

1. Open an [issue](https://github.com/BeyondRachit/AcerOne8-Fix/issues/new) with the ROM name, Android version and symptoms.
2. Remove serial numbers, Bluetooth addresses, IMEI and account information from logs.
3. Include the exact steps needed to reproduce the problem.
4. Test fixes on the same device/build before proposing them for general use.

Pull requests are welcome when they include source, clear scope and rollback instructions.

## 📄 License

Released under the [MIT License](LICENSE).

<div align="center">

Made for the Acer One 8 community • Fixes you can inspect before installing

</div>
