#!/system/bin/sh
HAL=persist.bluetooth.system_audio_hal.enabled
STATE=/dev/acerone8_a2dp_v5
PATTERN='APM failed to make available A2DP device'
compatible() {
  vmodel=$(getprop ro.product.vendor.model)
  pmodel=$(getprop ro.product.model)
  vdev=$(getprop ro.product.vendor.device)
  pdev=$(getprop ro.product.device)
  if [ "$vmodel" = "Acer One 8 T4-82L-G2" ] || [ "$pmodel" = "Acer One 8 T4-82L-G2" ]; then
    [ "$vdev" = AcerOne8T4-82L-G2 ] || [ "$pdev" = AcerOne8T4-82L-G2 ]
    return $?
  fi
  return 1
}
enabled() {
  [ ! -e "$MODDIR/disable" ] && [ ! -e "$MODDIR/remove" ]
}
audio_state() {
  dumpsys audio | awk '
  /mAudioModeOwner:.*mMode=/ {mode=($0 ~ /mMode=MODE_NORMAL([^A-Z0-9_]|$)/ ? 1 : 2)}
  /^[[:space:]-]*STREAM_MUSIC:/ {music=1; next}
  music && /^[[:space:]-]*STREAM_/ {music=0}
  music && /^[[:space:]]*Muted:[[:space:]]*(true|false)([[:space:]]|$)/ {mute=$2}
  music && /^[[:space:]]*Devices:/ {
    if ($0 ~ /bt_a2dp/) route="bt"
    else if ($2 ~ /^speaker(\([^)]*\))?$/ && NF==2) route="speaker"
    else route="other"
    music=0
  }
  END {
    if(mode==2) print "call"
    else if(mode!=1 || !route || (mute!="true" && mute!="false")) print "unknown"
    else if(mute=="true") print "muted"
    else print route
  }'
}
a2dp_connected() {
  dumpsys bluetooth_manager | awk '/Profile:/{a=($2=="A2dpService")} a && /mConnectionState: STATE_CONNECTED([^A-Z0-9_]|$)/{ok=1} END{exit !ok}'
}
events() {
  logcat "$@" -b system -b main -v epoch -e "$PATTERN" -s AS.AudioDeviceInventory:E 2>/dev/null |
  while read -r stamp message; do
    case "$message" in *"$PATTERN"*) echo "${stamp%%.*}" ;; esac
  done
}
clock_now() { date +%s; }
uptime_s() { awk '{print int($1)}' /proc/uptime; }
fresh() {
  case "$1" in ''|*[!0-9]*) return 1 ;; esac
  age=$(( $(clock_now) - $1 ))
  [ "$age" -ge 0 ] && [ "$age" -le 180 ] && [ "$age" -le "$(uptime_s)" ]
}
bt_cmd() { /system/bin/cmd bluetooth_manager "$1"; }
volume() {
  /system/bin/cmd media_session volume --stream 3 --get 2>/dev/null |
    awk '/volume is [0-9]+ in range/{for(i=1;i<=NF;i++) if($i=="is") print $(i+1)}'
}
diagnose() {
  enabled || { echo "Module disabled or pending removal."; return 1; }
  case "$(settings get global bluetooth_on)" in
    1) ;;
    0) echo "Bluetooth is off. Turn it on and connect a headset."; return 1 ;;
    *) echo "Cannot confirm Bluetooth state."; return 1 ;;
  esac
  route=$(audio_state)
  case "$route" in
    call) echo "Call or communication mode active. Try again after the call."; return 1 ;;
    muted) echo "Media muted. Unmute manually at low volume."; return 1 ;;
    unknown|'') echo "Audio policy unavailable. No change."; return 1 ;;
    other) echo "Another output is selected. Check the media output picker."; return 1 ;;
    bt) if [ "$(volume)" = 0 ]; then echo "Bluetooth routed. Media volume is zero. Raise it slowly."
        else echo "Bluetooth media route active. Check headset volume if silent."; fi
        return 1 ;;
    speaker) ;;
    *) return 1 ;;
  esac
  a2dp_connected || { echo "No connected A2DP profile. Connect a headset and enable Media audio."; return 1; }
  fresh "$1" || { echo "Speaker selected without a recent policy failure. Check output selection or reconnect."; return 1; }
  echo "Confirmed A2DP registration failure with media on speaker."
}
recover() (
  umask 077
  mkdir -p "$STATE" || exit 1
  mkdir "$STATE/busy" 2>/dev/null || { echo "Another check is running."; exit 0; }
  trap 'rmdir "$STATE/busy" 2>/dev/null' EXIT
  diagnose "$1" || exit 0
  sleep 3
  diagnose "$1" || exit 0
  last=0; count=0
  if [ -s "$STATE/history" ]; then
    read -r last count < "$STATE/history" || exit 1
    case "$last$count" in *[!0-9]*) exit 1 ;; esac
    if [ $(( $(uptime_s) - last )) -lt 300 ]; then
      echo "Recent attempt. Wait five minutes before retrying."; exit 0
    fi
  fi
  if [ "$2" = auto ] && [ "$count" -ge 2 ]; then echo "Automatic retry limit reached."; exit 0; fi
  previous=$(getprop "$HAL")
  case "$previous" in 0|1|false|true|'') ;; *) echo "Unknown HAL value. No change."; exit 1 ;; esac
  echo "$(uptime_s) $((count+1))" > "$STATE/history" || exit 1
  if [ "$previous" != 0 ] && [ "$previous" != false ]; then
    resetprop -n "$HAL" 0 && [ "$(getprop "$HAL")" = 0 ] || { echo "HAL selection failed."; exit 1; }
  fi
  # Avoid cycling if a late framework update solved it, or a call started.
  diagnose "$1" || exit 0
  echo "Refreshing Bluetooth once. Accessories briefly disconnect."
  bt_cmd disable >/dev/null || { echo "Bluetooth disable failed."; exit 1; }
  bt_cmd wait-for-state:STATE_OFF >/dev/null || echo "OFF confirmation timed out."
  sleep 4
  bt_cmd enable >/dev/null || { sleep 2; bt_cmd enable >/dev/null || { echo "Enable failed. Switch Bluetooth on manually."; exit 1; }; }
  bt_cmd wait-for-state:STATE_ON >/dev/null || echo "ON confirmation timed out."
  i=0
  while [ "$i" -lt 12 ]; do
    sleep 2
    case "$(audio_state)" in
      bt) echo "Bluetooth media route restored. Test at low volume."; exit 0 ;;
      call|muted|other) echo "Audio state changed. No further action."; exit 0 ;;
    esac
    i=$((i+1))
  done
  echo "Route unconfirmed. Reconnect manually and check Media audio."
  exit 1
)
