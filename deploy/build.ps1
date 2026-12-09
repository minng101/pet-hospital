# ============================================================================
#  Offline build script (ASCII only)
#  Steps: compile -> copy runtime jars into target/lib
#  Usage: powershell -ExecutionPolicy Bypass -File deploy\build.ps1
# ============================================================================
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$offline = @()
if (Test-Path 'maven-settings-offline.xml') {
    $offline = @('-s', 'maven-settings-offline.xml', '-o')
}

Write-Host '=== Step 1/2: compile ===' -ForegroundColor Cyan
& mvn @offline -B -q -DskipTests compile
if ($LASTEXITCODE -ne 0) { throw 'compile failed' }
Write-Host '  ok'

Write-Host '=== Step 2/2: copy runtime dependencies ===' -ForegroundColor Cyan
& mvn @offline -B -q dependency:copy-dependencies "-DoutputDirectory=$root\target\lib" -DincludeScope=runtime
if ($LASTEXITCODE -ne 0) { throw 'dependency copy failed' }
$count = (Get-ChildItem "$root\target\lib" -Filter *.jar | Measure-Object).Count
Write-Host "  ok, $count jars"

Write-Host ''
Write-Host 'Build finished. Run start.bat to launch.' -ForegroundColor Green
