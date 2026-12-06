param([switch]$Probar)
$ErrorActionPreference = 'Stop'
$backendPath = Join-Path $PSScriptRoot 'backend'
$mavenCommand = Get-Command mvn.cmd -ErrorAction SilentlyContinue
if ($mavenCommand) { $mavenPath = $mavenCommand.Source }
else { $mavenPath = Join-Path $env:LOCALAPPDATA 'Programs\IntelliJ IDEA\plugins\maven\lib\maven3\bin\mvn.cmd' }
if (-not (Test-Path -LiteralPath $mavenPath)) { throw 'Necesitas Maven 3.6.3 o superior en PATH, o el Maven incluido con IntelliJ IDEA.' }
Push-Location $backendPath
try {
    if ($Probar) { & $mavenPath test }
    else { & $mavenPath spring-boot:run }
    if ($LASTEXITCODE -ne 0) { throw "Maven terminó con código $LASTEXITCODE" }
} finally { Pop-Location }
