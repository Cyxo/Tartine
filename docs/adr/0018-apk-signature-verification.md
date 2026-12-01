# ADR-0018: APK signature verification and signer pinning at install

- **Status**: Accepted
- **Date**: 2026-12-01

## Context

ADR-0017 added an installed translation cache keyed by the APK's SHA-256 and
the translator version. That key detects *any* APK change, but it says nothing
about who produced the new APK: a same-package update signed by a different
key would be reinstalled and run just like a legitimate update. Android's
install rule is stricter — an update must carry a valid signature and the
signing certificate must match the installed app.

We want the same guarantee for Tartine's installation step without growing a
package manager: verify the APK every time an install happens, remember the
signer on the first install, and require it on every later install. The trust
model stays Wine-like (ADR-0012): this is an authenticity/continuity check,
not a sandbox boundary.

## Decision

**Verification — `tartine.apk.ApkSignature`.** Use the Android build tools'
`apksig` library (`com.android.tools.build:apksig:8.13.2`, Apache-2.0) rather
than a hand-rolled verifier. It checks v1 JAR signatures, the v2/v3 APK
Signing Block and v3.1 rotation blocks, including per-entry/content digests
and cross-scheme signer consistency. The APK is accepted only when
`ApkVerifier.Result.isVerified()` is true. Errors are surfaced through a
checked `ApkSignature.VerificationException`.

**Signer identity — `signer.sha256`.** On a verified install, the host stores
the SHA-256 of each signer certificate's DER encoding in
`install.properties`. The value is lowercase hex, sorted and comma-joined for
multi-signer APKs, so it is stable across runs. `InstallationManager` keeps
owning the metadata; the framework never verifies signatures itself.

**Install/update rule — `Main.ensureInstallation`.** Every first install and
every reinstall (changed APK, changed translator, or missing signer metadata)
verifies the APK before translation. The first install records the digest. A
reinstall with a recorded signer requires an exact match. Installs whose
metadata predates this ADR have no signer digest, so they are stale and
reinstall once to record it. Cache-current runs skip verification because the
APK's SHA-256 is already the cache key.

**Failure semantics.** An unsigned, tampered, malformed or differently signed
APK refuses the launch: it does *not* fall back to lazy translation, because
that would bypass the check. Translation/JAR/metadata failures keep the old
non-fatal behavior (warn and use lazy translation). Resetting the trust
anchor is a deliberate local action: delete the package's directory under
`<Tartine root>/installations/`.

**Rotation.** A v3.1-rotated APK reports its newest signer certificate, and
that is what gets pinned. A later rotation therefore reads as a signer change
until the installation directory is reset; honoring certificate-lineage
rotation is future work, not an implicit bypass.

## Consequences

- Unsigned or differently signed APKs no longer run through `run`/`gui`;
  inspection/audit commands (`apk`, `dump`, `refs`, `strict`) are unaffected
  because they never install.
- One extra full-APK verification pass happens per install, next to the
  existing SHA-256 pass; cached launches pay neither.
- The runtime gains one Google Maven dependency (`apksig`, Java 8 bytecode,
  no transitive dependencies), recorded in `THIRD-PARTY.md`.
- Multi-signer updates are pinned as a set: adding or removing a signer is a
  mismatch. Intentional re-signing requires deleting the install directory.
