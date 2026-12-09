<#
.SYNOPSIS
  Local dev helper: keeps every running emulator able to reach the backend on localhost.

.DESCRIPTION
  Default: runs `adb reverse` on all connected devices, checks /healthz, and exits.
  -Watch      keep running and re-apply `adb reverse` whenever a device appears or Android Studio
              reinstalls the app (the reverse mapping is lost on redeploy/restart).
  -ResetApp   OPT-IN: clear the app data (account, token) on all devices.
  -ResetDb    OPT-IN: empty the data tables of the LOCAL dev database. Needs MYSQL_PWD set in your
              shell (never stored here). DB user/name via NEARLY_DB_USER / NEARLY_DB_NAME
              (defaults: nearly_dev / nearly_dev).

  Nothing is reset unless you pass -ResetApp / -ResetDb.

.EXAMPLE
  .\scripts\dev-emulators.ps1 -Watch
  .\scripts\dev-emulators.ps1 -ResetApp -ResetDb
#>
[CmdletBinding()]
param(
    [int]$Port = 8085,
    [switch]$Watch,
    [switch]$ResetApp,
    [switch]$ResetDb,
    [string]$Package = 'com.ferdyhape.nearly'
)

$ErrorActionPreference = 'Stop'
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$adb = Join-Path $sdk 'platform-tools\adb.exe'
if (-not (Test-Path $adb)) { throw "adb not found at $adb (set ANDROID_HOME)." }

function Get-Devices {
    & $adb devices | Select-String '^(\S+)\s+device$' | ForEach-Object { $_.Matches[0].Groups[1].Value }
}

function Test-Backend {
    try {
        $code = (Invoke-WebRequest "http://localhost:$Port/healthz" -UseBasicParsing -TimeoutSec 3).StatusCode
        Write-Host "backend :$Port healthz -> $code"
    } catch {
        Write-Warning "backend not reachable on :$Port (start it: cd backend; go run ./cmd/server)"
    }
}

function Set-Reverse([string]$id) {
    $current = (& $adb -s $id reverse --list) -join ' '
    if ($current -notmatch "tcp:$Port\s+tcp:$Port") {
        & $adb -s $id reverse "tcp:$Port" "tcp:$Port" | Out-Null
        Write-Host "[$id] adb reverse tcp:$Port set"
    }
}

if ($ResetDb) {
    if (-not $env:MYSQL_PWD) { throw 'Set $env:MYSQL_PWD first (local dev DB password).' }
    $user = if ($env:NEARLY_DB_USER) { $env:NEARLY_DB_USER } else { 'nearly_dev' }
    $db = if ($env:NEARLY_DB_NAME) { $env:NEARLY_DB_NAME } else { 'nearly_dev' }
    $sql = 'SET FOREIGN_KEY_CHECKS=0; TRUNCATE link_codes; TRUNCATE pair_members; TRUNCATE pairs; TRUNCATE devices; TRUNCATE users; SET FOREIGN_KEY_CHECKS=1;'
    mysql -u $user $db -e $sql
    Write-Host "database '$db' data tables emptied"
}

if ($ResetApp) {
    foreach ($id in Get-Devices) {
        & $adb -s $id shell pm clear $Package | Out-Null
        Write-Host "[$id] app data cleared"
    }
}

Test-Backend
if (-not $Watch) {
    foreach ($id in Get-Devices) { Set-Reverse $id }
    return
}

Write-Host "watching devices (Ctrl+C to stop)..."
while ($true) {
    foreach ($id in Get-Devices) { Set-Reverse $id }
    Start-Sleep -Seconds 3
}
