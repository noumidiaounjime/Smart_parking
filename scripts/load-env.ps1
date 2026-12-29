function Import-DatabaseEnvironment {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Path
    )

    $values = @{}
    $lineNumber = 0
    if (Test-Path -LiteralPath $Path -PathType Leaf) {
        foreach ($line in Get-Content -LiteralPath $Path) {
            $lineNumber++
            $trimmedLine = $line.Trim()
            if ([string]::IsNullOrWhiteSpace($trimmedLine) -or $trimmedLine.StartsWith("#")) {
                continue
            }
            if ($trimmedLine -notmatch '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*?)\s*$') {
                throw "Entrée invalide dans .env à la ligne $lineNumber."
            }

            $name = $matches[1]
            $value = $matches[2]
            if ($value.Length -ge 2 -and
                (($value[0] -eq '"' -and $value[$value.Length - 1] -eq '"') -or
                 ($value[0] -eq "'" -and $value[$value.Length - 1] -eq "'"))) {
                $value = $value.Substring(1, $value.Length - 2)
            }
            $values[$name] = $value
        }
    }

    $requiredNames = @(
        "SMARTPARKING_DB_URL",
        "SMARTPARKING_DB_USER",
        "SMARTPARKING_DB_PASSWORD"
    )
    $resolvedValues = @{}
    foreach ($name in $requiredNames) {
        $environmentValue = [Environment]::GetEnvironmentVariable($name, "Process")
        if (-not [string]::IsNullOrWhiteSpace($environmentValue)) {
            $resolvedValues[$name] = $environmentValue
        } elseif ($values.ContainsKey($name)) {
            $resolvedValues[$name] = $values[$name]
        }
    }

    $missingNames = @($requiredNames | Where-Object {
        -not $resolvedValues.ContainsKey($_) -or
        [string]::IsNullOrWhiteSpace($resolvedValues[$_])
    })
    if ($missingNames.Count -gt 0) {
        throw "Complète ces paramètres dans .env : $($missingNames -join ', ')"
    }

    $previousValues = @{}
    foreach ($name in $requiredNames) {
        $previousValues[$name] = [Environment]::GetEnvironmentVariable($name, "Process")
        [Environment]::SetEnvironmentVariable($name, $resolvedValues[$name], "Process")
    }

    return $previousValues
}

function Restore-DatabaseEnvironment {
    param(
        [Parameter(Mandatory = $true)]
        [hashtable]$PreviousValues
    )

    foreach ($name in $PreviousValues.Keys) {
        [Environment]::SetEnvironmentVariable($name, $PreviousValues[$name], "Process")
    }
}
