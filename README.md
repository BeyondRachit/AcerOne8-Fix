# AcerOne8 Fix

Verified fixes and recovery-friendly utilities for the **Acer One 8 T4-82L-G2** running PHH/Treble GSIs.

## Available fixes

### Bluetooth A2DP routing

Fixes the GSI issue where an earbud or speaker appears connected and active, but media continues playing through the tablet speaker.

Typical diagnostic state:

```text
mBluetoothName=null
APM failed to make available A2DP device ... error=1
```

After the fix:

```text
Devices: bt_a2dp
mBluetoothName=<connected audio device>
```

Download: [AcerOne8-Bluetooth-A2DP-Fix-v4-safe.zip](releases/AcerOne8-Bluetooth-A2DP-Fix-v4-safe.zip)

Detailed instructions: [Bluetooth A2DP fix](fixes/bluetooth-a2dp/README.md)

## Repository layout

```text
fixes/
  bluetooth-a2dp/
    module/       Readable Magisk module source
releases/         Installable, verified packages
```

Future fixes should be added under `fixes/<bug-name>/` with their own README, source and rollback instructions.

## Safety scope

- Exact supported model: Acer One 8 T4-82L-G2
- Intended ROM family: rooted PHH/Treble GSI
- Tested ROM: Infinity X 3.12, Android 16
- No boot image, system/vendor file, MDM, modem, IMEI or NVRAM modification
- Unsupported devices are rejected by the installer

Keep a working recovery path before installing any root module. Do not use archived experiments or packages copied from unverified sources.

## License

MIT. See [LICENSE](LICENSE).
