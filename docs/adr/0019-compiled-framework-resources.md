# ADR-0019: Compiled AOSP framework resource archive and host

- **Status**: Accepted
- **Date**: 2026-12-11

## Context

The framework served only a slice of the AOSP resource surface: a generated
bitmap catalog (`framework-bitmaps/`, ~1,650 ids) plus a hand-ported vector
baseline (three menu icons) and a partial flat-color table. Every other
framework resource an app can reference by id — vector drawables, selectors,
shapes, layer/ripple/animated/adaptive drawables, color resources, and
`values/*` (dimens, bools, integers, arrays, styles/themes) — was absent.
`Resources.getDrawable` on such an `android` id logged "framework drawable
unavailable" and returned null.

The app path already had everything needed to decode compiled resources:
`tartine.apk.ResourceTable` parses a linked `resources.arsc` (values, bags,
ids), `tartine.apk.BinaryXml` decodes compiled AXML into `XmlNode`, and
`AppResourceHost` / `tartine.apk.ResourceHostAdapter` bridge them to the
framework. `fw-tools.FrameworkBitmaps` already ran `aapt2 compile/link` over the
local SDK's `data/res` but discarded everything but PNGs.

## Decision

**Generate and commit a compiled framework resource archive.** The dev-time
generator (`tartine.sdk.FrameworkResources`, the `mise run fw-bitmaps` task,
formerly `FrameworkBitmaps`) now writes, next to the bitmap catalog,
`framework/src/main/resources/tartine/framework-res/framework-res.zip`:

- the linked `resources.arsc`, and
- every non-bitmap compiled `res/` entry (all XML roots plus `res/raw`).

Bitmap entries are omitted deliberately: `framework-bitmaps/` already ships
their bytes, so the archive adds ~5.8 MB instead of duplicating ~14.5 MB. Output
is deterministic (sorted entries, fixed timestamps, stale output removed) and
the bitmap baseline is unchanged byte-for-byte.

**Serve it through a framework resource host.** `ResourceHostAdapter` gained a
small `ResourceSource` seam (`ApkReader` or an in-memory entry map) so the same
adapter can read an APK or the archive. `tartine.apk.FrameworkResourceHost`
loads the archive from the classpath into memory, parses the table, and
implements `AppResourceHost`. Bitmap ids are handed back to `SystemBitmaps` so
PNG bytes and qualifier selection stay in the existing catalog; everything else
(values, XML, colors, arrays, attributes) resolves from the table.

`tartine.fw.AppResources` gained an `installFrameworkHost`/`frameworkHost` seam;
`tartine.Main` installs the host before guest launch. `android.content.res.
Resources` now resolves app host → framework host → bitmap/color baseline for
values, XML, arrays, names, identifier and theme attributes. App resources keep
precedence. Framework drawable inflation that hits an unimplemented XML root is
caught for `android` ids, logged once and degrades to null instead of throwing,
so shipped-but-unported framework drawables never crash an app.

**VectorDrawable fidelity.** Inflation is now a group tree: nested `<group>`
transforms (pivot/scale/rotate/translate), `<clip-path>` clipping, `trimPath*`
via `PathMeasure`, stroke caps/joins/miter, and the root `android:tint`/
`android:tintMode` (SRC_IN default) applied as a draw-time color filter.

## Consequences

- Apps can reference any `android.R.drawable`/`color`/`dimen`/`bool`/`integer`/
  `array`/`style` value; framework vectors, selectors, shapes, layers and
  themed values inflate through the same `Resources`/`Drawable` path as on a
  device. The generated archive is an SDK-free runtime input.
- The archive is ~5.8 MB compressed (~49 MB uncompressed: the framework
  `resources.arsc` dominates, mostly localized strings) loaded into memory once
  per process. It is regenerated only by `mise run fw-bitmaps`, which needs the
  SDK and `aapt2`.
- Qualifier selection for framework XML still follows `ResourceTable`'s
  density/sdk/night rules; locale/`sw`/orientation variants of XML resources are
  not preferred yet (bitmaps already select those). Known-limitation markers
  remain for `<bitmap>` wrappers and unported drawable roots.
- The bitmap catalog and the archive are independent committed outputs of one
  generation run; a runtime without the archive falls back to today's bitmap and
  color baselines (a logged warning, no failure).
- Not covered: framework system fonts (left to the OS renderer), `MediaStore`/
  SAF assets, and any RRO/overlay theming.
