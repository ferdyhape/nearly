<#
.SYNOPSIS
  Interactive local dev menu for emulator testing (backend + adb reverse + app install + resets).

.DESCRIPTION
  Run it once and leave the window open; press a number to run an action, watch its progress, and
  you are back at the menu. While the menu is idle it keeps `adb reverse` applied to every device
  (the mapping is lost when Android Studio reinstalls the app or an emulator restarts).

  Settings (optional) live in scripts\.env.dev (gitignored; copy scripts\env.dev.example):
    DATABASE_URL   required to start the backend
    MYSQL_PWD      required for the database reset (mysql CLI reads it)
  Nothing is reset unless you choose a reset item and confirm it.

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File "D:\Research\nearly\.worktrees\ferdyhape-urban-broccoli\scripts\dev-emulators.ps1"
#>
[CmdletBinding()]
param(
    [int]$Port = 8085,
    [string]$Package = 'com.ferdyhape.nearly'
)

$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$serverExe = Join-Path $env:TEMP 'nearly-dev-server.exe'
$serverLog = Join-Path $env:TEMP 'nearly-dev-server.log'
$script:backend = $null

$envFile = Join-Path $PSScriptRoot '.env.dev'
if (Test-Path $envFile) {
    Get-Content $envFile | Where-Object { $_ -match '^\s*([A-Za-z_][A-Za-z0-9_]*)=(.*)$' } | ForEach-Object {
        [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2].Trim(), 'Process')
    }
}
if (-not (Test-Path $adb)) { throw "adb not found at $adb (set ANDROID_HOME)." }

function Step([int]$n, [int]$total, [string]$text) { Write-Host "  [$n/$total] $text" -ForegroundColor Cyan }
function Ok([string]$text) { Write-Host "  OK  $text" -ForegroundColor Green }
function Warn([string]$text) { Write-Host "  !!  $text" -ForegroundColor Yellow }

function Get-Devices {
    @(& $adb devices | Select-String '^(\S+)\s+device$' | ForEach-Object { $_.Matches[0].Groups[1].Value })
}

function Test-BackendUp {
    try { (Invoke-WebRequest "http://127.0.0.1:$Port/healthz" -UseBasicParsing -TimeoutSec 1).StatusCode -eq 200 } catch { $false }
}

function Set-Reverse([string]$id, [switch]$Quiet) {
    $current = (& $adb -s $id reverse --list) -join ' '
    if ($current -notmatch "tcp:$Port\s+tcp:$Port") {
        & $adb -s $id reverse "tcp:$Port" "tcp:$Port" | Out-Null
        if (-not $Quiet) { Ok "[$id] adb reverse tcp:$Port set" } else { Write-Host "  (auto) [$id] adb reverse re-applied" -ForegroundColor DarkGray }
    } elseif (-not $Quiet) {
        Ok "[$id] adb reverse already set"
    }
}

function Confirm([string]$question) {
    (Read-Host "  $question (y/N)") -match '^(y|yes)$'
}

function Get-BuildSource {
    $branch = (& git -C $repo rev-parse --abbrev-ref HEAD 2>$null)
    $sha = (& git -C $repo rev-parse --short HEAD 2>$null)
    "$repo ($branch @ $sha)"
}

function Show-Status {
    Write-Host ''
    Write-Host "  Source  : $(Get-BuildSource)"
    $up = Test-BackendUp
    $own = $script:backend -and -not $script:backend.HasExited
    $who = if ($own) { 'started by this menu' } elseif ($up) { 'external process' } else { '' }
    Write-Host ("  Backend :{0,-5} {1} {2}" -f $Port, $(if ($up) { 'RUNNING' } else { 'STOPPED' }), $who) -ForegroundColor $(if ($up) { 'Green' } else { 'Red' })
    $devices = Get-Devices
    if ($devices.Count -eq 0) { Write-Host '  Devices : none connected' -ForegroundColor Red }
    foreach ($id in $devices) {
        $rev = if (((& $adb -s $id reverse --list) -join ' ') -match "tcp:$Port") { 'reverse OK' } else { 'reverse MISSING' }
        $upd = (& $adb -s $id shell dumpsys package $Package | Select-String 'lastUpdateTime=(.*)' | Select-Object -First 1)
        $app = if ($upd) { "app updated $($upd.Matches[0].Groups[1].Value.Trim())" } else { 'app not installed' }
        Write-Host "  Device  : $id  $rev, $app"
    }
    Write-Host ''
}

function Start-Backend {
    $total = 4
    Step 1 $total 'Stopping previous backend (if any)'
    Stop-Backend -Silent
    if (Test-BackendUp) { Warn "Port $Port is already used by another process; stop it first."; return }
    Step 2 $total 'Checking settings'
    if (-not $env:DATABASE_URL) { Warn 'DATABASE_URL missing. Copy scripts\env.dev.example to scripts\.env.dev and fill it in.'; return }
    Step 3 $total 'Building backend (go build)'
    Push-Location (Join-Path $repo 'backend')
    try { & go build -o $serverExe ./cmd/server; if ($LASTEXITCODE -ne 0) { Warn 'go build failed'; return } } finally { Pop-Location }
    Step 4 $total "Starting backend on 127.0.0.1:$Port (log: $serverLog)"
    $env:NEARLY_ADDR = "127.0.0.1:$Port"
    $script:backend = Start-Process $serverExe -PassThru -WindowStyle Hidden -RedirectStandardOutput $serverLog -RedirectStandardError "$serverLog.err"
    for ($i = 0; $i -lt 20 -and -not (Test-BackendUp); $i++) { Start-Sleep -Milliseconds 500 }
    if (Test-BackendUp) { Ok "Backend is up (healthz 200)" } else { Warn 'Backend did not become healthy; see option 9 (log).' }
}

function Stop-Backend([switch]$Silent) {
    if ($script:backend -and -not $script:backend.HasExited) {
        Stop-Process -Id $script:backend.Id
        if (-not $Silent) { Ok 'Backend stopped' }
    } elseif (-not $Silent) {
        Warn 'No backend started by this menu (an external one, if any, is left alone).'
    }
    $script:backend = $null
}

function Fix-Reverse {
    $devices = Get-Devices
    if ($devices.Count -eq 0) { Warn 'No devices connected.'; return }
    $i = 0
    foreach ($id in $devices) { $i++; Step $i $devices.Count "Device $id"; Set-Reverse $id }
}

function Install-App {
    $total = 2
    Step 1 $total "Building and installing the debug app on ALL connected devices (Gradle) from $(Get-BuildSource)"
    $oldJava = $env:JAVA_HOME
    if (-not $env:JAVA_HOME) {
        $jbr = 'C:\Program Files\Android\Android Studio\jbr'
        if (Test-Path $jbr) { $env:JAVA_HOME = $jbr } else { Warn 'Set JAVA_HOME (Android Studio JBR works).'; return }
    }
    Push-Location (Join-Path $repo 'android')
    try {
        & .\gradlew.bat installDebug 2>&1 | ForEach-Object { if ($_ -match 'Installing APK|Installed on|BUILD|FAILED|error:') { Write-Host "      $_" -ForegroundColor DarkGray } }
        if ($LASTEXITCODE -ne 0) { Warn 'installDebug failed'; return }
    } finally { Pop-Location; $env:JAVA_HOME = $oldJava }
    Step 2 $total 'Re-applying adb reverse'
    foreach ($id in Get-Devices) { Set-Reverse $id }
    Ok 'App installed on all devices'
}

function Reset-App {
    $devices = Get-Devices
    if ($devices.Count -eq 0) { Warn 'No devices connected.'; return }
    if (-not (Confirm 'Clear app data (account, token) on ALL devices?')) { Warn 'Cancelled.'; return }
    $i = 0
    foreach ($id in $devices) { $i++; Step $i $devices.Count "Clearing app data on $id"; & $adb -s $id shell pm clear $Package | Out-Null }
    Ok 'App data cleared (open the app again on each device)'
}

function Reset-Db {
    if (-not $env:MYSQL_PWD) { Warn 'MYSQL_PWD missing (set it in scripts\.env.dev).'; return }
    if (-not (Confirm 'EMPTY all data tables of the LOCAL dev database?')) { Warn 'Cancelled.'; return }
    $user = if ($env:NEARLY_DB_USER) { $env:NEARLY_DB_USER } else { 'nearly_dev' }
    $db = if ($env:NEARLY_DB_NAME) { $env:NEARLY_DB_NAME } else { 'nearly_dev' }
    Step 1 1 "Truncating data tables in '$db'"
    mysql -u $user $db -e 'SET FOREIGN_KEY_CHECKS=0; TRUNCATE location_points; TRUNCATE link_codes; TRUNCATE pair_members; TRUNCATE pairs; TRUNCATE devices; TRUNCATE users; SET FOREIGN_KEY_CHECKS=1;'
    if ($LASTEXITCODE -eq 0) { Ok 'Database data emptied' } else { Warn 'mysql failed' }
}

function Reset-All {
    if (-not (Confirm 'Reset DATABASE and app data on ALL devices (full fresh start)?')) { Warn 'Cancelled.'; return }
    if (-not $env:MYSQL_PWD) { Warn 'MYSQL_PWD missing (set it in scripts\.env.dev).'; return }
    $devices = Get-Devices
    Step 1 2 'Emptying database'
    $user = if ($env:NEARLY_DB_USER) { $env:NEARLY_DB_USER } else { 'nearly_dev' }
    $db = if ($env:NEARLY_DB_NAME) { $env:NEARLY_DB_NAME } else { 'nearly_dev' }
    mysql -u $user $db -e 'SET FOREIGN_KEY_CHECKS=0; TRUNCATE location_points; TRUNCATE link_codes; TRUNCATE pair_members; TRUNCATE pairs; TRUNCATE devices; TRUNCATE users; SET FOREIGN_KEY_CHECKS=1;'
    if ($LASTEXITCODE -ne 0) { Warn 'mysql failed'; return }
    Step 2 2 "Clearing app data on $($devices.Count) device(s)"
    foreach ($id in $devices) { & $adb -s $id shell pm clear $Package | Out-Null }
    Ok 'Fresh start: database and apps are empty'
}

function Show-Log {
    foreach ($f in @($serverLog, "$serverLog.err")) {
        if (Test-Path $f) { Write-Host "  --- $f (last 20 lines)" -ForegroundColor DarkGray; Get-Content $f -Tail 20 | ForEach-Object { Write-Host "  $_" } }
    }
    if (-not (Test-Path $serverLog)) { Warn 'No log yet. Start the backend with option 2.' }
}

function Show-Menu {
    Write-Host '  ============ Nearly dev menu ============' -ForegroundColor White
    Write-Host '   1  Status (backend, devices, app build)'
    Write-Host '   2  Start / restart backend'
    Write-Host '   3  Stop backend'
    Write-Host '   4  Fix adb reverse now'
    Write-Host '   5  Build & install app on ALL devices'
    Write-Host '   6  Reset app data (all devices)      [asks to confirm]'
    Write-Host '   7  Reset database                    [asks to confirm]'
    Write-Host '   8  Reset everything (DB + apps)      [asks to confirm]'
    Write-Host '   9  Show backend log'
    Write-Host '   0  Quit (stops the backend this menu started)'
    Write-Host '  adb reverse is re-applied automatically while idle.' -ForegroundColor DarkGray
    Write-Host '  Choose: ' -NoNewline
}

function Wait-Key {
    $tick = 0
    while (-not [Console]::KeyAvailable) {
        Start-Sleep -Milliseconds 250
        if (++$tick % 12 -eq 0) { foreach ($id in Get-Devices) { Set-Reverse $id -Quiet } }
    }
    [Console]::ReadKey($true).KeyChar
}

try {
    Clear-Host
    Show-Status
    while ($true) {
        Show-Menu
        $key = Wait-Key
        Write-Host $key
        Write-Host ''
        try {
            switch ($key) {
                '1' { Show-Status }
                '2' { Start-Backend }
                '3' { Stop-Backend }
                '4' { Fix-Reverse }
                '5' { Install-App }
                '6' { Reset-App }
                '7' { Reset-Db }
                '8' { Reset-All }
                '9' { Show-Log }
                '0' { return }
                default { Warn "Unknown choice '$key'" }
            }
        } catch {
            Warn "Failed: $($_.Exception.Message)"
        }
        Write-Host ''
    }
} finally {
    Stop-Backend -Silent
}
