# Repository Agent Guidelines (`molauncher` / `momoBOOK`)

1. **Read E-Ink Best Practices First**: Before editing any UI screen, dialog, or font styling, read [`docs/EINK_DESIGN.md`](docs/EINK_DESIGN.md):
   - Keep UI text **>= 13sp–14sp** (never use `10sp–12sp` micro copy on 300dpi E-Ink).
   - Use **pure black (`Color.Black`) / near-black (`Color(0xFF1A1A1A)`)** for text (avoid `#444444` / `#555555` halftone gray dithering).
   - Never apply `FontFamily.Serif` or `FontStyle.Italic` to Traditional Chinese strings (`NotoSerifCJK-Regular.ttc` on `momoBOOK` lacks Bold/Italic weights). Reserve `FontFamily.Serif` strictly for pure Latin/numeric newspaper headings.
   - Respect user-selectable `AppFontChoice` (`SYSTEM`, `HUNINN` jf open 粉圓, `IANSUI` 芫荽) provided via `NoLauncherTheme`.
2. **Preserve Theme 1 Compatibility & Real-Device State**:
   - Keep Theme 1 (`classic`, up to 9 favorites with `104.dp` auto-compact height when widget is bound) as the non-destructive default.
   - Never overwrite `/data/mogu/1315464001.png` on a connected `momoBOOK` without explicit user intent, and always restore the device back to the user's active theme after automated screenshot checks.
3. **Color E-Ink (Kaleido 3) Guardrails**:
   - Follow Section 4 of [`docs/EINK_DESIGN.md`](docs/EINK_DESIGN.md): never flash monochrome `momobook/` SPL/boot scripts to other/color devices; keep UI text/borders pure black/white (avoid low-DPI CFA color text); and for Kaleido 3 standby artwork use the R3 luminance recipe (`contrast 1.20`, `brightness 0.985`, `Y-only sharpen 1.8x`, zero shadow lift / zero saturation boost / zero black-level lift).
4. **Verify Before Pushing**:
   - Run `ANDROID_HOME=/opt/homebrew/share/android-commandlinetools ./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug` and check `git status` after edits.
   - For device flashing/unblocking steps, follow the ADB unlock gates in [`README.md`](README.md) and [`momobook/README.md`](momobook/README.md).
