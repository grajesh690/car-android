#!/bin/bash
# Re-enables the apps disabled on the stereo on 2026-12-28.
# Usage: ./undo-debloat.sh [stereo-ip]          re-enable all
#        ./undo-debloat.sh <stereo-ip> <package>  re-enable one
S="${1:-172.20.10.4}:5555"
PKGS="com.abupdate.fota_demo_iot com.alensw.PicFolder com.android.printspooler com.android.printservice.recommendation com.google.android.ims com.google.android.partnersetup com.android.dreams.basic com.tw.core com.dofun.variety"
[ -n "$2" ] && PKGS="$2"
adb connect "$S"
for p in $PKGS; do adb -s "$S" shell pm enable "$p" </dev/null; done
