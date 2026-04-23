param(
    [string[]]$EnvFiles = @(
        "MovieDataAnalysis-backend\.env",
        "MovieDataAnalysis-etl\.env"
    ),
    [switch]$IncludeHistory
)

$ErrorActionPreference = "Stop"

$repoRoot = Resolve-Path (Join-Path $PSScriptRoot "..\..")
Push-Location $repoRoot

try {
    function Read-EnvValue {
        param(
            [Parameter(Mandatory = $true)]
            [string]$Path,
            [Parameter(Mandatory = $true)]
            [string]$Name
        )

        if (-not (Test-Path -LiteralPath $Path)) {
            return $null
        }

        foreach ($line in Get-Content -LiteralPath $Path -Encoding UTF8) {
            if ($line -match "^\s*$([regex]::Escape($Name))\s*=\s*(.*?)\s*$") {
                $value = $Matches[1].Trim()
                if ($value.Length -gt 0) {
                    return $value
                }
            }
        }

        return $null
    }

    $secretNames = @("TMDB_API_KEY", "TMDB_BEARER_TOKEN")
    $secrets = [ordered]@{}

    foreach ($envFile in $EnvFiles) {
        foreach ($name in $secretNames) {
            $value = Read-EnvValue -Path $envFile -Name $name
            if ($null -ne $value -and -not $secrets.Contains($name)) {
                $secrets[$name] = $value
            }
        }
    }

    if ($secrets.Count -eq 0) {
        Write-Host "No local TMDb credentials found in ignored .env files. Generic tracked-file scan will still run."
    } else {
        Write-Host "Loaded local TMDb secret names: $($secrets.Keys -join ', ')"
    }

    $trackedHits = @()
    $trackedFiles = git -c core.quotepath=false ls-files

    foreach ($file in $trackedFiles) {
        if (-not (Test-Path -LiteralPath $file -PathType Leaf)) {
            continue
        }

        try {
            $content = Get-Content -LiteralPath $file -Raw -Encoding UTF8 -ErrorAction Stop
        } catch {
            continue
        }

        foreach ($entry in $secrets.GetEnumerator()) {
            if ($content.Contains($entry.Value)) {
                $trackedHits += [pscustomobject]@{
                    Scope = "current"
                    File = $file
                    Secret = $entry.Key
                }
            }
        }

        $lineNumber = 0
        foreach ($line in ($content -split "`r?`n")) {
            $lineNumber += 1
            if ($line -match "^\s*(TMDB_API_KEY|TMDB_BEARER_TOKEN)\s*=\s*([^#\s].*)$") {
                $value = $Matches[2].Trim()
                if ($value.Length -gt 0) {
                    $trackedHits += [pscustomobject]@{
                        Scope = "current"
                        File = "${file}:$lineNumber"
                        Secret = "$($Matches[1]) assignment"
                    }
                }
            }
        }
    }

    if ($trackedHits.Count -gt 0) {
        Write-Host "Current tracked-file secret hits:"
        $trackedHits | Sort-Object Scope, File, Secret -Unique | Format-Table -AutoSize
        exit 2
    }

    Write-Host "OK: no current tracked-file TMDb secret hits."

    if (-not $IncludeHistory) {
        Write-Host "History scan skipped. Pass -IncludeHistory to scan all commits."
        exit 0
    }

    $historyHits = @()
    $commits = git rev-list --all

    foreach ($commit in $commits) {
        $genericPaths = git -c core.quotepath=false grep -I -E -l -- "TMDB_(API_KEY|BEARER_TOKEN)=[^[:space:]#]+" $commit 2>$null
        foreach ($path in $genericPaths) {
            if ($path) {
                $historyHits += [pscustomobject]@{
                    Commit = $commit.Substring(0, 12)
                    File = $path
                    Secret = "TMDb env assignment"
                }
            }
        }

        foreach ($entry in $secrets.GetEnumerator()) {
            $exactPaths = git -c core.quotepath=false grep -I -l --fixed-strings -- $entry.Value $commit 2>$null
            foreach ($path in $exactPaths) {
                if ($path) {
                    $historyHits += [pscustomobject]@{
                        Commit = $commit.Substring(0, 12)
                        File = $path
                        Secret = $entry.Key
                    }
                }
            }
        }
    }

    if ($historyHits.Count -gt 0) {
        Write-Host "Git history secret hits:"
        $historyHits | Sort-Object Commit, File, Secret -Unique | Format-Table -AutoSize
        exit 3
    }

    Write-Host "OK: no Git history TMDb secret hits."
} finally {
    Pop-Location
}
