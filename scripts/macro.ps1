#!/usr/bin/env pwsh
# GUI macro driver for any APK.
#
#   mise exec -- pwsh -File scripts/macro.ps1 -Apk <apk> -Macro <macro> [-FreshData]
#
# Example:
#   mise exec -- pwsh -File scripts/macro.ps1 `
#       -Apk apks/app-debug-layout-xml.apk `
#       -Macro scripts/macros/app-debug-layout-xml-smoke.macro
#
# Macro DSL (one command per line, '#' comments):
#   wait <seconds>                 sleep
#   waitlog <seconds> <regex>      wait until the GUI log matches <regex>
#   click <x> <y>                  left click, in frame pixels (portrait 480x960 / landscape 960x480)
#   dblclick <x> <y>               two left clicks in quick succession
#   drag <x1> <y1> <x2> <y2> [n]   press at 1, move to 2 in n steps, release
#   key <enter|back|tab|escape|home|end|delete|left|right|up|down>
#   text <characters>              type text (WM_CHAR, no clipboard)
#   shot <name>                    copy the newest dumped frame to -OutDir
#   log <text>                     echo a marker into the driver output
#
# The window is moved to (10,10) and forced top-most before the first step so
# the task bar or a maximised window cannot eat the synthetic input.

param(
    [string]$Apk = "",
    [string]$Macro = "",
    # Optional deep link: activity override plus ACTION_VIEW data URI.
    [string]$Activity = "",
    [string]$Data = "",
    [string]$Profile = "build/ui-profile",
    [string]$Package = "",
    # Permissions pre-granted in the persisted Tartine grant store, so the
    # consent dialog does not interrupt the macro (same as clicking Allow once).
    [string[]]$Grant = @(),
    [string]$Frames = "build/ui-frames",
    [string]$Log = "build/ui.log",
    [string]$OutDir = "build/ui-steps",
    [int]$WindowTimeout = 120,
    [switch]$FreshData,
    [switch]$KeepWindow
)

$ErrorActionPreference = "Stop"
$root = $env:MISE_PROJECT_ROOT
if (-not $root) { $root = Split-Path (Split-Path $PSCommandPath) }
Set-Location $root

if (-not $Apk -or -not $Macro) {
    throw "usage: pwsh -File scripts/macro.ps1 -Apk <apk> -Macro <macro>"
}
if (-not (Test-Path $Apk)) { throw "APK not found: $Apk" }
if (-not (Test-Path $Macro)) { throw "macro not found: $Macro" }
if ($Grant.Count -gt 0 -and -not $Package) {
    throw "-Package is required when -Grant is supplied"
}

Add-Type @"
using System;
using System.Runtime.InteropServices;
public static class UiNative {
    [DllImport("user32.dll", SetLastError=true)]
    public static extern bool SetWindowPos(IntPtr hWnd, IntPtr hWndInsertAfter,
        int X, int Y, int cx, int cy, uint uFlags);
    [DllImport("user32.dll")]
    public static extern bool SetForegroundWindow(IntPtr hWnd);
    [DllImport("user32.dll")]
    public static extern bool ShowWindow(IntPtr hWnd, int nCmdShow);
    [DllImport("user32.dll")]
    public static extern bool SetCursorPos(int X, int Y);
    [DllImport("user32.dll")]
    public static extern void mouse_event(uint dwFlags, uint dx, uint dy,
        uint dwData, UIntPtr dwExtraInfo);
    [DllImport("user32.dll")]
    public static extern void keybd_event(byte bVk, byte bScan, uint dwFlags,
        UIntPtr dwExtraInfo);
    [DllImport("user32.dll")]
    public static extern bool GetClientRect(IntPtr hWnd, out RECT lpRect);
    [DllImport("user32.dll")]
    public static extern bool ClientToScreen(IntPtr hWnd, ref POINT lpPoint);
    [DllImport("user32.dll", CharSet=CharSet.Unicode)]
    public static extern IntPtr SendMessage(IntPtr hWnd, uint Msg,
        IntPtr wParam, IntPtr lParam);
    [DllImport("user32.dll")]
    public static extern bool IsWindow(IntPtr hWnd);
    [StructLayout(LayoutKind.Sequential)]
    public struct RECT { public int Left, Top, Right, Bottom; }
    [StructLayout(LayoutKind.Sequential)]
    public struct POINT { public int X, Y; }
}
"@

$HWND_TOPMOST = [IntPtr]::new(-1)
$SWP_NOSIZE = 0x0001
$SWP_SHOWWINDOW = 0x0040
$SW_RESTORE = 9
$MOUSE_LEFTDOWN = 0x0002
$MOUSE_LEFTUP = 0x0004
$KEYUP = 0x0002
$EXTENDED = 0x0001
# Arrows/Home/End/Delete need the extended-key flag; without it Windows
# reports the numpad equivalents (KP_4, KP_7, ...) to GLFW.
$EXTENDED_KEYS = @('left', 'right', 'up', 'down', 'home', 'end', 'delete', 'insert')
$WM_CLOSE = 0x0010
$WM_CHAR = 0x0102
$VK = @{
    enter = 0x0D; back = 0x08; tab = 0x09; escape = 0x1B
    home = 0x24; end = 0x23; delete = 0x2E; space = 0x20
    left = 0x25; up = 0x26; right = 0x27; down = 0x28
    a = 0x41; c = 0x43; v = 0x56
}
$VK_CTRL = 0x11
$VK_SHIFT = 0x10
$VK_ALT = 0x12

function Resolve-Frame([string]$dir) {
    if (-not (Test-Path $dir)) { return $null }
    Get-ChildItem $dir -Filter 'frame-*.png' -ErrorAction SilentlyContinue |
        Sort-Object Name | Select-Object -Last 1
}

if ($FreshData -and (Test-Path "$Profile/data")) {
    # The previous run's process can still hold the WorkManager SQLite file for
    # a few seconds after its window closes; retry instead of failing the run.
    for ($attempt = 0; $attempt -lt 20; $attempt++) {
        try {
            Remove-Item -Recurse -Force "$Profile/data" -ErrorAction Stop
            break
        } catch {
            if ($attempt -eq 19) { throw }
            Start-Sleep -Milliseconds 500
        }
    }
}
if ($Grant.Count -gt 0) {
    $permDir = Join-Path $Profile "permissions"
    New-Item -ItemType Directory -Force -Path $permDir | Out-Null
    $permFile = Join-Path $permDir "$Package.properties"
    $grants = @{}
    if (Test-Path $permFile) {
        foreach ($line in Get-Content $permFile) {
            if ($line -match '^\s*([^#!][^=]*)=(.*)$') {
                $grants[$Matches[1].Trim()] = $Matches[2].Trim()
            }
        }
    }
    foreach ($permission in $Grant) { $grants[$permission] = "granted" }
    $grants.GetEnumerator() | Sort-Object Name |
        ForEach-Object { "$($_.Name)=$($_.Value)" } |
        Set-Content -Path $permFile -Encoding ascii
    Write-Host "ui: seeded $($Grant.Count) grant(s) in $permFile"
}
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
Get-ChildItem $OutDir -Filter '*.png' -ErrorAction SilentlyContinue |
    Remove-Item -Force
New-Item -ItemType Directory -Force -Path $Frames | Out-Null
# Stale frames from an earlier run would make every shot look identical.
Get-ChildItem $Frames -Filter 'frame-*.png' -ErrorAction SilentlyContinue |
    Remove-Item -Force

# Same launch line as scripts/gui.ps1, but as a child process we own.
$classes = Join-Path $root "build/classes/java/main"
$resources = Join-Path $root "build/resources/main"
$cpFile = Join-Path $root "build/runtime-classpath.txt"
if (-not (Test-Path $classes) -or -not (Test-Path $resources) -or
        -not (Test-Path $cpFile)) {
    throw "Build output missing. Run 'mise run build' first."
}
$sep = [System.IO.Path]::PathSeparator
$jars = (Get-Content $cpFile) -join $sep
$cp = $classes + $sep + $resources + $sep + $jars
New-Item -ItemType Directory -Force -Path $Profile | Out-Null
$env:TARTINE_HOME = (Resolve-Path $Profile).Path
$jvm = @(
    "-Xmx8g"
    "--enable-native-access=ALL-UNNAMED"
    "--add-exports", "java.base/jdk.internal.misc=ALL-UNNAMED"
    "--sun-misc-unsafe-memory-access=allow"
)
$appArgs = @("-cp", $cp, "tartine.Main", "gui", $Apk, "0",
    "--frames-dir", $Frames, "--log-level", "DEBUG")
if ($Activity) { $appArgs += @("--activity", $Activity) }
if ($Data) { $appArgs += @("--data", $Data) }
$proc = Start-Process -FilePath "java" `
    -ArgumentList ($jvm + $appArgs) -PassThru -WindowStyle Hidden `
    -RedirectStandardOutput $Log -RedirectStandardError "$Log.err"
Write-Host "ui: pid $($proc.Id), log $Log, frames $Frames"

$hwnd = [IntPtr]::Zero
$deadline = (Get-Date).AddSeconds($WindowTimeout)
while ((Get-Date) -lt $deadline) {
    $proc.Refresh()
    if ($proc.HasExited) { break }
    $hwnd = $proc.MainWindowHandle
    if ($hwnd -ne [IntPtr]::Zero) { break }
    Start-Sleep -Milliseconds 500
}
if ($hwnd -eq [IntPtr]::Zero) {
    Write-Host "ui: no window after ${WindowTimeout}s (exit=$($proc.HasExited))"
    if (-not $proc.HasExited) { $proc.Kill() }
    if (Test-Path "$Log.err") {
        Get-Content "$Log.err" -Tail 12 | ForEach-Object { Write-Host "  $_" }
    }
    return
} else {
    [void][UiNative]::ShowWindow($hwnd, $SW_RESTORE)
    [void][UiNative]::SetWindowPos($hwnd, $HWND_TOPMOST, 10, 10, 0, 0,
        $SWP_NOSIZE -bor $SWP_SHOWWINDOW)
    [void][UiNative]::SetForegroundWindow($hwnd)
    $rect = New-Object UiNative+RECT
    [void][UiNative]::GetClientRect($hwnd, [ref]$rect)
    $origin = New-Object UiNative+POINT
    [void][UiNative]::ClientToScreen($hwnd, [ref]$origin)
    Write-Host "ui: window $hwnd client $($rect.Right)x$($rect.Bottom) at $($origin.X),$($origin.Y) top-most"
}

function Get-FramePixelScale {
    $rect = New-Object UiNative+RECT
    [void][UiNative]::GetClientRect($hwnd, [ref]$rect)
    # The framebuffer is 480x960 in portrait and 960x480 in landscape.
    $frameWidth = if ($rect.Right -ge $rect.Bottom) { 960.0 } else { 480.0 }
    return $rect.Right / $frameWidth
}

function Invoke-Click([int]$x, [int]$y) {
    $rect = New-Object UiNative+RECT
    [void][UiNative]::GetClientRect($hwnd, [ref]$rect)
    $origin = New-Object UiNative+POINT
    [void][UiNative]::ClientToScreen($hwnd, [ref]$origin)
    # Frame pixels are the framebuffer; scale to the real client area.
    $sx = Get-FramePixelScale
    $sy = $sx
    $px = [int]($origin.X + $x * $sx)
    $py = [int]($origin.Y + $y * $sy)
    Write-Host "ui: client $($rect.Right)x$($rect.Bottom) origin $($origin.X),$($origin.Y) scale $sx,$sy"
    [void][UiNative]::SetForegroundWindow($hwnd)
    [void][UiNative]::SetCursorPos($px, $py)
    Start-Sleep -Milliseconds 120
    [UiNative]::mouse_event($MOUSE_LEFTDOWN, 0, 0, 0, [UIntPtr]::Zero)
    Start-Sleep -Milliseconds 60
    [UiNative]::mouse_event($MOUSE_LEFTUP, 0, 0, 0, [UIntPtr]::Zero)
    Write-Host "ui: click $x,$y -> screen $px,$py"
}

function Invoke-Drag([int]$x1, [int]$y1, [int]$x2, [int]$y2, [int]$steps) {
    $rect = New-Object UiNative+RECT
    [void][UiNative]::GetClientRect($hwnd, [ref]$rect)
    $origin = New-Object UiNative+POINT
    [void][UiNative]::ClientToScreen($hwnd, [ref]$origin)
    $sx = Get-FramePixelScale
    $sy = $sx
    $fromX = [int]($origin.X + $x1 * $sx)
    $fromY = [int]($origin.Y + $y1 * $sy)
    $toX = [int]($origin.X + $x2 * $sx)
    $toY = [int]($origin.Y + $y2 * $sy)
    [void][UiNative]::SetForegroundWindow($hwnd)
    [void][UiNative]::SetCursorPos($fromX, $fromY)
    Start-Sleep -Milliseconds 120
    [UiNative]::mouse_event($MOUSE_LEFTDOWN, 0, 0, 0, [UIntPtr]::Zero)
    Start-Sleep -Milliseconds 80
    for ($i = 1; $i -le $steps; $i++) {
        $px = [int]($fromX + ($toX - $fromX) * $i / $steps)
        $py = [int]($fromY + ($toY - $fromY) * $i / $steps)
        [void][UiNative]::SetCursorPos($px, $py)
        Start-Sleep -Milliseconds 40
    }
    [UiNative]::mouse_event($MOUSE_LEFTUP, 0, 0, 0, [UIntPtr]::Zero)
    Write-Host "ui: drag $x1,$y1 -> $x2,$y2 ($steps steps)"
}

function Invoke-MouseDown([int]$x, [int]$y) {
    $rect = New-Object UiNative+RECT
    [void][UiNative]::GetClientRect($hwnd, [ref]$rect)
    $origin = New-Object UiNative+POINT
    [void][UiNative]::ClientToScreen($hwnd, [ref]$origin)
    [void][UiNative]::SetForegroundWindow($hwnd)
    $scale = Get-FramePixelScale
    [void][UiNative]::SetCursorPos(
        [int]($origin.X + $x * $scale),
        [int]($origin.Y + $y * $scale))
    Start-Sleep -Milliseconds 120
    [UiNative]::mouse_event($MOUSE_LEFTDOWN, 0, 0, 0, [UIntPtr]::Zero)
    Write-Host "ui: down $x,$y"
}

function Invoke-MouseUp() {
    [UiNative]::mouse_event($MOUSE_LEFTUP, 0, 0, 0, [UIntPtr]::Zero)
    Write-Host "ui: up"
}

$step = 0
foreach ($raw in Get-Content $Macro) {
    $line = $raw.Trim()
    if (-not $line -or $line.StartsWith('#')) { continue }
    $parts = $line -split '\s+', 2
    $cmd = $parts[0].ToLowerInvariant()
    $rest = $line.Substring($parts[0].Length).Trim()
    $step += 1
    if ($proc.HasExited) {
        Write-Host "ui: process exited before step $step ($line)"
        if (Test-Path "$Log.err") {
            Get-Content "$Log.err" -Tail 12 | ForEach-Object { Write-Host "  $_" }
        }
        break
    }
    switch ($cmd) {
        'wait' {
            Start-Sleep -Seconds ([double]$rest)
        }
        'waitlog' {
            $pieces = $rest -split '\s+', 2
            $limit = (Get-Date).AddSeconds([double]$pieces[0])
            $pattern = $pieces[1]
            $found = $false
            while ((Get-Date) -lt $limit) {
                $logs = @($Log, "$Log.err") | Where-Object { Test-Path $_ }
                if ($logs -and (Select-String -Path $logs -Pattern $pattern -Quiet)) {
                    $found = $true
                    break
                }
                Start-Sleep -Milliseconds 500
            }
            Write-Host "ui: waitlog '$pattern' -> $found"
            if (-not $found) { Write-Host "ui: TIMEOUT waiting for $pattern" }
        }
        'click' {
            $xy = $rest -split '\s+'
            Invoke-Click ([int]$xy[0]) ([int]$xy[1])
        }
        'down' {
            $xy = $rest -split '\s+'
            Invoke-MouseDown ([int]$xy[0]) ([int]$xy[1])
        }
        'up' {
            Invoke-MouseUp
        }
        'drag' {
            $p = $rest -split '\s+'
            Invoke-Drag ([int]$p[0]) ([int]$p[1]) ([int]$p[2]) ([int]$p[3]) `
                ($(if ($p.Count -ge 5) { [int]$p[4] } else { 20 }))
        }
        'dblclick' {
            $xy = $rest -split '\s+'
            Invoke-Click ([int]$xy[0]) ([int]$xy[1])
            Start-Sleep -Milliseconds 80
            Invoke-Click ([int]$xy[0]) ([int]$xy[1])
        }
        'key' {
            $code = $VK[$rest.ToLowerInvariant()]
            if ($null -eq $code) { throw "unknown key $rest" }
            $flags = if ($EXTENDED_KEYS -contains $rest.ToLowerInvariant()) { $EXTENDED } else { 0 }
            [void][UiNative]::SetForegroundWindow($hwnd)
            [UiNative]::keybd_event([byte]$code, 0, $flags, [UIntPtr]::Zero)
            Start-Sleep -Milliseconds 60
            [UiNative]::keybd_event([byte]$code, 0, ($flags -bor $KEYUP), [UIntPtr]::Zero)
            Write-Host "ui: key $rest"
        }
        'text' {
            [void][UiNative]::SetForegroundWindow($hwnd)
            foreach ($ch in $rest.ToCharArray()) {
                [void][UiNative]::SendMessage($hwnd, $WM_CHAR,
                    [IntPtr][int]$ch, [IntPtr]::Zero)
                Start-Sleep -Milliseconds 25
            }
            Write-Host "ui: text '$rest'"
        }
        'chord' {
            $pieces = $rest -split '\s+'
            $mods = $pieces[0].ToLowerInvariant()
            $keyName = $pieces[1].ToLowerInvariant()
            $code = $VK[$keyName]
            if ($null -eq $code) { throw "unknown key $keyName" }
            $held = @()
            if ($mods -match 'ctrl') { $held += $VK_CTRL }
            if ($mods -match 'shift') { $held += $VK_SHIFT }
            if ($mods -match 'alt') { $held += $VK_ALT }
            [void][UiNative]::SetForegroundWindow($hwnd)
            foreach ($modifier in $held) {
                [UiNative]::keybd_event([byte]$modifier, 0, 0, [UIntPtr]::Zero)
            }
            Start-Sleep -Milliseconds 40
            $flags = if ($EXTENDED_KEYS -contains $keyName) { $EXTENDED } else { 0 }
            [UiNative]::keybd_event([byte]$code, 0, $flags, [UIntPtr]::Zero)
            Start-Sleep -Milliseconds 40
            [UiNative]::keybd_event([byte]$code, 0, ($flags -bor $KEYUP), [UIntPtr]::Zero)
            foreach ($modifier in $held) {
                [UiNative]::keybd_event([byte]$modifier, 0, $KEYUP, [UIntPtr]::Zero)
            }
            Write-Host "ui: chord $mods+$keyName"
        }
        'setclip' {
            Set-Clipboard -Value $rest
            Write-Host "ui: clipboard set to '$rest'"
        }
        'getclip' {
            Write-Host "ui: clipboard is '$(Get-Clipboard)'"
        }
        'shot' {
            $name = $rest
            $previous = $script:lastShotFrame
            $frame = Resolve-Frame $Frames
            # Prefer a frame drawn after the last shot; a click that changes
            # nothing legitimately produces none, so fall back after a short
            # wait instead of hanging.
            $deadline = (Get-Date).AddSeconds(2)
            while ($frame -and $frame.Name -eq $previous -and
                    (Get-Date) -lt $deadline) {
                Start-Sleep -Milliseconds 100
                $frame = Resolve-Frame $Frames
            }
            if ($frame) {
                # The newest frame can still be mid-write; wait until its size
                # stops changing before copying it.
                $last = -1
                for ($i = 0; $i -lt 20; $i++) {
                    $size = (Get-Item $frame.FullName).Length
                    if ($size -gt 0 -and $size -eq $last) { break }
                    $last = $size
                    Start-Sleep -Milliseconds 100
                }
                $script:lastShotFrame = $frame.Name
                $dest = Join-Path $OutDir ("{0:d2}-{1}.png" -f $step, $name)
                Copy-Item $frame.FullName $dest -Force
                Write-Host "ui: shot $name <- $($frame.Name) -> $dest"
            } else {
                Write-Host "ui: shot ${name}: no frame dumped yet"
            }
        }
        'log' {
            Write-Host "ui: $rest"
        }
        default { throw "unknown macro command: $line" }
    }
}

if (-not $KeepWindow -and $hwnd -ne [IntPtr]::Zero -and
        [UiNative]::IsWindow($hwnd)) {
    [void][UiNative]::SendMessage($hwnd, $WM_CLOSE, [IntPtr]::Zero,
        [IntPtr]::Zero)
    $exited = $proc.WaitForExit(20000)
    Write-Host "ui: close wait exited=$exited"
}
if (-not $proc.HasExited -and -not $KeepWindow) {
    $proc.Kill()
}
Write-Host "ui: done (exit=$($proc.HasExited)); steps in $OutDir"
