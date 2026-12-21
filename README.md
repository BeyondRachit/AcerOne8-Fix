# Acer One 8 Bluetooth audio fix

For **Acer One 8 T4-82L-G2** with Android 16 Infinity GSI, PHH Treble Settings and Magisk. The symptom is a connected Bluetooth headset with media still playing on the tablet speaker.

| Download | Evidence | When to use |
| --- | --- | --- |
| [v5.0-rc1](releases/AcerOne8-A2DP-v5.0-rc1.zip) | Simulated tests only | Diagnose first, then recover a confirmed registration failure |
| [v4.4](releases/AcerOne8-A2DP-v4.4-local.zip) | Automatic routing verified after reboot on two tablets with Magisk 31.1 | Keep this version if it works for you |

[Install, diagnose and roll back](fixes/bluetooth-a2dp/README.md) · [v5 source](fixes/bluetooth-a2dp/module/) · [Checksums](releases/SHA256SUMS)

## What changed

| Behavior | Original v4 | v4.4 | v5.0-rc1 |
| --- | --- | --- | --- |
| At startup | Writes four persistent properties and a global setting | Selects the runtime HAL when no Bluetooth route is active | Waits for a recent A2DP error and checks the current route |
| Recovery | Manual Bluetooth restart | Handles the first matching error per boot | Watches later events too, with a five-minute cooldown and a two-attempt automatic limit |
| Action | Reapplies settings and restarts Bluetooth | Skips a working route | Diagnoses current audio state and only repairs a confirmed failure |
| Removal | Deletes settings without knowing their old values | Runtime changes expire on reboot | Same runtime-only behavior |

During recovery **all Bluetooth accessories briefly disconnect**, including keyboards. After reconnection, check the volume before playing media. Android can restore a high volume. The module never raises volume itself.

The old v4 archive is retained for history. Its uninstall script can erase pre-existing preferences. Read the migration notes before changing a legacy installation. No boot image, system audio policy or vendor files are replaced by v5.

## Development

From the repository root run `sh tests/test.sh` in a POSIX shell with awk, then `python3 build.py` to rebuild the v5 ZIP and checksum list. The tests simulate framework output and never connect to a device. The v4.4 ZIP is an archived build with readable scripts inside. The module directory tracks v5.

Report regressions in [Issues](https://github.com/BeyondRachit/AcerOne8-Fix/issues). Include ROM, module version, whether media audio is enabled and the Action result. Omit names, addresses and full device logs.

[MIT license](LICENSE)
