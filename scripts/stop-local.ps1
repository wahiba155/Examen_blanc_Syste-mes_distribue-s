$root=Split-Path $PSScriptRoot -Parent
$pidFile=Join-Path $root '.local/app-pids.json'
if (Test-Path $pidFile) {
    Get-Content $pidFile -Raw | ConvertFrom-Json | ForEach-Object {
        $process=Get-Process -Id $_ -ErrorAction SilentlyContinue
        if ($process -and $process.ProcessName -eq 'java') { Stop-Process -Id $_ }
    }
    Remove-Item $pidFile
}
