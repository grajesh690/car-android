#!/bin/bash
# Turns the original home screen back on and makes it the default again. Usage: ./restore-old-home.sh [stereo-ip]
set -euo pipefail
S="${1:-172.20.10.4}:5555"
adb connect "$S"
adb -s "$S" shell pm enable com.dofun.variety
adb -s "$S" shell cmd package set-home-activity com.dofun.variety/com.dofun.overseasvariety.Launcher
adb -s "$S" shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -1
