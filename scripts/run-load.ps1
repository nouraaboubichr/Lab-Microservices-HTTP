param(
    [ValidateSet("eureka","consul")] [string]$Discovery = "eureka",
    [string]$JMeter = "jmeter.bat",
    [int[]]$Charges = @(10,50,100,200,500),
    [int]$Duration = 60
)
$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot
$Run = Join-Path $Root ("results/" + $Discovery + "-" + (Get-Date -Format "yyyyMMdd-HHmmss"))
New-Item -ItemType Directory -Path $Run -Force | Out-Null
foreach ($threads in $Charges) {
    foreach ($method in @("rest","feign","webclient")) {
        Write-Host "Test $Discovery $method $threads utilisateurs"
        & $JMeter -n -t "$Root/jmeter/performance.jmx" "-Jmethod=$method" "-Jthreads=$threads" "-Jduration=$Duration" -Jramp=10 "-Jjmeter.save.saveservice.output_format=csv" -l "$Run/$method-$threads.jtl" -j "$Run/$method-$threads.log"
        if ($LASTEXITCODE -ne 0) { throw "Échec JMeter ($LASTEXITCODE)" }
        Start-Sleep -Seconds 10
    }
}
Write-Host "Résultats : $Run"
