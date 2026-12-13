# 測試方式與限制

## 閱讀桌面自動測試與建置

```sh
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug
```

Windows 使用 `gradlew.bat`。單元測試涵蓋 `AgendaRulesTest` 與 `WeatherRulesTest`（天氣快取有效期、跨日／城市隔離、城市時區、重試節流、無效資料及天氣代碼等）。

## momoBOOK 實機驗證項目

於 **momoBOOK（Moaan EPD108 / `rk3566_eink` / Android 11）** 完成實機驗證後，應透過 [momobook/README.md](../momobook/README.md) 第十節指令確認：

1. `ro.boot.slot_suffix` 與寫回後讀出之 `boot` SHA-256 完全一致。
2. `ro.build.type` 為 `userdebug`，`ro.launcher.package.name` 已清除。
3. `/debug_ramdisk/su -c id` 回傳 `uid=0(root)`，`momo_open_zram`（約 1.5 GiB ZRAM）與 `momo_webview`（Cromite WebView）已載入。
4. 按下 Home 鍵前景為 `local.momobook.dashboard/com.saranomy.nolauncher.DashboardActivity`，`DeskWidget` 可綁定閱讀小工具，天氣與電量／Wi-Fi 狀態正常更新。
