param([switch]$Dev, [string]$JavaHome = $env:JAVA_HOME)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root
if (-not (Test-Path '.env')) { throw 'Exécuter python scripts/init-env.py avant le lancement.' }
Get-Content '.env' | Where-Object { $_ -match '^[A-Z_]+=' } | ForEach-Object {
    $pair = $_ -split '=',2
    [Environment]::SetEnvironmentVariable($pair[0],$pair[1].Trim("'",'"'),'Process')
}
if (-not $JavaHome) {
    $candidate=Get-ChildItem "$env:USERPROFILE/.jdks" -Directory -ErrorAction SilentlyContinue | Where-Object Name -match '21' | Select-Object -First 1
    if ($candidate) { $JavaHome=$candidate.FullName }
}
$java=if ($JavaHome) { Join-Path $JavaHome 'bin/java.exe' } else { 'java' }
$env:CONFIG_REPO='file:' + ($root.Replace('\','/')) + '/config-repo'
$env:JWT_KEY_DIR=Join-Path $root '.local/keys'
New-Item -ItemType Directory -Force '.local/logs' | Out-Null
$started=@()
function Start-App($module,$name,$port,$profile='default') {
    $jar=Join-Path $root "$module/target/$name-1.0.0.jar"
    if (-not (Test-Path $jar)) { throw "JAR absent : $jar. Compiler avec mvnw.cmd package." }
    $p=Start-Process -FilePath $java -ArgumentList @('-Xms64m','-Xmx256m','-XX:ActiveProcessorCount=2','-Dstdout.encoding=UTF-8','-Dstderr.encoding=UTF-8','-jar',('"'+$jar+'"'),"--spring.profiles.active=$profile") -WorkingDirectory $root -PassThru -RedirectStandardOutput ".local/logs/$name.log" -RedirectStandardError ".local/logs/$name.err"
    $script:started += $p.Id
    $script:started | ConvertTo-Json | Set-Content '.local/app-pids.json'
    $ready=$false
    for ($i=0;$i -lt 120;$i++) {
        if ($p.HasExited) { Get-Content ".local/logs/$name.log" -Tail 40; throw "$name arrêté prématurément." }
        try {
            $health=Invoke-RestMethod "http://localhost:$port/actuator/health" -TimeoutSec 2
            if ($health.status -eq 'UP') { $ready=$true; break }
        } catch { }
        Start-Sleep -Seconds 1
    }
    if (-not $ready) { throw "$name non disponible après attente. Voir .local/logs/$name.log" }
    Write-Output "$name : UP (port $port, PID $($p.Id))"
}
Start-App 'discovery-service' 'discovery-service' 8761
Start-App 'config-service' 'config-service' 8888 'native'
Start-App 'auth-service' 'auth-service' 8081
Start-App 'customer-service/query-side' 'customer-query' 8083
Start-App 'inventory-service/query-side' 'inventory-query' 8085
Start-App 'order-service/query-side' 'order-query' 8087
$profile=if ($Dev) { 'dev' } else { 'default' }
Start-App 'customer-service/command-side' 'customer-command' 8082 $profile
Start-App 'inventory-service/command-side' 'inventory-command' 8084 $profile
Start-App 'order-service/command-side' 'order-command' 8086 $profile
Start-App 'analytics-service' 'analytics-service' 8088
Start-App 'gateway-service' 'gateway-service' 8080
Write-Output 'Applications démarrées. Axon Server, Kafka et MySQL doivent déjà être disponibles.'
