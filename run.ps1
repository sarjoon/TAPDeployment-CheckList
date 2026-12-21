param([int]$Port = 8080)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (Test-Path '.\tools\jdk21') {
 $tapJdk = Get-ChildItem '.\tools\jdk21' -Directory | Select-Object -First 1
 if ($tapJdk) { $env:JAVA_HOME = $tapJdk.FullName; $env:PATH = "$env:JAVA_HOME\bin;$env:PATH" }
}
$tapJar = '.\dist\tap-deployment-checklist-v2.jar'
if (!(Test-Path $tapJar)) { $tapJar = '.\backend\target\tap-deployment-checklist.jar' }
if (!(Test-Path $tapJar)) { throw 'Run .\build.ps1 first.' }
Write-Host "Open http://localhost:$Port"
& java -jar $tapJar "--server.port=$Port"
