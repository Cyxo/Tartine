# ADR-0017: Installed whole-app translation cache

- **Status**: Accepted
- **Date**: 2026-12-01

## Context

Translation is the only VM (ADR-0008): `TranslatedLoader` translates each guest
class from DEX to JVM bytecode the first time the app touches it. That keeps
startup cheap for unused code, but every `run`/`gui` pays the same translation
cost again for the classes it does use, and there is no artifact that can be
inspected or reused between processes.

We want a simple installation step: translate the whole APK once, store the
result, and load the stored result on later runs. Installation also needs a
progress signal, because a whole-dex sweep is long enough that a silent CLI or
a frozen-looking GUI would read as a hang.

## Decision

**Framework side — `tartine.fw.InstallationManager`.** It owns the on-disk
layout and the install key, but never loads DEX or emits bytecode, so the
framework module stays independent of `tartine.tx`. One directory per package
lives at `<Tartine root>/installations/<safe-package>/` and holds:

- `classes.jar` — the whole-app translated classes.
- `install.properties` — `apk.sha256`, `translator.version`, class counts and
  an install timestamp.

The install key is the APK file's SHA-256 plus `TranslatorVersion.version()`.
An unseen package, a changed APK or a translator bump invalidates the install;
the framework version is deliberately not part of the key because translation
does not depend on it. Metadata is written through a temp file plus atomic
rename after the JAR is in place, so a crash cannot make a partial JAR look
current. Package names are sanitized to one filesystem-safe segment (`..`,
trailing dots and Windows device names are neutralized).

**Host side — `tartine.tx.Installer`.** It walks every unique class across the
multidex set once, translates with the normal non-strict translator, and
writes entry names as class-file internal names (`android/app/Activity.class`).
Sandbox-refused and untranslatable classes are skipped and counted rather than
failing the install: `TranslatedLoader` still lazily translates those classes
per use, so installation never makes a run less capable than before. The JAR
is written to a temp file in the target directory and moved into place only
after the sweep completes; strict gap mode is forced off and restored.

**Parallel sweep.** `install.threads` requests translation workers (default
4), capped at the available processors and the app's class count; 1 selects
the sequential path. Each worker owns a `ReferenceResolver` because its memo
tables are unsynchronized. Workers only fill per-class result slots: the
caller writes the JAR in the original dex order, and one synchronized
reporter keeps progress updates ordered. The archive's class entries are
therefore independent of scheduling, and worker threads are daemons closed
with the install.

**Loader — `TranslatedLoader` fast path.** The loader accepts an optional
validated JAR. `findClass` reads the cached bytes first and falls back to lazy
DEX translation when the entry is missing or unreadable. The loader is
`AutoCloseable` and closes the JAR it opened; `Main.TxApp.close()` owns the
loader and APK reader lifetime. A failed install or unreadable JAR logs a
warning and launches through the historical lazy path instead of aborting.

**Orchestration — `Main.txLaunch`.** `run` and `gui` check the key before
building the loader and reinstall when needed. `apk`, `dump`, `refs` and
`strict` never use the cache: they are inspection/audit commands, and `strict`
must keep seeing untranslated DEX.

**Progress — `tartine.tx.InstallProgress`.** A small sink (`start`, `update`,
`finish`) with `NONE` for tests. `ConsoleInstallProgress` draws a single-line
carriage-return bar on stderr and only redraws on whole percent steps;
`InstallProgressDialog` is a modeless, always-on-top Swing dialog driven from
the EDT. The config key `install.progress` (default true) and the CLI
`--no-progress` gate both. The console bar additionally disables itself when
no terminal is attached, so scripted runs stay clean without extra flags.

## Consequences

- A first run installs and shows progress; later runs do no per-class
  translation for installed classes. The APK SHA-256 and DEX parse still
  happen every run, and a large app's sweep is still noticeable on first use.
- On the committed Compose fixture (12-processor Windows host, 2026-12-01),
  four workers reduced translation from 39.2s to 18.5s and the whole run
  from 55.7s to 31.5s, with identical class-entry CRCs. Startup, DEX
  parsing, signature verification and JAR I/O remain sequential.
- Skipped classes are usually classes that reference host types the APK does
  not bundle (for example a shrunken Kotlin stdlib). Lazy loading refuses them
  with the same sandbox metadata check, so the cached run behaves identically.
- The cache is not a package manager: no unpack into an app directory, no
  `versionCode` update rule, no cross-process lock. One host JVM runs one
  app, JAR replacement is atomic, and concurrent installs of the same
  package would at worst race to a valid last-writer-wins archive. APK
  signature verification and signer pinning were added by ADR-0018; a
  package database remains an installation design note in
  `architecture.md`.
- Disk usage grows with the number of installed packages (one JAR each); no
  eviction policy yet.
- Translator changes invalidate every install by design: bytecode emitted by
  an older translator must not be reused after a translator fix.
