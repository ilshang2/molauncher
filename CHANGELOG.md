# Changelog

All notable changes to `tbdavid2019/molauncher` will be documented in this file.
本文件以日期記錄專案的重要變更事件（不使用版號）。

## 2026-12-17

### Added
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
- **單元測試（`HomeTheme888Test.kt`）**：
  - 補齊主題解析、季節標籤、語錄輪替、9 格初始配置與預設圖示／副標題對應測試，並通過 `:app:testDebugUnitTest` 與 `:app:assembleDebug` 驗證。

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
