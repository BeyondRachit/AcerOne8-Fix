# Bluetooth media routing

## Installation

1. Check the tablet model, Android 16 Infinity GSI and PHH Settings. The installer checks the vendor model and device, Android SDK 36, the infinity_gsi-user build flavor and the PHH package on user 0.
2. Download the [v5.0-rc1 module ZIP](../../releases/AcerOne8-A2DP-v5.0-rc1.zip). Keep a working recovery path.
3. In Magisk open **Modules → Install from storage**, select the module ZIP and reboot. Do not install the GitHub source archive or use Direct Install.
4. Connect the headset, check media volume at a low level and play a short clip. If sound stays on the speaker, wait up to a minute. Inspect the result with **Modules → Action**.

**Legacy installations.** If the installer detects an older uninstall script, review your Bluetooth settings before removal. That script can delete existing preferences. Use a known backup or consult your ROM maintainer before migrating.

## v5 decisions

| Observation | Response |
| --- | --- |
| Bluetooth off or no connected A2DP media profile | Leave it alone. Check pairing and Media audio. |
| Call, communication mode, mute, other output or unknown audio dump | Skip. Wait for the call to end, unmute or check the output picker. |
| Bluetooth already selected | Do not restart. Action reports zero volume if detected. Check the headset if silent. |
| Speaker selected without a recent policy failure | Leave the output choice alone. Reconnect to generate a fresh event. |
| Recent A2DP registration error, connected A2DP, normal mode and repeated speaker fallback | Select runtime HAL value 0 only if needed. Recheck, cycle Bluetooth once if still stuck, then verify the music route. |
| Failed recovery | No immediate retry. Check Media audio and reconnect. Manually enable Bluetooth if the OS refused to re-enable it. |

The filtered log reader accepts the AS.AudioDeviceInventory error for at most 180 seconds within this boot. The module keeps a transient attempt counter and lock in /dev. There is no file containing device names or raw log lines. A five-minute cooldown applies to Action and automatic recovery. Manual attempts count toward the automatic budget of two per boot. Action also requires recent error evidence. The module uses Android's cmd bluetooth_manager directly because Magisk's standalone shell can resolve svc to BusyBox.

### Diagnostics without changes

With root access granted to ADB shell, run

```sh
adb shell "su -c 'sh /data/adb/modules/acerone8_bt_a2dp_fix/action.sh --check'"
adb shell "logcat -d -s AcerOne8:I"
```

Check STREAM_MUSIC in dumpsys audio for bt_a2dp. A route is evidence of Android's output selection. Confirm sound by listening. No support is claimed for microphone quality, pairing faults, broken hardware or other ROMs. If Android's logging or dump format differs, v5 may skip recovery.

### Rollback

Disable or remove v5 in Magisk and reboot. Runtime selector changes expire on reboot. A Bluetooth refresh may interrupt accessories. No factory reset or boot flashing is needed.
