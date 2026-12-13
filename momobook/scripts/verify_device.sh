#!/usr/bin/env bash
# Final verification checklist for a provisioned momoBOOK device.

source "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/_common.sh"

require_adb_device

log_info "執行 momoBOOK 整機驗收檢查..."
adb_s shell "
echo '--- Slot & Build Props ---'
echo slot=\$(getprop ro.boot.slot_suffix)
echo build_type=\$(getprop ro.build.type)
echo launcher_pkg=[\$(getprop ro.launcher.package.name)]
echo '--- Root, Magisk & Modules ---'
/debug_ramdisk/su -c 'id; /debug_ramdisk/magisk -v; ls /data/adb/modules; free -m'
echo '--- WebView ---'
dumpsys webviewupdate | grep -E 'Current WebView package|Valid package'
echo '--- Default HOME ---'
cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
echo '--- Disabled Packages ---'
pm list packages -d --user 0
echo '--- Installed 3rd-party Packages ---'
pm list packages -3
"
