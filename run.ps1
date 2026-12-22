param([int]$Port = 8080)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (Test-Path '.\tools\jdk21') {
 $tapJdk = Get-ChildItem '.\tools\jdk21' -Directory | Select-Object -First 1
 if ($tapJdk) { $env:JAVA_HOME = $tapJdk.FullName; $env:PATH = "$env:JAVA_HOME\bin;$env:PATH" }
}
$tapJar = '.\dist\tap-deployment-checklist-history.jar'
if (!(Test-Path $tapJar)) { $tapJar = '.\backend\target\tap-deployment-checklist.jar' }
if (!(Test-Path $tapJar)) { throw 'Run .\build.ps1 first.' }
if (!$env:TAP_STORAGE_DIR) { $env:TAP_STORAGE_DIR = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\TAPChecklistStorage')) }
if (!$env:TAP_DATA_DIR) {
 if (Test-Path (Join-Path $PSScriptRoot 'data\tap-checklist.mv.db')) { $env:TAP_DATA_DIR = Join-Path $PSScriptRoot 'data' }
 else { $env:TAP_DATA_DIR = Join-Path $env:TAP_STORAGE_DIR 'database' }
}
if (!$env:TAP_REPORT_DIR) { $env:TAP_REPORT_DIR = Join-Path $env:TAP_STORAGE_DIR 'reports' }
Write-Host "Database folder: $env:TAP_DATA_DIR"
Write-Host "PDF folder: $env:TAP_REPORT_DIR"
Write-Host "Open http://localhost:$Port"
& java -jar $tapJar "--server.port=$Port"
