#!/system/bin/sh

settings delete global bluetooth_disable_a2dp_offload
resetprop -p --delete persist.sys.phh.disable_a2dp_offload
resetprop -p --delete persist.sys.bt.unsupport.features
resetprop -p --delete persist.sys.bt.unsupport.states
resetprop -p --delete persist.sys.bt.unsupport.stdfeatures
resetprop --delete persist.bluetooth.system_audio_hal.enabled
