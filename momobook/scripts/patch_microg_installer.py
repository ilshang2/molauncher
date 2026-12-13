#!/usr/bin/env python3
"""Patch microG Installer Revived v4.2.0-0 zip for microG GmsCore v0.3.18+."""
import sys
import zipfile


def main() -> int:
    if len(sys.argv) != 3:
        print(f"Usage: {sys.argv[0]} <microG_Installer_Revived.zip> <output.zip>")
        return 1

    src, dst = sys.argv[1], sys.argv[2]
    with zipfile.ZipFile(src, "r") as zin, zipfile.ZipFile(dst, "w", zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            data = zin.read(item.filename)
            if item.filename == "customize.sh":
                txt = data.decode("utf-8")
                txt = txt.replace('MAX_VER="240913008"', 'MAX_VER="999999999"')
                txt = txt.replace('MAX_VERN="0.3.4.240913"', 'MAX_VERN="0.3.x"')
                data = txt.encode("utf-8")
            elif item.filename.endswith("privapp-permissions-org.microG.xml"):
                txt = data.decode("utf-8")
                gms_anchor = '<permission name="android.permission.START_ACTIVITIES_FROM_BACKGROUND" />'
                if gms_anchor not in txt:
                    raise SystemExit(f"Anchor not found in {item.filename}")
                gms_extra = (
                    gms_anchor
                    + '\n        <permission name="android.permission.DUMP" />'
                    + '\n        <permission name="android.permission.INTERACT_ACROSS_USERS" />'
                    + '\n        <permission name="android.permission.INTERACT_ACROSS_PROFILES" />'
                )
                txt = txt.replace(gms_anchor, gms_extra, 1)

                parts = txt.split('package="com.android.vending"')
                if len(parts) != 2:
                    raise SystemExit(f"com.android.vending section not found in {item.filename}")
                vending_anchor = '<permission name="android.permission.INTERACT_ACROSS_USERS" />'
                if vending_anchor not in parts[1]:
                    raise SystemExit(f"Vending anchor not found in {item.filename}")
                parts[1] = parts[1].replace(
                    vending_anchor,
                    vending_anchor + '\n        <permission name="android.permission.INTERACT_ACROSS_PROFILES" />',
                    1,
                )
                txt = 'package="com.android.vending"'.join(parts)
                data = txt.encode("utf-8")
            zout.writestr(item, data)

    print(f"Patched: {dst}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
