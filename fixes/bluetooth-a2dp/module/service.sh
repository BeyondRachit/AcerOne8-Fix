#!/system/bin/sh
MODDIR=${0%/*}
. "$MODDIR/common.sh" || exit 1
i=0
while [ "$(getprop sys.boot_completed)" != 1 ]; do
  [ "$i" -lt 120 ] || exit 1
  sleep 2
  i=$((i+1))
done
compatible && enabled || exit 1
log -t AcerOne8 "A2DP monitor ready"
# Only timestamps leave the filter. No polling, no address or device name saved.
events | while read -r stamp; do
  enabled || break
  fresh "$stamp" || continue
  sleep 5
  recover "$stamp" auto | while read -r status; do log -t AcerOne8 "$status"; done
done
