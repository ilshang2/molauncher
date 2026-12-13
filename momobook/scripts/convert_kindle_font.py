#!/usr/bin/env python3
"""Clone a TrueType font while preserving the OpenType `name` table from a reference TTF.

Used for Kindle for Android (`YJ_Core` / `libfontconfigKRF.so`), which matches fonts by
their internal OpenType `name` table (`STBShusong`, `Noto Serif TC`, etc.).

Example (run after converting .otf -> .ttf with `otf2ttf`):
    uvx --from fonttools python convert_kindle_font.py base.ttf ref.ttf out.ttf [--bold]
"""

import sys
from pathlib import Path
from fontTools.ttLib import TTFont


def main() -> int:
    args = sys.argv[1:]
    bold = "--bold" in args
    positional = [a for a in args if a != "--bold"]
    if len(positional) != 3:
        print("Usage: convert_kindle_font.py <base.ttf> <reference.ttf> <output.ttf> [--bold]")
        return 1

    base_ttf, ref_ttf, out_ttf = (Path(p) for p in positional)
    ref = TTFont(ref_ttf)
    out = TTFont(base_ttf)
    out["name"] = ref["name"]
    if bold:
        out["OS/2"].usWeightClass = 700
        out["head"].macStyle |= 1
    out.save(out_ttf)
    print(f"Wrote {out_ttf} (bold={bold})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
