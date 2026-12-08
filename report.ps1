param(
    [switch]$Open
)

$ErrorActionPreference = "Stop"
$root = $PSScriptRoot
Set-Location $root

$results = Join-Path $root "target\allure-results"
if (-not (Test-Path $results)) {
    Write-Host "No results yet. Run the tests first (see README, Running the tests)." -ForegroundColor Red
    exit 1
}

$out = Join-Path $root "target\allure-report"
if (Test-Path $out) { Remove-Item $out -Recurse -Force }

$local = Join-Path $root ".allure\bin\allure.bat"
if (Test-Path $local) {
    & $local generate $results -o $out --config (Join-Path $root "allurerc.mjs")
} else {
    & npx.cmd --yes allure@3 generate $results -o $out --config (Join-Path $root "allurerc.mjs")
}
if ($LASTEXITCODE -ne 0 -or -not (Test-Path (Join-Path $out "index.html"))) {
    Write-Host "The report was not built." -ForegroundColor Red
    exit 1
}

$shared = Join-Path $root "reports"
New-Item -ItemType Directory -Force $shared | Out-Null
$file = Join-Path $shared ("WYAS_UAT_Allure_Report_" + (Get-Date -Format "yyyy-MM-dd_HHmm") + ".html")
Copy-Item (Join-Path $out "index.html") $file

Write-Host ""
Write-Host "Shareable report (one file, works offline):" -ForegroundColor Green
Write-Host $file
if ($Open) { Start-Process $file }
