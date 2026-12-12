Set-Location $PSScriptRoot

$modules = 'parent', 'starter'

$services = @(
    [PSCustomObject]@{ Name = 'authservice'; Port = 8010 },
    [PSCustomObject]@{ Name = 'configurationservice'; Port = 8015 },
    [PSCustomObject]@{ Name = 'notificationservice'; Port = 8020 }
)

function Disable-QuickEdit {
    $consoleRoot = 'HKCU:\Console'
    New-Item -Path $consoleRoot -Force | Out-Null
    @($consoleRoot) + (Get-ChildItem -Path $consoleRoot -ErrorAction SilentlyContinue | Select-Object -ExpandProperty PSPath) | ForEach-Object { New-ItemProperty -Path $_ -Name QuickEdit -PropertyType DWord -Value 0 -Force | Out-Null }
}

function Write-Section([string]$Title) {
    $separator = '-' * ($Host.UI.RawUI.WindowSize.Width - 1)
    Write-Host "$separator`n $($Title.ToUpper()) `n$separator" -ForegroundColor Cyan
}

function Invoke-Step([string]$Title, [scriptblock]$Action) {
    Write-Section $Title; $global:LASTEXITCODE = 0; & $Action; if ($LASTEXITCODE) { exit 1 }
}

function Stop-Ports {
    Get-NetTCPConnection -LocalPort @($services.Port) -State Listen -ErrorAction SilentlyContinue | ForEach-Object { Stop-Process -Id $_.OwningProcess -Force }
}

function Wait-Port([int]$Port) {
    while (-not (Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue)) { Start-Sleep -Seconds 1 }
}

function Start-Docker {
    Invoke-Step 'Docker' { docker compose -f .docker/docker-compose.yaml up --detach --remove-orphans }
}

function Build-Modules {
    Get-Command mvn -ErrorAction Stop | Out-Null
    Invoke-Step 'MODULES' {
        foreach ($module in $modules) {
            $output = mvn -q -f $module clean install -DskipTests 2>&1
            Write-Host "${module}: " -NoNewline
            if ($LASTEXITCODE -eq 0) {
                Write-Host 'Success' -ForegroundColor Green
            } else {
                Write-Host 'Failure' -ForegroundColor Red
                $output | ForEach-Object { Write-Host $_ -ForegroundColor Red }
                break
            }
        }
    }
}

function Start-Services {
    foreach ($service in $services) {
        Invoke-Step $service.Name { Start-Process pwsh "-Command mvn -q -f $($service.Name) spring-boot:run -DskipTests" -NoNewWindow; Wait-Port $service.Port }
    }
}

Disable-QuickEdit
Stop-Ports
Start-Docker
Build-Modules
Start-Services
Write-Section 'READY'
Read-Host
