# UI macros

`scripts/macro.ps1` drives a Tartine GUI window from a simple line-oriented
macro file. Run it after `mise run build`:

```powershell
mise exec -- pwsh -File scripts/macro.ps1 `
  -Apk apks/app-debug-layout-xml.apk `
  -Macro scripts/macros/app-debug-layout-xml-smoke.macro
```

The driver sets `TARTINE_HOME` to `build/ui-profile` by default, writes the
GUI log to `build/ui.log`, frames to `build/ui-frames`, and screenshots to
`build/ui-steps`. Use `-Activity`, `-Data`, `-Package`/`-Grant`, `-Profile`,
`-FreshData`, or `-KeepWindow` as needed.

Macro commands and coordinates are documented at the top of
`scripts/macro.ps1`. Coordinates are framebuffer pixels: 480x960 in portrait
and 960x480 in landscape.
