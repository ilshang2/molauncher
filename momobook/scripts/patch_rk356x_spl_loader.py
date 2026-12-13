#!/usr/bin/env python3
"""Patch Rockchip RK356x SPL loader (RAM-only) to bypass the 32MB 0xCC read cap.

Verified against rk356x_spl_loader_ddr1056_v1.10.111.bin from dl.radxa.com.
Usage:
    python3 patch_rk356x_spl_loader.py <input.bin> <output.bin>
"""

import struct
import sys
from pathlib import Path

# Rockchip CRC32 polynomial 0x04C10DB7 (non-reflected, zero init)
def make_rk_crc32_table() -> list[int]:
    table = []
    for i in range(256):
        c = i << 24
        for _ in range(8):
            c = ((c << 1) ^ 0x04C10DB7) & 0xFFFFFFFF if (c & 0x80000000) else (c << 1) & 0xFFFFFFFF
        table.append(c)
    return table


RK_CRC32_TABLE = make_rk_crc32_table()


def rk_crc32(data: bytes) -> int:
    acc = 0
    for b in data:
        acc = ((acc << 8) ^ RK_CRC32_TABLE[(acc >> 24) ^ b]) & 0xFFFFFFFF
    return acc


PATCHES = [
    # (offset, expected_bytes, replacement_bytes)
    # Two `b.ls` / `b.hs` checks in usbplug jumping to memset(..., 0xcc, ...) -> NOP
    (0x18EE8, bytes.fromhex("02030054"), bytes.fromhex("1f2003d5")),
    (0x18FE4, bytes.fromhex("c2000054"), bytes.fromhex("1f2003d5")),
]


def main() -> int:
    if len(sys.argv) != 3:
        print(f"Usage: {sys.argv[0]} <input_spl_loader.bin> <output_spl_loader.bin>")
        return 1

    in_path = Path(sys.argv[1])
    out_path = Path(sys.argv[2])
    data = bytearray(in_path.read_bytes())

    orig_crc, = struct.unpack("<I", data[-4:])
    calc_crc = rk_crc32(data[:-4])
    if calc_crc != orig_crc:
        raise ValueError(f"CRC mismatch in input file: calc=0x{calc_crc:08x}, file=0x{orig_crc:08x}")

    for offset, expected, replacement in PATCHES:
        actual = bytes(data[offset : offset + 4])
        if actual != expected:
            raise ValueError(
                f"Unexpected bytes at 0x{offset:x}: got {actual.hex()}, expected {expected.hex()} "
                "(only rk356x_spl_loader_ddr1056_v1.10.111.bin is supported)"
            )
        data[offset : offset + 4] = replacement

    new_crc = rk_crc32(data[:-4])
    data[-4:] = struct.pack("<I", new_crc)
    out_path.write_bytes(data)
    print(f"Patched successfully: {out_path} (CRC32 0x{orig_crc:08x} -> 0x{new_crc:08x})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
