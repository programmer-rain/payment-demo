# Copyright (c) 2026 Rain的Java大神之路
[CmdletBinding()]
param(
    [switch]$SkipInstall
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$backend = Join-Path $root 'backend'
$frontend = Join-Path $root 'frontend'

if (-not $SkipInstall -and -not (Test-Path (Join-Path $frontend 'node_modules'))) {
    Push-Location $frontend
    try {
        npm install
        if ($LASTEXITCODE -ne 0) { throw 'Frontend dependency installation failed.' }
    }
    finally {
        Pop-Location
    }
}

$backendPath = $backend.Replace("'", "''")
$frontendPath = $frontend.Replace("'", "''")

Start-Process powershell.exe -ArgumentList @(
    '-NoExit',
    '-Command',
    "Set-Location -LiteralPath '$backendPath'; mvn spring-boot:run"
)

Start-Process powershell.exe -ArgumentList @(
    '-NoExit',
    '-Command',
    "Set-Location -LiteralPath '$frontendPath'; npm run dev -- --host 127.0.0.1"
)

Write-Host 'Backend health: http://localhost:8080/actuator/health'
Write-Host 'Demo UI:        http://localhost'
Write-Host 'Both services are running in separate PowerShell windows.'
