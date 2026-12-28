#!/bin/sh
# Run from the repository root. No adb or real device commands are used.
set -e
MODDIR=fixes/bluetooth-a2dp/module
. "$MODDIR/common.sh"
T=$(mktemp -d)
STATE="$T/state"
trap 'rm -rf "$T"' EXIT
calls="$T/calls"
settings() { echo "$on"; }
uptime_s() { echo 500; }
clock_now() { echo 2000000000; }
volume() { echo "$vol"; }
sleep() { :; }
logcat() { echo '1999999998.123  400 201  E AS.AudioDeviceInventory: APM failed to make available A2DP device [redacted]'; }
pm() { echo package:me.phh.treble.app; }
getprop() {
  case "$1" in
    ro.product.vendor.model) echo "$vmodel" ;;
    ro.product.model) echo "$pmodel" ;;
    ro.product.vendor.device) echo "$vdev" ;;
    ro.product.device) echo "$pdev" ;;
    ro.build.version.sdk) echo "$sdk" ;;
    ro.build.flavor) echo "$flavor" ;;
    *) echo "$hal" ;;
  esac
}
resetprop() { echo selector >> "$calls"; hal=0; }
bt_cmd() {
  echo "$1" >> "$calls"
  if [ "$1" = enable ]; then route='bt_a2dp(80)'; fi
}
dumpsys() {
  if [ "$1" = bluetooth_manager ]; then
    echo "Profile: A2dpService
    mConnectionState: STATE_$link, mLastConnectionState: STATE_CONNECTING
Profile: HeadsetService
    mConnectionState: STATE_CONNECTED"
  else
    echo "- STREAM_MUSIC:
   Muted: $mute
   Muted Internally: false
   Devices: $route
- STREAM_ALARM:
   Devices: speaker(2)
  mAudioModeOwner: AudioModeInfo: mMode=MODE_$mode$mode_sep"
  fi
}
check_skip() {
  : > "$calls"
  recover "$stamp" auto >/dev/null
  [ ! -s "$calls" ] || { echo "Unexpected change in $1"; exit 1; }
  echo "PASS $1"
}
on=1; vol=5; mode=NORMAL; mode_sep=', mPid=0'; link=CONNECTED; mute=false; route='speaker(2)'; hal=true
vmodel='Acer One 8 T4-82L-G2'; pmodel='Acer One 8 T4-82L-G2'
vdev=AcerOne8T4-82L-G2; pdev=AcerOne8T4-82L-G2
flavor=infinity_gsi-user; sdk=36
compatible; echo "PASS compatibility infinity"
flavor=lineage_arm64_bgN4-userdebug; sdk=36
compatible; echo "PASS compatibility lineage"
flavor=aosp_arm64-user; sdk=33; pm() { :; }
compatible; echo "PASS compatibility generic sdk33 no-phh"
vmodel='Other'; pmodel='Other'
if compatible; then exit 1; fi
vmodel='Acer One 8 T4-82L-G2'; pmodel='Acer One 8 T4-82L-G2'
echo "PASS compatibility rejects wrong device"
stamp=$(events -d)
[ "$stamp" = 1999999998 ]; echo "PASS filtered timestamp"
[ "$(audio_state)" = speaker ]; echo "PASS audio_state ignores Muted Internally"
mode_sep=''; [ "$(audio_state)" = speaker ]; mode_sep=', mPid=0'; echo "PASS audio_state no comma"
mute=true; [ "$(audio_state)" = muted ]; mute=false; echo "PASS audio_state muted with Muted Internally false"
on=0; check_skip off; on=1
link=DISCONNECTED; check_skip disconnected; link=CONNECTED
mode=IN_CALL; check_skip call; mode=NORMAL
mute=true; check_skip muted; mute=false
route='bt_a2dp(80)'; check_skip healthy
vol=0; check_skip zero; vol=5
route='wired_headphone(8)'; check_skip wired
route='speaker(2)'; stamp=1999999600; check_skip stale
stamp=''; check_skip no_error
stamp=1999999998
echo '490 1' > "$STATE/history"; check_skip cooldown
echo '100 2' > "$STATE/history"; check_skip retry_limit
echo '100 1' > "$STATE/history"
recover "$stamp" auto > "$T/result"
grep -q 'route restored' "$T/result"
[ "$(cat "$calls")" = "selector
disable
wait-for-state:STATE_OFF
enable
wait-for-state:STATE_ON" ]
echo "PASS recovery and verification"
check_skip no_loop
hal=0
echo '100 0' > "$STATE/history"
recover "$stamp" manual > "$T/result"
[ "$(head -1 "$calls")" = disable ]
echo "PASS already selected HAL"
