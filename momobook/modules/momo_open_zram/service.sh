#!/system/bin/sh
sleep 2
if [ -e /dev/block/zram0 ]; then
  swapoff /dev/block/zram0 2>/dev/null || true
  echo 1 > /sys/block/zram0/reset 2>/dev/null || true
  if grep -q lz4 /sys/block/zram0/comp_algorithm 2>/dev/null; then
    echo lz4 > /sys/block/zram0/comp_algorithm 2>/dev/null || true
  fi
  # 1.5 GiB ZRAM
  echo 1610612736 > /sys/block/zram0/disksize
  mkswap /dev/block/zram0 >/dev/null 2>&1
  swapon /dev/block/zram0 >/dev/null 2>&1
  sysctl -w vm.swappiness=100 >/dev/null 2>&1 || true
fi
