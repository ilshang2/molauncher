# Changelog

All notable changes to `tbdavid2019/molauncher` will be documented in this file.
本文件以日期記錄專案的重要變更事件（不使用版號）。

## 2026-12-17

### Added
- **待機背景圖庫、`Bing` 每日圖與隨機抓圖擴充（`StandbyGallery.kt`、`momobook/standby_gallery/`、`fetch_standby_gallery.py`、`prepare_eink_standby.py`）**：
  - 將「哆啦A夢夕陽」與「探險活寶夕陽」裁除底部截圖黑條並轉為 `1264 × 1680` 16 階灰階 E-Ink PNG，納入 `momobook/standby_gallery/` 與桌面內建圖庫（`app/src/main/assets/standby/`）。
  - 擴充 `prepare_eink_standby.py` 支援 `--mode photo`（全滿裁切與 Floyd-Steinberg 16 階灰階抖動），並新增 `momobook/scripts/fetch_standby_gallery.py` 支援電腦端抓取 Bing 每日圖、Picsum 隨機圖與一鍵推送至 momoBOOK。
  - 桌面設定新增「待機背景圖庫」介面，支援在裝置端直接抓 **Bing 每日圖**／**隨機圖片** 轉為 `1264×1680` 灰階圖擴充圖庫，並支援 Root 裝置一鍵寫入 `/data/mogu/1315464001.png` 與 `/sdcard/Wallpaper/`（或一般 Android 存至 `Pictures/Wallpaper` 與設定鎖定背景）。
- **`888theme` 多主題首頁架構（`HomeTheme.kt`、`Theme888Dialogs.kt`、`DashboardActivity.kt`）**：
  - 建立可擴充的主題註冊表 `HomeThemeRegistry` 與偏好設定 `HomeThemePrefs`，支援切換 `主題 1`、`主題 2`…`主題 n`。
  - 完整保留原有「主題 1 · 經典閱讀儀表板」（日期氣象、繼續閱讀 AppWidget、6 格常用應用），僅於頂部列新增 `主題` 設定入口。
  - 新增 `Theme888SettingsDialog` 統一管理主題切換、全螢幕開關與各主題常用程式／快捷設定。
- **主題 2 · 預言家日報（`DailyProphetHome.kt`、`DailyProphetIcons.kt`）**：
  - E-Ink 高對比報紙排版：雙層外框與四角裝飾、頂端 `NO. 9¾ · 魔法部特刊` 狀態條（Wi-Fi 與自繪向量電量圖示）、`THE DAILY PROPHET` 報頭與 `預言家日報` 徽章。
  - 魔法時刻區塊：自動依月份顯示季節版本（`SPRING` / `SUMMER` / `AUTUMN` / `WINTER EDITION`）、襯線大時鐘、國曆日期＋框線星期＋英文月日縮寫（點擊直達系統日期設定），以及可點擊切換的閱讀語錄列。
  - 3×3 魔法程式目錄九宮格：支援最多 9 個已安裝 App 或內建捷徑（`全部 App`、`888theme`、`時間設定`），內建 16 款單色線條向量圖示與常見套件副標題對照，亦可切換為原 App 灰階圖示；長按格子可排序與自訂名稱、副標題及圖示。
- **全螢幕沉浸式系統列切換（`Theme.kt`、`DashboardActivity.kt`）**：
  - 新增 `applySystemBarsMode`，支援依主題各自設定是否隱藏上方系統時間列與底部導覽條（主題 2 預設開啟、主題 1 預設關閉；隱藏時從頂端下滑可暫時呼出系統狀態列）。
- **主題 3 · 中華民國辦公日曆 & 政府假日串接（`RocCalendar.kt`、`RocCalendarHome.kt`）**：
  - 串接 `ruyut/TaiwanCalendar` JSON API（並以新北市政府開放資料 OpenAPI `data.ntpc.gov.tw` 作為官方備援），按年份本地快取 30 天，離線亦可讀取完整國定假日、例假日與補班日資料。
  - 在「主題 1 經典首頁」與「主題 2 預言家日報」同步顯示當日休假／補班或下一國定假日倒數。
  - 新增「主題 3 · 中華民國辦公日曆」首頁版面：民國年份月曆格線、休假／補班標註、當月節日摘要、即時氣象面板與底部常用 App 快速啟動列。
- **天氣備援機制與共用網路層（`NetworkUtil.kt`、`Weather.kt`、`WeatherPanel.kt`）**：
  - `WeatherRepository` 維持 `Open-Meteo` 為主，當主服務失敗或逾時時自動切換至 `wttr.in` 備援（含修正 WWO 雨／雨夾雪代碼對應與觀測時間新鮮度檢查），並透過 Activity 層級 `WeatherCoordinator` 避免分鐘跳動或切換主題中斷請求。
  - 新增 `NetworkUtil` 限制 HTTP 總逾時與回應大小上限（1 MiB），並以純 Kotlin `MiniJson` 進行可測性解析。
- **Code Review 穩定性修復（雙輪 `omp` ＋ `opencode` 審查 P0／P1 全數清零）**：
  - 修復應用清單尚未掃描完成時開啟選擇器可能誤刪已存捷徑的問題（載入完成前停用儲存並保留未解析套件）；改以 token 配對重排九宮格；新增 `displayCutout` 與短／窄螢幕響應式捲動保護；確保行事曆與應用掃描採單一最新請求不阻塞主執行緒，並於 Activity 重建時保留對話框與編輯草稿。
  - 修復 `DeskWidget.onCreateView` 可空參數與無效 Widget 容錯、`WeatherRules.shouldFetch` 跨午夜失敗退避邏輯、單調時鐘 + `withTimeout` 可取消 HTTP 傳輸、快取寫入移出取消邊界（僅由擁有權請求原子提交）、未帶觀測時間的氣象改標示「更新」而非「現在」、以及 `onResume` 不中斷進行中的小工具綁定交易。
  - 同步更新 [README.md](README.md)、[docs/SETUP.md](docs/SETUP.md)、[docs/PRIVACY.md](docs/PRIVACY.md) 與 [docs/TESTING.md](docs/TESTING.md)。
- **單元測試（`HomeTheme888Test.kt`、`WeatherRulesTest.kt`、`RocCalendarRulesTest.kt`、`NetworkUtilTest.kt`）**：
  - 補齊主題解析、季節標籤、語錄輪替、9 格初始配置、預設圖示／副標題對應、`wttr.in`／`Open-Meteo` 原始 JSON 解析與跨午夜退避、`TaiwanCalendar`／政府開放資料多頁與補假補班解析，以及 `MiniJson` 邊界溢位測試，通過 `:app:testDebugUnitTest` 與 `:app:assembleDebug` 驗證。

## 2026-12-13

### Added
- **End-to-End Device Provisioning & App Suite Scripts (`momobook/scripts/`)**:
  - Added staged provisioning scripts (`_common.sh`, `00_download_assets.sh`, `01_backup_device.sh`, `02_root_and_modules.sh`, `03_install_apps.sh`, `04_install_microg.sh`, `fix_pairip_installer.sh`, `verify_device.sh`) to automate downloading open-source dependencies (SPL loader + `0xCC` patch, Magisk v30.7, Cromite SystemWebView, Aurora Store App Store, KOReader + `dropboxsync.koplugin`, Readest, EinkBro, and optional microG/Vector/FakeGApps), Maskrom partition backup/verification, Magisk rooting with `overlay.d/momo.rc`, module deployment, building/installing `molauncher` + App Store + full reading app suite, and final device verification.
- **momoBOOK Open-System Modding Kit (`momobook/`)**:
  - Integrated the complete momoBOOK (`Moaan EPD108 / RK3566 / Android 11`) open-system modding manual (`momobook/README.md`), Magisk modules (`momo_open_zram`, `momo_webview`), ADB `su` ramdisk overlay (`momobook/overlay.d/momo.rc`), utility scripts (`patch_rk356x_spl_loader.py`, `patch_microg_installer.py`, `convert_kindle_font.py`, `prepare_eink_standby.py`), upstream reference patches (`momobook/patches/`), and verified device screenshots (`momobook/images/`).
  - Added prominent **For AI / LLM Agents** installation guidance in both `README.md` and `momobook/README.md`, enforcing that LLMs must first guide human users to unlock and enable Developer / ADB permissions (`設定 → 系統重置` -> stay on welcome screen without tapping Start -> tap `右上 → 左下 → 右下` twice for `MMI1 / MMI2` -> verify `adb devices -l` shows `device`) before running any backup or flashing commands.

### Changed
- **Repository Documentation (`README.md`, `docs/SETUP.md`, `docs/PRIVACY.md`, `docs/PUBLICATION.md`, `docs/TESTING.md`)**:
  - Updated root `README.md` and `docs/` to reflect the unified momoBOOK modding + `molauncher` E-Ink dashboard repository structure, generic `DeskWidget` AppWidget host, Open-Meteo current weather, and current build/verification steps.
