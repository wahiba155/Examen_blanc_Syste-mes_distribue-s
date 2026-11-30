$root=Split-Path $PSScriptRoot -Parent
$pidFile=Join-Path $root '.local/app-pids.json'
if (Test-Path $pidFile) {
    $ids=Get-Content $pidFile -Raw | ConvertFrom-Json
    foreach ($id in $ids) {
        $process=Get-CimInstance Win32_Process -Filter "ProcessId=$id" -ErrorAction SilentlyContinue
        if ($process -and $process.Name -eq 'java.exe' -and $process.CommandLine.Contains($root) -and $process.CommandLine.Contains('-1.0.0.jar')) {
            Stop-Process -Id $id -ErrorAction SilentlyContinue
        }
    }
    Remove-Item $pidFile
}
