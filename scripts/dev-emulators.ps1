<#
.SYNOPSIS
  Local dev helper: keeps every running emulator able to reach the backend on localhost.

.DESCRIPTION
  Default: runs `adb reverse` on all connected devices, checks /healthz, and exits.
  -Watch      keep running: starts the backend (if none is up) and re-applies `adb reverse` whenever a
              device appears or Android Studio reinstalls the app. Ctrl+C stops both. Needs
              scripts\.env.dev (gitignored; copy scripts\env.dev.example) with DATABASE_URL.
  -Install    build and install the debug app on ALL connected devices (so none keeps an old build).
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
    [switch]$Install,
    [string]$Package = 'com.ferdyhape.nearly'
)

$ErrorActionPreference = 'Stop'

# Optional local settings (gitignored): scripts\.env.dev with KEY=VALUE lines.
$envFile = Join-Path $PSScriptRoot '.env.dev'
if (Test-Path $envFile) {
    Get-Content $envFile | Where-Object { $_ -match '^\s*([A-Za-z_][A-Za-z0-9_]*)=(.*)$' } | ForEach-Object {
        [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2].Trim(), 'Process')
    }
}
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

if ($Install) {
    if (-not $env:JAVA_HOME) {
        $jbr = 'C:\Program Files\Android\Android Studio\jbr'
        if (Test-Path $jbr) { $env:JAVA_HOME = $jbr } else { throw 'Set JAVA_HOME (Android Studio JBR works).' }
    }
    Push-Location (Join-Path $PSScriptRoot '..\android')
    try { & .\gradlew.bat installDebug; if ($LASTEXITCODE -ne 0) { throw 'installDebug failed' } } finally { Pop-Location }
    Write-Host 'debug app installed on all connected devices'
}

if ($ResetApp) {
    foreach ($id in Get-Devices) {
        & $adb -s $id shell pm clear $Package | Out-Null
        Write-Host "[$id] app data cleared"
    }
}

function Test-BackendUp {
    try { (Invoke-WebRequest "http://localhost:$Port/healthz" -UseBasicParsing -TimeoutSec 2).StatusCode -eq 200 } catch { $false }
}

if (-not $Watch) {
    Test-Backend
    foreach ($id in Get-Devices) { Set-Reverse $id }
    return
}

# -Watch: also run the backend (built to TEMP, bound to 127.0.0.1 so no firewall prompt) unless one is up.
$backend = $null
if (Test-BackendUp) {
    Write-Host "backend already running on :$Port (not starting another)"
} else {
    if (-not $env:DATABASE_URL) { throw 'DATABASE_URL missing. Copy scripts\env.dev.example to scripts\.env.dev and fill it in.' }
    $exe = Join-Path $env:TEMP 'nearly-dev-server.exe'
    Push-Location (Join-Path $PSScriptRoot '..\backend')
    try { & go build -o $exe ./cmd/server; if ($LASTEXITCODE -ne 0) { throw 'go build failed' } } finally { Pop-Location }
    $env:NEARLY_ADDR = "127.0.0.1:$Port"
    $backend = Start-Process $exe -PassThru -NoNewWindow
    for ($i = 0; $i -lt 20 -and -not (Test-BackendUp); $i++) { Start-Sleep -Milliseconds 500 }
    if (-not (Test-BackendUp)) { Write-Warning 'backend started but /healthz is not 200 yet' }
}

Write-Host "watching devices (Ctrl+C to stop)..."
try {
    while ($true) {
        foreach ($id in Get-Devices) { Set-Reverse $id }
        if ($backend -and $backend.HasExited) { Write-Warning "backend exited (code $($backend.ExitCode))"; $backend = $null }
        Start-Sleep -Seconds 3
    }
} finally {
    if ($backend -and -not $backend.HasExited) { Stop-Process -Id $backend.Id; Write-Host 'backend stopped' }
}
