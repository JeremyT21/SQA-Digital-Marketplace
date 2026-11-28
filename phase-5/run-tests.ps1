$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot

New-Item -ItemType Directory -Force -Path 'out/main' | Out-Null
New-Item -ItemType Directory -Force -Path 'out/test' | Out-Null
New-Item -ItemType Directory -Force -Path 'report' | Out-Null

Write-Host 'compiling backend'
javac -d out/main src/main/java/*.java
if ($LASTEXITCODE -ne 0)
{
    Write-Host 'backend compilation failed'
    exit 1
}

Write-Host 'compiling tests'
javac -cp 'out/main;lib/junit-platform-console-standalone-1.11.4.jar' -d out/test src/test/java/*.java
if ($LASTEXITCODE -ne 0)
{
    Write-Host 'test compilation failed'
    exit 1
}

Write-Host 'running tests'
$ErrorActionPreference = 'Continue'
java -jar lib/junit-platform-console-standalone-1.11.4.jar execute --class-path 'out/main;out/test;src/test/resources' --include-engine junit-jupiter --select-class MainTest --select-class BackEndTest --select-class BackEndMarketplaceTest --select-class BackEndFileManagerTest --select-class ErrorLoggerTest --select-class GameListingTest --select-class TransactionRecordTest --select-class UserAccountTest --select-class UserOwnsGameTest --fail-if-no-tests --disable-banner --disable-ansi-colors --details flat > 'report/results.txt' 2>&1
$testExitCode = $LASTEXITCODE
$ErrorActionPreference = 'Stop'

if ($testExitCode -ne 0)
{
    Write-Host 'tests failed'
    Write-Host 'check the results file in the report folder'
    exit $testExitCode
}

Write-Host 'all tests passed'
Write-Host 'results saved in the report folder'
exit 0