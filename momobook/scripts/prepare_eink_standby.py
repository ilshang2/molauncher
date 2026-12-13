#!/usr/bin/env python3
"""Convert a calendar or portrait image into a 1264x1680 E-Ink optimized standby PNG.

Designed for momoBOOK (Moaan EPD108, 1264x1680 16-level grayscale E-Ink).
Lightens bright pastel/pink holiday shading (such as DGPA calendar cells) so
small black text remains crisp on E-Ink, while darkening ink strokes.
"""

from __future__ import annotations

import argparse
from pathlib import Path
from PIL import Image, ImageChops, ImageOps


TARGET_SIZE = (1264, 1680)


def trim_uniform_margin(img: Image.Image, tolerance: int = 12) -> Image.Image:
    """Trim uniform near-white outer margin before scaling so content fills the panel."""
    rgb = img.convert("RGB")
    bg = Image.new("RGB", rgb.size, (255, 255, 255))
    diff = ImageChops.difference(rgb, bg)
    # Threshold faint JPEG compression noise near white border
    mask = diff.convert("L").point(lambda p: 255 if p > tolerance else 0)
    bbox = mask.getbbox()
    return rgb.crop(bbox) if bbox else rgb


def eink_tone_map(img: Image.Image, holiday_gray: int = 234) -> Image.Image:
    """Map colored pastel cells to light gray and sharpen black ink for 16-gray E-Ink."""
    rgb = img.convert("RGB")
    pixels = rgb.load()
    w, h = rgb.size
    out = Image.new("L", (w, h), 255)
    out_px = out.load()

    for y in range(h):
        for x in range(w):
            r, g, b = pixels[x, y]
            mx = max(r, g, b)
            mn = min(r, g, b)
            chroma = mx - mn
            lum = (299 * r + 587 * g + 114 * b) // 1000

            if mn < 95:
                # Crisp dark text and grid borders (preserve mild anti-aliasing)
                val = max(0, min(255, int(lum * 0.72)))
            elif chroma > 35 and mx > 180 and mn > 105:
                # Colored highlight cell (e.g. DGPA pink holiday shading) -> light E-Ink tint
                val = holiday_gray
            elif lum > 242:
                val = 255
            else:
                val = lum
            out_px[x, y] = val

    return out


def convert_to_standby(
    src: Path,
    dst: Path,
    size: tuple[int, int] = TARGET_SIZE,
    margin: int = 28,
    holiday_gray: int = 234,
) -> None:
    with Image.open(src) as raw:
        img = ImageOps.exif_transpose(raw)
        trimmed = trim_uniform_margin(img)
        toned = eink_tone_map(trimmed, holiday_gray=holiday_gray)

    inner_w = max(1, size[0] - margin * 2)
    inner_h = max(1, size[1] - margin * 2)
    fitted = ImageOps.contain(toned, (inner_w, inner_h), method=Image.Resampling.LANCZOS)

    canvas = Image.new("RGBA", size, (255, 255, 255, 255))
    paste_x = (size[0] - fitted.width) // 2
    paste_y = (size[1] - fitted.height) // 2
    canvas.paste(fitted.convert("RGBA"), (paste_x, paste_y))

    dst.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(dst, format="PNG", optimize=True)


def main() -> None:
    parser = argparse.ArgumentParser(
        description="Convert an image to a 1264x1680 E-Ink standby PNG for momoBOOK."
    )
    parser.add_argument("input", type=Path, help="Input image path (JPG/PNG)")
    parser.add_argument("output", type=Path, help="Output PNG path")
    parser.add_argument(
        "--margin",
        type=int,
        default=28,
        help="White outer margin in pixels on 1264x1680 canvas (default: 28)",
    )
    parser.add_argument(
        "--holiday-gray",
        type=int,
        default=234,
        help="Grayscale level (0-255) for colored holiday cells (default: 234)",
    )
    args = parser.parse_args()
    convert_to_standby(
        args.input, args.output, margin=args.margin, holiday_gray=args.holiday_gray
    )


if __name__ == "__main__":
    main()
