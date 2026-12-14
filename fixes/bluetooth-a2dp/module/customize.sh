#!/system/bin/sh

SKIPMOUNT=true
PROPFILE=false
POSTFSDATA=false
LATESTARTSERVICE=true

ui_print "- Checking target device"
model="$(getprop ro.product.model)"
product="$(getprop ro.product.device)"

if [ "$model" != "Acer One 8 T4-82L-G2" ] && [ "$product" != "AcerOne8T4-82L-G2" ]; then
  abort "! Unsupported device: $model / $product"
fi

if ! pm list packages 2>/dev/null | grep -q "me.phh.treble.app"; then
  abort "! PHH Treble Settings not found; unsupported ROM"
fi

ui_print "- Compatible Acer PHH GSI detected"
ui_print "- Installing properties-only fix"
ui_print "- No boot/system files or overlays are modified"
ui_print "- After boot, use the module Action button if audio is still on the tablet"

set_perm "$MODPATH/service.sh" 0 0 0755
set_perm "$MODPATH/action.sh" 0 0 0755
set_perm "$MODPATH/uninstall.sh" 0 0 0755
