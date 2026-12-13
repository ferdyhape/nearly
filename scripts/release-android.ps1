# Builds the signed release APK and writes release.json, the file the backend
# serves as GET /app/version (spec Decision #60). Nothing is uploaded: copying the
# two files to the server is the owner's step.
#
#   .\scripts\release-android.ps1 -ApkBaseUrl https://example.com/downloads -Notes "Settings menu"
#
# Needs the signing config (nearly.signing.* in android\local.properties or the
# NEARLY_SIGNING_* env vars) and nearly.releaseBaseUrl / NEARLY_RELEASE_BASE_URL.
param(
    [Parameter(Mandatory = $true)][string]$ApkBaseUrl,
    [string]$Notes = "",
    [string]$OutDir = "release-out"
)
$ErrorActionPreference = "Stop"
if (-not $ApkBaseUrl.StartsWith("https://")) { throw "ApkBaseUrl must be https://" }

$root = Split-Path $PSScriptRoot -Parent
$gradle = Join-Path $root "android\app\build.gradle.kts"
$text = Get-Content $gradle -Raw
$code = [int]([regex]::Match($text, 'versionCode\s*=\s*(\d+)').Groups[1].Value)
$name = [regex]::Match($text, 'versionName\s*=\s*"([^"]+)"').Groups[1].Value
if (-not $code -or -not $name) { throw "Could not read versionCode/versionName" }

Push-Location (Join-Path $root "android")
try {
    if (-not $env:JAVA_HOME) { $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr" }
    .\gradlew.bat :app:assembleRelease --console=plain -q
    if ($LASTEXITCODE -ne 0) { throw "assembleRelease failed" }
}
finally { Pop-Location }

$apk = Get-ChildItem (Join-Path $root "android\app\build\outputs\apk\release") -Filter "*.apk" | Select-Object -First 1
if (-not $apk) { throw "No APK produced" }
if ($apk.Name -like "*unsigned*") { throw "APK is unsigned; set the signing config first" }

$out = Join-Path $root $OutDir
New-Item -ItemType Directory -Force $out | Out-Null
$target = Join-Path $out "nearly-$name.apk"
Copy-Item $apk.FullName $target -Force
$sha = (Get-FileHash $target -Algorithm SHA256).Hash.ToLower()

$release = [ordered]@{
    version      = $name
    version_code = $code
    apk_url      = "$($ApkBaseUrl.TrimEnd('/'))/nearly-$name.apk"
    sha256       = $sha
    notes        = $Notes
}
$json = $release | ConvertTo-Json
[System.IO.File]::WriteAllText((Join-Path $out "release.json"), $json, (New-Object System.Text.UTF8Encoding($false)))
Write-Host "Wrote $target and release.json (version $name, code $code, sha256 $sha)"
Write-Host "Upload the APK to $ApkBaseUrl and point NEARLY_APP_RELEASE_FILE at release.json."
