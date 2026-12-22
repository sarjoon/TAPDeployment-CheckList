param([switch]$SkipFrontend, [switch]$BuildFrontend)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (Test-Path '.\tools\jdk21') {
 $tapJdk = Get-ChildItem '.\tools\jdk21' -Directory | Select-Object -First 1
 if ($tapJdk) { $env:JAVA_HOME = $tapJdk.FullName; $env:PATH = "$env:JAVA_HOME\bin;$env:PATH" }
}
$tapArgs = @('clean','verify')
if ($SkipFrontend) { $tapArgs += '-Dfrontend.skip=true' }
if ($BuildFrontend) { $tapArgs += '-Dfrontend.skip=false' }
& mvn.cmd @tapArgs
if ($LASTEXITCODE -ne 0) { throw 'Build failed. Check the output above.' }
New-Item -ItemType Directory -Path '.\dist' -Force | Out-Null
Copy-Item -LiteralPath '.\backend\target\tap-deployment-checklist.jar' -Destination '.\dist\tap-deployment-checklist-history.jar' -Force
Write-Host 'Built dist\tap-deployment-checklist-history.jar'
