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
    $dirty = @(& git -C $repo status --porcelain 2>$null).Count
    $state = if ($dirty -gt 0) { "working tree + $dirty uncommitted file(s)" } else { 'working tree, clean' }
    "$repo ($branch @ $sha, $state)"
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
    # Gradle compiles the files on disk, so uncommitted edits are included; the commit is only a label.
    Step 1 $total "Building the CURRENT code (uncommitted edits included) and installing on ALL devices: $(Get-BuildSource)"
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
    Install-App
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
    mysql -u $user $db -e 'SET FOREIGN_KEY_CHECKS=0; TRUNCATE inbox; TRUNCATE places; TRUNCATE location_points; TRUNCATE link_codes; TRUNCATE pair_members; TRUNCATE pairs; TRUNCATE devices; TRUNCATE users; SET FOREIGN_KEY_CHECKS=1;'
    if ($LASTEXITCODE -eq 0) { Ok 'Database data emptied' } else { Warn 'mysql failed' }
}

function Reset-All {
    if (-not (Confirm 'Reset DATABASE and app data on ALL devices (full fresh start)?')) { Warn 'Cancelled.'; return }
    if (-not $env:MYSQL_PWD) { Warn 'MYSQL_PWD missing (set it in scripts\.env.dev).'; return }
    $devices = Get-Devices
    Step 1 2 'Emptying database'
    $user = if ($env:NEARLY_DB_USER) { $env:NEARLY_DB_USER } else { 'nearly_dev' }
    $db = if ($env:NEARLY_DB_NAME) { $env:NEARLY_DB_NAME } else { 'nearly_dev' }
    mysql -u $user $db -e 'SET FOREIGN_KEY_CHECKS=0; TRUNCATE inbox; TRUNCATE places; TRUNCATE location_points; TRUNCATE link_codes; TRUNCATE pair_members; TRUNCATE pairs; TRUNCATE devices; TRUNCATE users; SET FOREIGN_KEY_CHECKS=1;'
    if ($LASTEXITCODE -ne 0) { Warn 'mysql failed'; return }
    Install-App
    Step 2 2 "Clearing app data on $($devices.Count) device(s)"
    foreach ($id in $devices) { & $adb -s $id shell pm clear $Package | Out-Null }
    Ok 'Fresh start: database and apps are empty'
}

function Set-RandomLocation {
    $devices = Get-Devices
    if ($devices.Count -eq 0) { Warn 'No devices connected.'; return }
    # Real Indonesian cities with a small jitter, so every point lands on land.
    $cities = @(
        'Jakarta|-6.2088|106.8456', 'Bandung|-6.9175|107.6191', 'Semarang|-6.9667|110.4167',
        'Yogyakarta|-7.7956|110.3695', 'Surabaya|-7.2575|112.7521', 'Denpasar|-8.6500|115.2167',
        'Medan|3.5952|98.6722', 'Palembang|-2.9761|104.7754', 'Makassar|-5.1477|119.4327',
        'Balikpapan|-1.2379|116.8529', 'Pontianak|-0.0263|109.3425', 'Manado|1.4748|124.8421'
    )
    $inv = [Globalization.CultureInfo]::InvariantCulture
    $i = 0
    foreach ($id in $devices) {
        $i++
        $c = ($cities | Get-Random).Split('|')
        $lat = [math]::Round([double]::Parse($c[1], $inv) + (Get-Random -Minimum -200 -Maximum 200) / 10000.0, 5)
        $lng = [math]::Round([double]::Parse($c[2], $inv) + (Get-Random -Minimum -200 -Maximum 200) / 10000.0, 5)
        Step $i $devices.Count "[$id] $($c[0])"
        $loc = [string]::Format($inv, '{0},{1}', $lat, $lng)
        & $adb -s $id shell cmd location providers add-test-provider network 2>&1 | Out-Null
        & $adb -s $id shell cmd location providers set-test-provider-enabled network true | Out-Null
        & $adb -s $id shell cmd location providers set-test-provider-location network --location $loc --accuracy 10 | Out-Null
        & $adb -s $id shell am force-stop com.google.android.gms | Out-Null
        & $adb -s $id shell am broadcast -n "$Package/.debug.SyncNowReceiver" | Out-Null
    }
    Ok 'Locations refreshed and a send was triggered (reopen the map, or tap Refresh)'
}

# ---------- scenarios (seed the partner's data straight into the dev database) ----------
$script:subjectIdx = 1   # 0 = first member in the pair, 1 = second. The OTHER member is the viewer.

function Invoke-Sql([string]$sql) {
    $user = if ($env:NEARLY_DB_USER) { $env:NEARLY_DB_USER } else { 'nearly_dev' }
    $db = if ($env:NEARLY_DB_NAME) { $env:NEARLY_DB_NAME } else { 'nearly_dev' }
    $out = mysql -u $user $db -N -B -e $sql
    if ($LASTEXITCODE -ne 0) { throw 'mysql failed' }
    $out
}

function Get-Scenario {
    if (-not $env:MYSQL_PWD) { throw 'MYSQL_PWD missing (set it in scripts\.env.dev).' }
    $rows = @(Invoke-Sql "SELECT pm.pair_id, pm.user_id FROM pair_members pm JOIN pairs p ON p.id = pm.pair_id WHERE p.unlinked_at IS NULL AND pm.pair_id = (SELECT pair_id FROM pair_members ORDER BY joined_at DESC LIMIT 1) ORDER BY pm.joined_at, pm.user_id")
    if ($rows.Count -lt 2) { throw 'No linked pair yet. Pair the two devices first.' }
    $a = $rows[0].Split("`t"); $b = $rows[1].Split("`t")
    $subject = if ($script:subjectIdx -eq 0) { $a } else { $b }
    $viewer = if ($script:subjectIdx -eq 0) { $b } else { $a }
    [pscustomobject]@{ Pair = $a[0]; Subject = $subject[1]; Viewer = $viewer[1] }
}

function Get-AppPackage([string]$id) {
    foreach ($p in @("$Package.debug", $Package)) {
        if (& $adb -s $id shell pm list packages $p | Select-String ":$([regex]::Escape($p))\s*$") { return $p }
    }
    $Package
}

function Open-ViewerApp {
    # Reopens the app on every device so it fetches the new data and any queued alerts.
    foreach ($id in Get-Devices) {
        $p = Get-AppPackage $id
        # monkey prints to stderr; run it through cmd so PowerShell does not treat that as a failure.
        cmd /c "`"$adb`" -s $id shell monkey -p $p -c android.intent.category.LAUNCHER 1 >nul 2>&1"
    }
}

# Replaces the subject's positions with a track. $steps = @(@(minutesAgo, latOffset, lngOffset), ...)
function Set-Track($s, $steps, [Nullable[int]]$battery = 64, [string]$address = '') {
    $baseLat = -6.2088; $baseLng = 106.8456
    $inv = [Globalization.CultureInfo]::InvariantCulture
    Invoke-Sql "DELETE FROM location_points WHERE user_id='$($s.Subject)'" | Out-Null
    $bat = if ($null -ne $battery) { "$battery" } else { 'NULL' }
    foreach ($st in $steps) {
        $lat = [string]::Format($inv, '{0}', $baseLat + $st[1]); $lng = [string]::Format($inv, '{0}', $baseLng + $st[2])
        $addr = if ($address) { "'$address'" } else { 'NULL' }
        $tried = if ($address) { 1 } else { 0 }
        Invoke-Sql "INSERT INTO location_points (pair_id,user_id,latitude,longitude,accuracy_m,recorded_at,battery_pct,address,address_tried) VALUES ('$($s.Pair)','$($s.Subject)',$lat,$lng,12,DATE_SUB(UTC_TIMESTAMP(3),INTERVAL $($st[0] * 60) SECOND),$bat,$addr,$tried)" | Out-Null
    }
    Invoke-Sql "UPDATE users SET paused=0, paused_until=NULL WHERE id='$($s.Subject)'" | Out-Null
}

function Add-Inbox($s, [string]$kind, [string]$body) {
    Invoke-Sql "INSERT INTO inbox (user_id, kind, body) VALUES ('$($s.Viewer)', '$kind', '$body')" | Out-Null
}

function Show-ScenarioMenu {
    Write-Host '  ------------ Scenarios (partner = member #' -NoNewline
    Write-Host "$($script:subjectIdx + 1) of the pair) ------------" -ForegroundColor White
    Write-Host '   a  Moving, fresh position'
    Write-Host '   b  Stationary for 20 min'
    Write-Host '   c  Old position (3 h)'
    Write-Host '   d  Partner paused sharing (2 h)'
    Write-Host '   e  Partner resumed (clear pause + live)'
    Write-Host '   f  Nothing shared yet'
    Write-Host '   g  Unreachable (live) - prepares a 10 min old position; then ask Live on the viewer and wait 5 min'
    Write-Host '   h  Battery 15% (position + low-battery alert)'
    Write-Host '   i  Partner arrives at "Cafe Lumen" (place + alert)'
    Write-Host '   j  Partner leaves "Cafe Lumen" (alert)'
    Write-Host '   k  Partner asks for live (alert)'
    Write-Host '   l  Address on the latest position (detail card)'
    Write-Host '   s  Swap who the partner is'
    Write-Host '   x  Back'
    Write-Host '  Choose: ' -NoNewline
}

function Invoke-Scenario([string]$key) {
    if ($key -eq 's') { $script:subjectIdx = 1 - $script:subjectIdx; Ok "Partner is now member #$($script:subjectIdx + 1)"; return }
    $s = Get-Scenario
    switch ($key) {
        'a' { Set-Track $s @(@(4, -0.0016, 0.0), @(2, -0.0008, 0.0004), @(0, 0.0, 0.0008)); Ok 'Moving, fresh' }
        'b' { Set-Track $s @(@(20, 0, 0), @(15, 0.00001, 0), @(10, 0, 0.00001), @(5, 0, 0), @(0, 0.00001, 0.00001)); Ok 'Stationary 20 min' }
        'c' { Set-Track $s @(@(185, 0, 0), @(180, 0.0001, 0)); Ok 'Old position (3 h)' }
        'd' { Invoke-Sql "UPDATE users SET paused=1, paused_until=DATE_ADD(UTC_TIMESTAMP(), INTERVAL 2 HOUR) WHERE id='$($s.Subject)'" | Out-Null; Ok 'Partner paused' }
        'e' { Invoke-Sql "UPDATE users SET paused=0, paused_until=NULL, live_until=NULL WHERE id='$($s.Subject)'" | Out-Null; Ok 'Partner resumed' }
        'f' { Invoke-Sql "DELETE FROM location_points WHERE user_id='$($s.Subject)'" | Out-Null; Invoke-Sql "UPDATE users SET paused=0, paused_until=NULL WHERE id='$($s.Subject)'" | Out-Null; Ok 'Nothing shared' }
        'g' { Set-Track $s @(@(10, 0, 0)); Ok 'Prepared. On the viewer: Ask for live, then wait 5 min with no new position.' }
        'h' { Set-Track $s @(@(1, 0, 0)) 15; Add-Inbox $s 'battery_low' '15'; Ok 'Battery 15% + alert' }
        'i' {
            Set-Track $s @(@(1, 0, 0)) 64
            Invoke-Sql "DELETE FROM places WHERE pair_id='$($s.Pair)' AND name='Cafe Lumen'" | Out-Null
            Invoke-Sql "INSERT INTO places (id,pair_id,name,latitude,longitude,radius_m,created_by) VALUES (UUID(),'$($s.Pair)','Cafe Lumen',-6.2088,106.8456,150,'$($s.Viewer)')" | Out-Null
            Add-Inbox $s 'arrive' 'Cafe Lumen'; Ok 'Place created, partner is there, arrive alert queued'
        }
        'j' { Add-Inbox $s 'leave' 'Cafe Lumen'; Ok 'Leave alert queued' }
        'k' { Add-Inbox $s 'live' ''; Ok 'Live request alert queued' }
        'l' {
            Invoke-Sql "UPDATE location_points SET address='Jl. Merdeka 12, Jakarta', address_tried=1 WHERE user_id='$($s.Subject)' ORDER BY recorded_at DESC LIMIT 1" | Out-Null
            Ok 'Address set on the latest position'
        }
        default { Warn "Unknown scenario '$key'"; return }
    }
    Open-ViewerApp
    Write-Host '  (apps reopened; pull to refresh on the map if nothing changed)' -ForegroundColor DarkGray
}

function Start-ScenarioMenu {
    while ($true) {
        Show-ScenarioMenu
        $k = Wait-Key
        Write-Host $k
        Write-Host ''
        if ($k -eq 'x' -or $k -eq '0') { return }
        try { Invoke-Scenario $k } catch { Warn "Failed: $($_.Exception.Message)" }
        Write-Host ''
    }
}

function Hold-Loading {
    $devices = Get-Devices
    if ($devices.Count -eq 0) { Warn 'No devices connected.'; return }
    $i = 0
    foreach ($id in $devices) {
        $i++; Step $i $devices.Count "[$id] restarting app with the loading screen held (debug build only)"
        $p = Get-AppPackage $id
        & $adb -s $id shell am force-stop $p | Out-Null
        & $adb -s $id shell am start -n "$Package/.MainActivity" --ez hold_loading true | Out-Null
    }
    Ok 'Loading screen is held (looks stuck). Use R to restore.'
}

function Restore-Loading {
    $devices = Get-Devices
    if ($devices.Count -eq 0) { Warn 'No devices connected.'; return }
    foreach ($id in $devices) {
        $p = Get-AppPackage $id
        & $adb -s $id shell am force-stop $p | Out-Null
        & $adb -s $id shell am start -n "$Package/.MainActivity" | Out-Null
    }
    Ok 'App restarted normally'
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
    Write-Host '   5  Build & install LATEST code (incl. uncommitted) on ALL devices'
    Write-Host '   6  Install latest app + reset app data  [asks to confirm]'
    Write-Host '   7  Reset database                    [asks to confirm]'
    Write-Host '   8  Install latest app + reset DB & apps [asks to confirm]'
    Write-Host '   9  Show backend log'
    Write-Host '   L  Refresh emulator locations (random, Indonesia) + send'
    Write-Host '   S  Scenarios (partner states, alerts, address...)  -> sub menu'
    Write-Host '   H  Hold the loading screen (looks stuck, for testing)'
    Write-Host '   R  Restore: restart the app normally'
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
                'l' { Set-RandomLocation }
                's' { Start-ScenarioMenu }
                'h' { Hold-Loading }
                'r' { Restore-Loading }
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
