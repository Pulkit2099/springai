<#
.SYNOPSIS
    Starts the Spring Boot backend with the secrets from .env.

.DESCRIPTION
    Spring Boot does not read `.env` files natively, so this script exports each
    key/value pair into the current PowerShell process and then delegates to Maven.
    Everything works the same if you export the variables yourself and run
    `mvn spring-boot:run` directly.

.EXAMPLE
    ./run.ps1
    ./run.ps1 -Args "-Dspring-boot.run.profiles=dev"
#>
[CmdletBinding()]
param(
    [string]$MvnArgs = ""
)

$ErrorActionPreference = "Stop"
$backendRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $backendRoot

$envFile = Join-Path $backendRoot ".env"
if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        $line = $_.Trim()
        if ($line -eq "" -or $line.StartsWith("#")) { return }
        $pair = $line.Split("=", 2)
        if ($pair.Count -eq 2) {
            $name = $pair[0].Trim()
            $value = $pair[1].Trim().Trim('"').Trim("'")
            if ($name) {
                [Environment]::SetEnvironmentVariable($name, $value, "Process")
            }
        }
    }
    Write-Host "Loaded $envFile" -ForegroundColor DarkGray
}
else {
    Write-Host ".env not found - using environment variables / defaults (see .env.example)" -ForegroundColor DarkYellow
}

& mvn -B spring-boot:run $MvnArgs
