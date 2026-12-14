#!/system/bin/sh

TAG="acerone8_bt_a2dp_fix"
model="$(getprop ro.product.model)"
product="$(getprop ro.product.device)"

if [ "$model" != "Acer One 8 T4-82L-G2" ] && [ "$product" != "AcerOne8T4-82L-G2" ]; then
  log -t "$TAG" "Action refused: unsupported device"
  exit 1
fi

resetprop -p persist.sys.phh.disable_a2dp_offload 0
resetprop -p persist.sys.bt.unsupport.features 00000000
resetprop -p persist.sys.bt.unsupport.states 00000000
resetprop -p persist.sys.bt.unsupport.stdfeatures 000001
settings put global bluetooth_disable_a2dp_offload 0

# Re-select the GSI system Bluetooth audio path. On the tested builds the
# effective selector is transient, so it is intentionally applied only here.
resetprop persist.bluetooth.system_audio_hal.enabled 0

svc bluetooth disable
sleep 4
svc bluetooth enable
sleep 12

log -t "$TAG" "Manual Action completed; reconnect the audio device if needed"
