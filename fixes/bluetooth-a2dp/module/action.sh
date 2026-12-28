#!/system/bin/sh
MODDIR=${0%/*}
. "$MODDIR/common.sh" || exit 1
compatible || { echo "Unsupported device."; exit 1; }
stamp=$(events -d | tail -n 1)
if [ "$1" = --check ]; then diagnose "$stamp" || :; exit 0; fi
diagnose "$stamp" || exit 0
recover "$stamp" manual
