<#
.SYNOPSIS
    Starts, stops or checks the local PostgreSQL used for development (Windows, no admin rights needed).

.DESCRIPTION
    Expects the PostgreSQL binaries in %LOCALAPPDATA%\mijote\pgsql17 and the data folder in
    %LOCALAPPDATA%\mijote\pgdata17 (see the README). With Docker, use `docker compose up -d db` instead.

.EXAMPLE
    .\scripts\dev-db.ps1 start
#>
param(
    [ValidateSet('start', 'stop', 'status')]
    [string]$Action = 'start'
)

$root = Join-Path $env:LOCALAPPDATA 'mijote'
$pgCtl = Join-Path $root 'pgsql17\bin\pg_ctl.exe'
$data = Join-Path $root 'pgdata17'
$log = Join-Path $root 'postgres.log'

if (-not (Test-Path $pgCtl)) {
    Write-Error "PostgreSQL binaries not found in $root\pgsql17 (see the README)."
    exit 1
}

function Test-Port5432 {
    try {
        $client = New-Object System.Net.Sockets.TcpClient
        $client.Connect('127.0.0.1', 5432)
        $client.Close()
        return $true
    } catch {
        return $false
    }
}

switch ($Action) {
    'start' {
        if (Test-Port5432) { Write-Host 'PostgreSQL is already running on port 5432.'; break }
        # Started detached and hidden: pg_ctl keeps no console attached
        Start-Process -FilePath $pgCtl -ArgumentList @('-D', "`"$data`"", '-l', "`"$log`"", 'start') -WindowStyle Hidden
        foreach ($i in 1..30) {
            if (Test-Port5432) { Write-Host 'PostgreSQL started on port 5432.'; exit 0 }
            Start-Sleep -Milliseconds 500
        }
        Write-Error "PostgreSQL did not start, see $log"
        exit 1
    }
    'stop' {
        & $pgCtl -D $data stop -m fast
    }
    'status' {
        if (Test-Port5432) { Write-Host 'PostgreSQL is running on port 5432.' } else { Write-Host 'PostgreSQL is stopped.' }
    }
}
