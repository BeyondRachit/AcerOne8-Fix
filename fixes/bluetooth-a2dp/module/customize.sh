#!/system/bin/sh
SKIPMOUNT=true
. "$MODPATH/common.sh" || abort "! Missing common.sh"
compatible || abort "! Requires Acer One 8 T4-82L-G2"
ui_print "- Detected SDK $(getprop ro.build.version.sdk) ($(getprop ro.build.flavor))"
if [ -f /data/adb/modules/acerone8_bt_a2dp_fix/uninstall.sh ]; then
  abort "! Legacy v4 detected. Review its persistent settings before migration. See README."
fi
for script in service.sh action.sh common.sh; do
  set_perm "$MODPATH/$script" 0 0 0755
done
ui_print "- A2DP diagnostic and conditional repair. Reboot to activate."
