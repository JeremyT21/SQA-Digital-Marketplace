param(
    [ValidateSet('Weekly', 'Daily', 'Tests')]
    [string]$Mode = 'Weekly'
)

$ErrorActionPreference = 'Stop'
$originalPath = $env:Path
$msysRoot = 'C:\msys64'
$msysBash = Join-Path $msysRoot 'usr\bin\bash.exe'

Push-Location -LiteralPath $PSScriptRoot
try
{
    if (Test-Path -LiteralPath $msysBash)
    {
        $compilerDirectory = Join-Path $msysRoot 'ucrt64\bin'
        $shellDirectory = Join-Path $msysRoot 'usr\bin'
        $env:Path = "$compilerDirectory;$shellDirectory;$originalPath"
        $bash = $msysBash
    }
    else
    {
        $bash = (Get-Command bash -CommandType Application).Source
    }

    & $bash build.sh
    if ($LASTEXITCODE -ne 0)
    {
        throw 'Phase 6 build failed.'
    }

    if ($Mode -eq 'Tests')
    {
        & $bash frontend/phase3/run_tests.sh
        if ($LASTEXITCODE -ne 0)
        {
            throw 'Front End tests failed.'
        }
        & powershell.exe -NoProfile -File backend/run-tests.ps1
        if ($LASTEXITCODE -ne 0)
        {
            throw 'Back End tests failed.'
        }
        return
    }

    $runName = $Mode.ToLowerInvariant() + '-' + [Guid]::NewGuid().ToString('N')
    $outputDirectory = "build/$runName"
    if ($Mode -eq 'Daily')
    {
        & $bash daily.sh data/day-0 sessions/day-01 $outputDirectory
    }
    else
    {
        & $bash weekly.sh data/day-0 sessions $outputDirectory
    }
    if ($LASTEXITCODE -ne 0)
    {
        throw "$Mode run failed. Check $outputDirectory for any logs."
    }

    Write-Host "$Mode results saved to $outputDirectory"
    Write-Host "The matching Day 1 inputs are in sessions/day-01."
}
finally
{
    $env:Path = $originalPath
    Pop-Location
}
