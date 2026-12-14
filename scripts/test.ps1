$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $projectRoot

$envFile = Join-Path $projectRoot ".env.test"

if (-not (Test-Path $envFile)) {
    throw ".env.test not found."
}

foreach ($line in Get-Content $envFile) {
    $line = $line.Trim()

    if ([string]::IsNullOrWhiteSpace($line) -or $line.StartsWith("#")) {
        continue
    }

    $parts = $line -split "=", 2

    if ($parts.Count -eq 2) {
        Set-Item -Path "Env:$($parts[0].Trim())" -Value $parts[1].Trim()
    }
}

$required = @(
    "TEST_DB_NAME",
    "TEST_DB_USER",
    "TEST_DB_PASSWORD",
    "TEST_JWT_SECRET"
)

foreach ($name in $required) {
    if ([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($name))) {
        throw "Missing required environment variable: $name"
    }
}

$windowsPowerShell = Join-Path $env:WINDIR "System32\WindowsPowerShell\v1.0"

if ((Test-Path (Join-Path $windowsPowerShell "powershell.exe")) -and
    ($env:PATH -notlike "*$windowsPowerShell*")) {
    $env:PATH = "$windowsPowerShell;$env:PATH"
}

Write-Host "Test environment loaded." -ForegroundColor Green
Write-Host "Running Maven tests..."

& .\mvnw.cmd clean test

exit $LASTEXITCODE