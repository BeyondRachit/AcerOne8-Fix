# Acer One 8 fixes and utilities

Verified fixes and utilities for **Acer One 8 T4-82L-G2** running Android 16 Infinity GSI with PHH Treble Settings.

| Item | Download | Details |
| --- | --- | --- |
| Bluetooth audio fix (Magisk module) | [`AcerOne8-A2DP-v5.0-rc1.zip`](releases/AcerOne8-A2DP-v5.0-rc1.zip) | [Installation and troubleshooting](fixes/bluetooth-a2dp/README.md) |
| MIET Hostel WiFi app (Android APK) | [`HostelWiFi-v1.1.0.apk`](releases/HostelWiFi-v1.1.0.apk) | [Features, setup and build](fixes/hostel-wifi/README.md) · [dedicated repo](https://github.com/BeyondRachit/MIET-Hostel-WiFi) |

[SHA-256 checksums](releases/SHA256SUMS) · [MIT license](LICENSE)

## Bluetooth audio fix

For Acer One 8 T4-82L-G2 running Android 16 Infinity GSI with PHH Treble Settings and Magisk. Use this module when a Bluetooth headset connects but media keeps playing through the tablet speaker.

**Release candidate.** The diagnostic logic has passed simulated tests. This build still needs a tablet reboot test.

The module checks for a recent A2DP registration error, a connected headset and repeated speaker fallback. If the problem persists, it selects the runtime audio path, refreshes Bluetooth and checks the media route again. It skips recovery during calls or when the route is already working.

A refresh briefly disconnects all Bluetooth accessories, including keyboards. Check the volume before playing audio again. Recovery attempts have a five-minute cooldown and an automatic limit of two per boot.

[Module source](fixes/bluetooth-a2dp/module/)

## MIET Hostel WiFi app

A root-free Android app for MIET hostel Wi-Fi: manual sign-in with your own roll number and password, optional encrypted auto sign-in after restart or when Wi-Fi returns, laptop-use pause and resume, room switching, login-limit retry, and local connection history. Android 9+ phones and tablets. No credentials are included.

[Full guide](fixes/hostel-wifi/README.md) · [App source](fixes/hostel-wifi/src/) · [Build script](fixes/hostel-wifi/build.ps1)

## Development

Run `sh tests/test.sh` and `python3 tests/test_hostel_wifi.py` from the repository root. Run `python3 build.py` to rebuild the module ZIP and refresh `releases/SHA256SUMS`. To rebuild the Android APK on Windows, run `.\fixes\hostel-wifi\build.ps1 -BuildOnly`.

[Report an issue](https://github.com/BeyondRachit/AcerOne8-Fix/issues) with the device, ROM, version and relevant result. Omit personal details and raw device logs.
