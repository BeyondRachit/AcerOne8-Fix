#!/system/bin/sh

TAG="acerone8_bt_a2dp_fix"

until [ "$(getprop sys.boot_completed)" = "1" ]; do
  sleep 3
done

model="$(getprop ro.product.model)"
product="$(getprop ro.product.device)"
if [ "$model" != "Acer One 8 T4-82L-G2" ] && [ "$product" != "AcerOne8T4-82L-G2" ]; then
  log -t "$TAG" "Model mismatch; no changes applied"
  exit 0
fi

resetprop -p persist.sys.phh.disable_a2dp_offload 0
resetprop -p persist.sys.bt.unsupport.features 00000000
resetprop -p persist.sys.bt.unsupport.states 00000000
resetprop -p persist.sys.bt.unsupport.stdfeatures 000001
settings put global bluetooth_disable_a2dp_offload 0

log -t "$TAG" "Safe A2DP properties applied; no automatic Bluetooth restart"
