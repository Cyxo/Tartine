# ADR-0020: Typeface families and bundled font resources

- **Status**: Accepted
- **Date**: 2026-12-12

## Context

`android.graphics.Typeface` was a stub: `DEFAULT`/`SANS_SERIF`/`SERIF`/
`MONOSPACE` all shared one instance, `Typeface.create(String, int)` ignored the
family, and `createFromAsset`/`createFromFile` returned the default. `Paint`
then drew every text run with the host's first installed "desktop" family
(Segoe UI on Windows). Two consequences surfaced:

- An app's bundled `res/font` and asset faces never rendered — a desktop
  substitute was used instead.
- Android's default sans is Roboto; substituting an arbitrary desktop face
  changed vertical metrics (Segoe UI ascent −19 vs Roboto −21 at 20 px), so
  centered text (for example a Material button label) sat a few pixels high.

## Decision

**Carry real typeface state and resolve it through the seam.**

- `GfxBackend` gained `createTypeface(familyName, style, fallbackFamilies)` and
  `typefaceFromData(byte[])`. The Skija backend maps Android generic names
  (`sans-serif`, `-thin/-light/-medium/-semibold/-black`, `-condensed`, `serif`,
  `monospace`) to a weight/style/slant, matches an installed family, and falls
  back to the bundled Roboto face. `typefaceFromData` loads app font bytes.
- `Typeface` stores family, style bits, weight and optional font bytes, parses
  `/sans-serif-*` weight suffixes, and lazily resolves a `GfxTypeface` per
  backend (invalidated when the preferred-family config changes). It implements
  `create(String,int)`, `create(Typeface,style|weight,italic)`,
  `createFromAsset`, `createFromFile`, `createFromResources`, and a
  `Typeface.Builder` (asset/file/path/ByteBuffer).
- `Resources.getFont(int)` reads a `res/font` file resource through the
  installed `AppResourceHost` and builds a typeface from its bytes, so
  `ResourcesCompat`/Compose resource fonts render the app's own face.
- `Paint` uses the paint's own `Typeface` (falling back to `DEFAULT`) instead of
  one global default, so an app's explicit face is honored.
- **Default face:** the generic/default face uses the bundled Roboto unless the
  host explicitly configures `font.families` (or `TARTINE_FONT_FAMILIES`). Roboto
  is Android's face, so unconfigured text keeps device-identical metrics;
  configuring the key still selects desktop families.

## Consequences

- An app that ships a `res/font`/asset face renders it; generic text matches
  Android's Roboto metrics, so vertical centering (a Material button label, a
  two-line caption) behaves like a device.
- Emoji fidelity is unchanged: Skija's fallback shaper still resolves emoji
  clusters through the host font manager, independent of the primary face.
- The host-config default changes: `font.families` is now an explicit override
  of the default face (previously its built-in list silently chose Segoe UI on
  Windows). The bundled Roboto is the unconfigured baseline.
- Not covered: variable-font axes and TTC indices (`Builder.setFontVariationSettings`/
  `setTtcIndex` are accepted but ignored), a full fallback chain per glyph
  (font-family fallback lists are not modeled), and `FileDescriptor`-backed
  font sources.
