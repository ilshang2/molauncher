#!/usr/bin/env bash
# Stage 1: Verify ADB unlock, detect active slot, dump package list,
# boot RAM-only patched SPL Loader in Maskrom, and back up all critical partitions.
#
# Usage:
#   ./momobook/scripts/01_backup_device.sh

source "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/_common.sh"

require_cmd rkdeveloptool
require_cmd shasum
require_cmd python3

SPL_PATCHED="$DOWNLOADS_DIR/rk356x_spl_loader_patched.bin"
[ -s "$SPL_PATCHED" ] || die "找不到 $SPL_PATCHED，請先執行 ./momobook/scripts/00_download_assets.sh"

require_adb_device
detect_slot

TIMESTAMP="$(date +%Y%m%d-%H%M%S)"
BACKUP_DIR="$BACKUPS_DIR/${SERIAL}-${TIMESTAMP}"
mkdir -p "$BACKUP_DIR"

log_info "備份套件清單與裝置資訊至 $BACKUP_DIR"
adb_s shell getprop ro.boot.slot_suffix | tr -d '\r' > "$BACKUP_DIR/slot_suffix.txt"
adb_s shell pm list packages -f > "$BACKUP_DIR/backup_packages_with_paths.txt"
adb_s shell pm list packages > "$BACKUP_DIR/backup_packages.txt"

log_info "重啟至 Rockchip Loader 模式..."
adb_s reboot loader
wait_for_rk_mode "Loader" 30

log_info "切換至 Maskrom 模式並於 RAM 載入修補版 SPL Loader（不寫入 U-Boot）..."
rkdeveloptool reboot-maskrom
wait_for_rk_mode "Maskrom" 30
rkdeveloptool boot "$SPL_PATCHED"
sleep 3

log_info "讀取分區表與備份關鍵分區..."
(
  cd "$BACKUP_DIR"
  rkdeveloptool list-partitions > partitions.txt
  for part in security uboot_a uboot_b waveform trust_a trust_b misc dtbo_a dtbo_b vbmeta_a vbmeta_b boot_a boot_b baseparameter; do
    log_info "讀取分區：$part"
    rkdeveloptool read-partition "$part" "${part}.img"
  done

  verify_android_boot_magic "boot_a.img"
  verify_android_boot_magic "boot_b.img"
  shasum -a 256 *.img > partitions_sha256.txt
)

ln -sfn "$BACKUP_DIR" "$BACKUPS_DIR/latest"
log_info "備份與 ANDROID! 檔頭驗證完成：$BACKUP_DIR"
log_info "重開機回 Android..."
rkdeveloptool reboot
