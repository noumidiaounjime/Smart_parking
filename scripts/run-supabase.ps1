$ErrorActionPreference = "Stop"

Set-Location (Join-Path $PSScriptRoot "..")

. (Join-Path $PSScriptRoot "load-env.ps1")
$previousDatabaseEnvironment = Import-DatabaseEnvironment (Join-Path $PSScriptRoot "..\.env")

try {
    & mvn clean test
    if ($LASTEXITCODE -ne 0) {
        throw "Les tests Maven ont échoué (code $LASTEXITCODE)."
    }

    & mvn exec:java "-Dexec.mainClass=smartparking.app.Main"
    if ($LASTEXITCODE -ne 0) {
        throw "L'application console a échoué (code $LASTEXITCODE)."
    }
}
finally {
    Restore-DatabaseEnvironment $previousDatabaseEnvironment
}
