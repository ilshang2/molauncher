# Changelog

All notable changes to `tbdavid2019/molauncher` will be documented in this file.

## [Unreleased] - 2026-12-13

### Added
- **End-to-End Device Provisioning & App Suite Scripts (`momobook/scripts/`)**:
  - Added staged provisioning scripts (`_common.sh`, `00_download_assets.sh`, `01_backup_device.sh`, `02_root_and_modules.sh`, `03_install_apps.sh`, `04_install_microg.sh`, `fix_pairip_installer.sh`, `verify_device.sh`) to automate downloading open-source dependencies (SPL loader + `0xCC` patch, Magisk v30.7, Cromite SystemWebView, Aurora Store App Store, KOReader + `dropboxsync.koplugin`, Readest, EinkBro, and optional microG/Vector/FakeGApps), Maskrom partition backup/verification, Magisk rooting with `overlay.d/momo.rc`, module deployment, building/installing `molauncher` + App Store + full reading app suite, and final device verification.
- **momoBOOK Open-System Modding Kit (`momobook/`)**:
  - Integrated the complete momoBOOK (`Moaan EPD108 / RK3566 / Android 11`) open-system modding manual (`momobook/README.md`), Magisk modules (`momo_open_zram`, `momo_webview`), ADB `su` ramdisk overlay (`momobook/overlay.d/momo.rc`), utility scripts (`patch_rk356x_spl_loader.py`, `patch_microg_installer.py`, `convert_kindle_font.py`, `prepare_eink_standby.py`), upstream reference patches (`momobook/patches/`), and verified device screenshots (`momobook/images/`).
  - Added prominent **For AI / LLM Agents** installation guidance in both `README.md` and `momobook/README.md`, enforcing that LLMs must first guide human users to unlock and enable Developer / ADB permissions (`設定 → 系統重置` -> stay on welcome screen without tapping Start -> tap `右上 → 左下 → 右下` twice for `MMI1 / MMI2` -> verify `adb devices -l` shows `device`) before running any backup or flashing commands.

### Changed
- **Repository Documentation (`README.md`, `docs/SETUP.md`, `docs/PRIVACY.md`, `docs/PUBLICATION.md`, `docs/TESTING.md`)**:
  - Updated root `README.md` and `docs/` to reflect the unified momoBOOK modding + `molauncher` E-Ink dashboard repository structure, generic `DeskWidget` AppWidget host, Open-Meteo current weather, and current build/verification steps.
