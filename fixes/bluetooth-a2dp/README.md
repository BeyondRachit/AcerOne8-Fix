# Bluetooth A2DP routing fix

## What it fixes

On affected PHH-based GSIs, Bluetooth media devices connect normally but Audio Policy fails to register the A2DP output. Audio therefore remains on the tablet speaker.

This module applies the tested MediaTek/PHH compatibility properties. It does not replace audio-policy files or install an overlay.

## Installation without a PC

1. Download the ZIP from the repository's `releases` folder.
2. Open Magisk and select **Modules → Install from storage**.
3. Select the ZIP and reboot once.
4. Connect the Bluetooth earbud or speaker.
5. If audio remains on the tablet, open this module in Magisk and press **Action**.
6. Bluetooth restarts and the device should reconnect in about 15 seconds.

Do not select Magisk **Additional setup**, **Reinstall**, or **Direct install** on this tablet. Those actions are unrelated to this module.

## Verification

With USB debugging available, the route can be checked using:

```sh
adb shell dumpsys audio | grep -E "bt_a2dp|mBluetoothName"
```

Expected output includes `Devices: bt_a2dp` and the connected device name.

## Rollback

In Magisk, remove the module and reboot. The uninstall script removes only the properties/settings created by this fix.

## Source

The complete module source is in [`module/`](module/).
