#!/usr/bin/env bash
# Shared helper functions for momoBOOK provisioning scripts.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
MOMO_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
REPO_ROOT="$(cd "$MOMO_DIR/.." && pwd)"
DOWNLOADS_DIR="${MOMO_DOWNLOADS_DIR:-$REPO_ROOT/downloads}"
BACKUPS_DIR="${MOMO_BACKUPS_DIR:-$REPO_ROOT/backups}"

log_info() { printf '[INFO] %s\n' "$*"; }
log_warn() { printf '[WARN] %s\n' "$*" >&2; }
log_err()  { printf '[ERR ] %s\n' "$*" >&2; }

die() {
  log_err "$*"
  exit 1
}

require_cmd() {
  local cmd="$1"
  command -v "$cmd" >/dev/null 2>&1 || die "找不到指令 '$cmd'，請先依 momobook/README.md 安裝 macOS 工具。"
}

print_unlock_instructions() {
  cat >&2 <<'EOF'

======================================================================
尚未偵測到已授權的 momoBOOK ADB 裝置！
請先教導／引導人類在實機完成「解鎖並開啟開發者／ADB 權限」：

  1. 提醒備份：系統重置會清除機內所有書檔與設定，先確認無未備份檔案。
  2. 在 momoBOOK 開啟「設定 → 系統重置」。
  3. 重開機停在歡迎畫面時，【絕對不要點「開始」】。
  4. 依序點擊螢幕角落：「右上 → 左下 → 右下」，再重複一次（共兩次）
     進入工程模式（MMI1 / MMI2）。
  5. 插上支援資料傳輸的 USB 線，若螢幕彈出「允許 USB 偵錯」請點選允許。

完成後再重新執行，或確認 `adb devices -l` 顯示狀態為 `device`。
======================================================================
EOF
}

require_adb_device() {
  require_cmd adb
  local devices
  devices="$(adb devices | awk 'NR>1 && $2=="device" {print $1}')"

  if [ -n "${ADB_SERIAL:-}" ]; then
    if ! printf '%s\n' "$devices" | grep -qx "$ADB_SERIAL"; then
      print_unlock_instructions
      die "指定的 ADB_SERIAL=$ADB_SERIAL 目前未連線或未授權。"
    fi
    SERIAL="$ADB_SERIAL"
  else
    local count
    count="$(printf '%s\n' "$devices" | sed '/^$/d' | wc -l | tr -d ' ')"
    if [ "$count" -eq 0 ]; then
      print_unlock_instructions
      die "目前沒有任何狀態為 device 的 ADB 裝置。"
    elif [ "$count" -gt 1 ]; then
      adb devices -l >&2
      die "偵測到多台 ADB 裝置，請先設定環境變數 export ADB_SERIAL=<序號> 再執行。"
    fi
    SERIAL="$(printf '%s\n' "$devices" | head -n1)"
  fi

  export SERIAL
  log_info "已連線裝置 SERIAL=$SERIAL"
}

adb_s() {
  adb -s "$SERIAL" "$@"
}

detect_slot() {
  SLOT="$(adb_s shell getprop ro.boot.slot_suffix | tr -d '\r\n')"
  if [ "$SLOT" != "_a" ] && [ "$SLOT" != "_b" ]; then
    die "無法識別的開機槽位 ro.boot.slot_suffix='$SLOT'（預期為 _a 或 _b）"
  fi
  export SLOT
  export BOOT_PART="boot${SLOT}"
  log_info "當前開機槽位 SLOT=$SLOT（目標分區 $BOOT_PART）"
}

wait_for_rk_mode() {
  local expected="$1"
  local timeout="${2:-30}"
  local elapsed=0
  while [ "$elapsed" -lt "$timeout" ]; do
    if rkdeveloptool list 2>/dev/null | grep -qi "$expected"; then
      log_info "rkdeveloptool 已偵測到 $expected 模式"
      return 0
    fi
    sleep 1
    elapsed=$((elapsed + 1))
  done
  log_err "等待 $expected 模式逾時（${timeout}s）。若裝置卡在 Loader 無回應，請長按實體電源鍵 15～20 秒強制重啟後重試。"
  return 1
}

github_release_asset_url() {
  local repo="$1"
  local tag="${2:-latest}"
  local pattern="$3"
  local exclude="${4:-}"
  local api_url
  if [ "$tag" = "latest" ]; then
    api_url="https://api.github.com/repos/${repo}/releases/latest"
  else
    api_url="https://api.github.com/repos/${repo}/releases/tags/${tag}"
  fi

  curl -fsSL "$api_url" | python3 -c '
import json, re, sys
pattern = sys.argv[1]
exclude = sys.argv[2]
data = json.load(sys.stdin)
for asset in data.get("assets", []):
    name = asset.get("name", "")
    if re.search(pattern, name) and (not exclude or not re.search(exclude, name)):
        print(asset["browser_download_url"])
        sys.exit(0)
sys.exit(1)
' "$pattern" "$exclude"
}

download_file() {
  local url="$1"
  local dest="$2"
  mkdir -p "$(dirname "$dest")"
  if [ -s "$dest" ]; then
    log_info "已存在（跳過下載）：$dest"
    return 0
  fi
  log_info "下載 $url -> $dest"
  curl -fL --retry 3 --retry-delay 2 -o "${dest}.part" "$url"
  mv "${dest}.part" "$dest"
}

verify_android_boot_magic() {
  local img="$1"
  [ -s "$img" ] || die "找不到 boot 映像檔：$img"
  local magic
  magic="$(python3 -c 'import sys; f=open(sys.argv[1],"rb"); print(f.read(8).decode("latin1"))' "$img")"
  if [ "$magic" != "ANDROID!" ]; then
    die "檔案 $img 檔頭不是 ANDROID!（實際為 '$magic'），可能未解除 32MB 0xCC 遮蔽，禁止繼續！"
  fi
}
