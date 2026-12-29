# Compile app Java sources against a real installed Android SDK API 35. Does NOT build an APK.
param([string]$SdkRoot = $env:ANDROID_HOME)
$ErrorActionPreference = 'Stop'
if (-not $SdkRoot) { $SdkRoot = $env:ANDROID_SDK_ROOT }
if (-not $SdkRoot) { $SdkRoot = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$androidJar = Join-Path $SdkRoot 'platforms\android-35\android.jar'
if (-not (Test-Path -LiteralPath $androidJar)) { throw "Android API 35 SDK missing: $androidJar. Supply -SdkRoot or install API 35." }
$root = Split-Path -Parent $PSScriptRoot
$javac = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\javac.exe' } else { 'javac.exe' }
$tmp = Join-Path ([System.IO.Path]::GetTempPath()) ('finder-typecheck-' + [guid]::NewGuid().ToString())
New-Item -ItemType Directory -Path $tmp | Out-Null
try {
    $sources = @(Get-ChildItem -LiteralPath (Join-Path $root 'app\src\main\java') -Recurse -Filter '*.java' | ForEach-Object { $_.FullName })
    & $javac --release 17 -encoding UTF-8 -classpath $androidJar -d $tmp @sources
    if ($LASTEXITCODE -ne 0) { throw "Java compilation failed (exit $LASTEXITCODE)" }
    Write-Host "Java sources compiled against Android API 35. Run Android Studio Build APK for full Gradle/D8 verification."
} finally { Remove-Item -LiteralPath $tmp -Recurse -Force }
