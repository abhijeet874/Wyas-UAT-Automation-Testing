param(
    [string]$Tags = "",
    [string]$Name = "",
    [string]$Udid = "",
    [switch]$KeepReports
)

$ErrorActionPreference = "Stop"
$root = $PSScriptRoot
Set-Location $root

if (-not $env:JAVA_HOME) {
    $env:JAVA_HOME = [Environment]::GetEnvironmentVariable("JAVA_HOME", "Machine")
}
if (-not $env:ANDROID_HOME) {
    $env:ANDROID_HOME = "D:\Android\Sdk"
}
$extraPath = @()
if ($env:JAVA_HOME) { $extraPath += "$env:JAVA_HOME\bin" }
if (-not (Get-Command mvn.cmd -ErrorAction SilentlyContinue)) { $extraPath += "C:\Tools\apache-maven-3.9.9\bin" }
$extraPath += "$env:ANDROID_HOME\platform-tools"
$env:Path = ($extraPath -join ";") + ";" + $env:Path

$appiumUrl = "http://127.0.0.1:4723"
$appiumCmd = Join-Path $root "node_modules\.bin\appium.cmd"

$adb = if ($env:ANDROID_HOME -and (Test-Path (Join-Path $env:ANDROID_HOME "platform-tools\adb.exe"))) {
    Join-Path $env:ANDROID_HOME "platform-tools\adb.exe"
} else {
    "adb"
}

$devices = & $adb devices | Select-String "\sdevice$"
if (-not $devices) {
    Write-Host "No phone found. Plug it in over USB, unlock it, and allow USB debugging." -ForegroundColor Red
    exit 1
}

function Test-Appium {
    try {
        Invoke-RestMethod -Uri "$appiumUrl/status" -TimeoutSec 3 | Out-Null
        return $true
    } catch {
        return $false
    }
}

if (-not (Test-Appium)) {
    if (-not (Test-Path $appiumCmd)) {
        Write-Host "Appium is not installed. Run: npm.cmd install" -ForegroundColor Red
        exit 1
    }
    Write-Host "Starting Appium in the background (log: appium.log)"
    Start-Process -FilePath $appiumCmd -RedirectStandardOutput (Join-Path $root "appium.log") -RedirectStandardError (Join-Path $root "appium-error.log") -WindowStyle Hidden
    $ready = $false
    for ($i = 0; $i -lt 40; $i++) {
        Start-Sleep -Seconds 1
        if (Test-Appium) {
            $ready = $true
            break
        }
    }
    if (-not $ready) {
        Write-Host "Appium did not start; see appium.log and appium-error.log" -ForegroundColor Red
        exit 1
    }
}

$mvnArgs = @()
if (-not $KeepReports) {
    $mvnArgs += "clean"
}
$mvnArgs += "test"
if ($Tags) {
    $mvnArgs += "-Dcucumber.filter.tags=$Tags"
}
if ($Name) {
    $mvnArgs += "-Dcucumber.filter.name=$Name"
}
if ($Udid) {
    $mvnArgs += "-Dudid=$Udid"
}

& mvn.cmd @mvnArgs
exit $LASTEXITCODE
