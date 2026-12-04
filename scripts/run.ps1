#!/usr/bin/env pwsh
# Translated headless probe: run launcher onCreate as translated bytecode until the first gap.
# Direct runs need build output + tools on PATH; prefer `mise run run`.
$ErrorActionPreference = "Stop"
$root = $env:MISE_PROJECT_ROOT
if (-not $root) { $root = Split-Path (Split-Path $PSCommandPath) }
$classes = Join-Path $root "build/classes/java/main"
$cpFile = Join-Path $root "build/runtime-classpath.txt"
if (-not (Test-Path $classes) -or -not (Test-Path $cpFile)) {
    throw "Build output missing. Run 'mise run build' first."
}
foreach ($entry in Get-Content $cpFile) {
    if ($entry -and -not (Test-Path -LiteralPath $entry -PathType Leaf)) {
        throw "Classpath entry missing: $entry. Run 'mise run build' first."
    }
}
$sep = [System.IO.Path]::PathSeparator
$jars = (Get-Content $cpFile) -join $sep
$target = $env:usage_apk
if (-not $target -and $args.Count -gt 0) { $target = $args[0] }
if (-not $target) { $target = "apks/app-debug.apk" }
# JVM flags (mise-pinned JDK, needs >= 23 for the last one): grant LWJGL native
# access (JEP 472); steer LWJGL to its jdk.internal.misc memory backend instead
# of the deprecated sun.misc.Unsafe legacy default on JDK 25+ (LWJGL
# Configuration.MEMORY_BACKEND); let LWJGL's sun.misc.Unsafe
# allocateInstance failover run without JEP 498 terminal-deprecation warnings.
# Whole-app installs translate every dex class in one JVM, so a large APK
# needs a big heap; TARTINE_HEAP overrides the default (e.g. "4g" or "12g").
$heap = $env:TARTINE_HEAP
if (-not $heap) { $heap = "8g" }
$jvm = @(
    "-Xmx$heap"
    "--enable-native-access=ALL-UNNAMED"
    "--add-exports", "java.base/jdk.internal.misc=ALL-UNNAMED"
    "--sun-misc-unsafe-memory-access=allow"
)
$activity = $env:usage_activity
$extra = @()
if ($activity) { $extra = @("--activity", $activity) }
& java @jvm -cp ($classes + $sep + $jars) tartine.Main run $target @extra
