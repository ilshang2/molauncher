# 一般設定與使用說明

若裝置尚未解鎖／開放第三方 APK 安裝（例如全新或原廠狀態的 **momoBOOK**），請先依照 **[momobook/README.md](../momobook/README.md)** 的完整步驟完成進入工程模式（`MMI1 / MMI2`）、Maskrom 備份與 Magisk 模組部署。

以下為已開放系統環境下的桌面安裝與常用設定：

## 安裝與設為預設主畫面

先依根目錄 [README.md](../README.md) 編譯 APK（或於 momoBOOK 改機流程第六節執行）：

```sh
adb devices -l
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell appwidget grantbind --package local.momobook.dashboard --user 0
```

若使用已解除 `ro.launcher.package.name` 劫持的 momoBOOK 環境，可透過 Root 權限直接指定預設桌面：

```sh
adb shell "/debug_ramdisk/su -c 'cmd package set-home-activity local.momobook.dashboard/com.saranomy.nolauncher.DashboardActivity'"
```

一般 Android 裝置亦可至「設定 → 應用程式 → 預設應用程式 → 主畫面」選擇「閱讀桌面」。

## 桌面小工具（`DeskWidget`）

1. 本分支已將上游寫死的靜讀天下小工具改為通用 Android AppWidget 宿主。
2. 於桌面小工具區塊點擊選取已安裝閱讀器提供的桌面小工具（例如 **Readest** 的 `Currently Reading` / `Bookshelf`），系統會自動將封面轉為高對比灰階呈現。
3. 若系統提示無綁定權限，請確認已執行 `adb shell appwidget grantbind --package local.momobook.dashboard --user 0`。

## 天氣、時區與常用 App

- **即時天氣**：點擊右側城市名稱可搜尋並切換城市，使用 Open-Meteo `current` 即時天氣與當日高低溫（快取 30 分鐘）。
- **時區捷徑**：點擊左側「時區顯示 ▾」可直接開啟系統「日期與時間」設定頁。
- **常用 App（最多 6 個）**：可點擊編輯自訂底部快捷鍵，系統會自動過濾已解除安裝的套件不佔名額；於「全部 App」分頁支援搜尋、排序、長按編輯與灰階／原色圖示切換。
