# Acer One 8 Bluetooth audio fix

[**Download v5.0-rc1 for Magisk**](https://github.com/BeyondRachit/AcerOne8-Fix/raw/refs/heads/main/releases/AcerOne8-A2DP-v5.0-rc1.zip) · [Installation and troubleshooting](fixes/bluetooth-a2dp/README.md) · [SHA-256](releases/SHA256SUMS)

For **Acer One 8 T4-82L-G2** running Android 16 Infinity GSI with PHH Treble Settings and Magisk. Use this module when a Bluetooth headset connects but media keeps playing through the tablet speaker.

**Release candidate.** The diagnostic logic has passed simulated tests. This build still needs a tablet reboot test.

## How it works

The module checks for a recent A2DP registration error, a connected headset and repeated speaker fallback. If the problem persists, it selects the runtime audio path, refreshes Bluetooth and checks the media route again. It skips recovery during calls or when the route is already working.

A refresh briefly disconnects all Bluetooth accessories, including keyboards. Check the volume before playing audio again. Recovery attempts have a five-minute cooldown and an automatic limit of two per boot.

## Development

[Module source](fixes/bluetooth-a2dp/module/) · [Tests](tests/test.sh) · [MIT license](LICENSE)

Run `sh tests/test.sh` from the repository root in a POSIX shell with awk. Run `python3 build.py` to rebuild the module ZIP and checksum.

[Report an issue](https://github.com/BeyondRachit/AcerOne8-Fix/issues) with the ROM, module version and Action result. Omit personal details and raw device logs.
