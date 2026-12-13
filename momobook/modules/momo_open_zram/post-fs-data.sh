#!/system/bin/sh
# 解除 PackageManagerService 中 MoanFunApi.buildUserVersion() 的安裝限制
resetprop ro.build.type userdebug
# 解除 PhoneWindowManager 強制導回原廠書城桌面，改走 Android 預設主畫面
resetprop -d ro.launcher.package.name
resetprop -d ro.launcher.class.name
