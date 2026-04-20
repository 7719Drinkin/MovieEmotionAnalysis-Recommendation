param(
    [string]$HostName = "127.0.0.1",
    [int]$Port = 3306,
    [string]$Database = "movie_data_analysis",
    [string]$Username = "movie_app",
    [string]$Password = "movie_app_dev",
    [switch]$WithMediaTable,
    [string]$RedisHost = "127.0.0.1",
    [int]$RedisPort = 6379,
    [switch]$SkipRedisCleanup
)

$ErrorActionPreference = "Stop"

$repoRoot = Resolve-Path (Join-Path $PSScriptRoot "..\..")
$mysqlDir = Join-Path $repoRoot "MovieDataAnalysis-backend\sql\mysql"
$seedScript = Join-Path $mysqlDir "002_dev_seed.sql"
$mediaScript = Join-Path $mysqlDir "003_add_movie_media.sql"

if (-not (Get-Command mysql -ErrorAction SilentlyContinue)) {
    throw "mysql command not found. Add MySQL bin directory to PATH first."
}

if (-not (Test-Path $seedScript)) {
    throw "Seed script not found: $seedScript"
}

function Write-RedisCommand {
    param(
        [System.IO.Stream]$Stream,
        [string[]]$Command
    )

    $builder = [System.Text.StringBuilder]::new()
    [void]$builder.Append("*$($Command.Count)`r`n")
    foreach ($item in $Command) {
        $bytes = [System.Text.Encoding]::UTF8.GetBytes($item)
        [void]$builder.Append("`$$($bytes.Length)`r`n")
        [void]$builder.Append($item)
        [void]$builder.Append("`r`n")
    }

    $payload = [System.Text.Encoding]::UTF8.GetBytes($builder.ToString())
    $Stream.Write($payload, 0, $payload.Length)
    $Stream.Flush()
}

function Read-RedisLine {
    param([System.IO.Stream]$Stream)

    $bytes = [System.Collections.Generic.List[byte]]::new()
    while ($true) {
        $value = $Stream.ReadByte()
        if ($value -lt 0) {
            throw "Unexpected end of Redis response."
        }
        if ($value -eq 13) {
            $next = $Stream.ReadByte()
            if ($next -ne 10) {
                throw "Invalid Redis response line ending."
            }
            break
        }
        $bytes.Add([byte]$value)
    }

    return [System.Text.Encoding]::UTF8.GetString($bytes.ToArray())
}

function Read-RedisBulkString {
    param(
        [System.IO.Stream]$Stream,
        [int]$Length
    )

    if ($Length -lt 0) {
        return $null
    }

    $buffer = New-Object byte[] $Length
    $offset = 0
    while ($offset -lt $Length) {
        $read = $Stream.Read($buffer, $offset, $Length - $offset)
        if ($read -le 0) {
            throw "Unexpected end of Redis bulk string."
        }
        $offset += $read
    }

    [void]$Stream.ReadByte()
    [void]$Stream.ReadByte()

    return [System.Text.Encoding]::UTF8.GetString($buffer)
}

function Read-RedisResponse {
    param([System.IO.Stream]$Stream)

    $line = Read-RedisLine -Stream $Stream
    if ([string]::IsNullOrEmpty($line)) {
        throw "Empty Redis response."
    }

    $prefix = $line.Substring(0, 1)
    $payload = $line.Substring(1)

    switch ($prefix) {
        "+" { return $payload }
        "-" { throw "Redis error: $payload" }
        ":" { return [long]$payload }
        "$" { return Read-RedisBulkString -Stream $Stream -Length ([int]$payload) }
        "*" {
            $count = [int]$payload
            if ($count -lt 0) {
                return $null
            }

            $items = @()
            for ($index = 0; $index -lt $count; $index++) {
                $items += Read-RedisResponse -Stream $Stream
            }
            return $items
        }
        default { throw "Unsupported Redis response prefix: $prefix" }
    }
}

function Invoke-RedisCommand {
    param([string[]]$Command)

    $client = [System.Net.Sockets.TcpClient]::new()
    $client.ReceiveTimeout = 3000
    $client.SendTimeout = 3000
    try {
        $client.Connect($RedisHost, $RedisPort)
        $stream = $client.GetStream()
        Write-RedisCommand -Stream $stream -Command $Command
        return Read-RedisResponse -Stream $stream
    }
    finally {
        $client.Close()
    }
}

function Remove-RedisKeysByPattern {
    param([string]$Pattern)

    $keys = @(Invoke-RedisCommand -Command @("KEYS", $Pattern))
    if ($keys.Count -eq 0) {
        return
    }

    $batchSize = 100
    for ($start = 0; $start -lt $keys.Count; $start += $batchSize) {
        $end = [Math]::Min($start + $batchSize - 1, $keys.Count - 1)
        $batch = @($keys[$start..$end])
        [void](Invoke-RedisCommand -Command (@("DEL") + $batch))
    }

    Write-Host "Removed $($keys.Count) Redis keys matching $Pattern"
}

$sourceStatements = @("SOURCE $($seedScript.Replace('\', '/'));")
if ($WithMediaTable) {
    if (-not (Test-Path $mediaScript)) {
        throw "Media migration script not found: $mediaScript"
    }
    $sourceStatements += "SOURCE $($mediaScript.Replace('\', '/'));"
}

mysql `
    --host=$HostName `
    --port=$Port `
    --user=$Username `
    --password=$Password `
    --database=$Database `
    --execute="$($sourceStatements -join ' ')"

if ($LASTEXITCODE -ne 0) {
    throw "Failed to apply development seed data."
}

Write-Host "Development seed data applied to $Database@$HostName`:$Port"

if (-not $SkipRedisCleanup) {
    try {
        [void](Invoke-RedisCommand -Command @("PING"))
        @(
            "movie:*",
            "review:*",
            "analytics:*",
            "dict:*",
            "rec:*",
            "auth:*"
        ) | ForEach-Object {
            Remove-RedisKeysByPattern -Pattern $_
        }
        Write-Host "Development Redis caches cleaned on $RedisHost`:$RedisPort"
    }
    catch {
        Write-Warning "Redis cleanup skipped: $($_.Exception.Message)"
    }
}
