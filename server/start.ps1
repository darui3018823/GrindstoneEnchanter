$ErrorActionPreference = "Stop"

Set-Location -LiteralPath $PSScriptRoot

$java25Home = $env:JAVA25_HOME
if ([string]::IsNullOrWhiteSpace($java25Home)) {
    $java25Home = Join-Path $env:USERPROFILE ".jdks\jdk-25.0.4"
}

$javaExe = Join-Path $java25Home "bin\java.exe"
if (-not (Test-Path -LiteralPath $javaExe)) {
    throw "Java 25 was not found at '$java25Home'. Set JAVA25_HOME to your Java 25 installation directory."
}

$paperJar = Get-ChildItem -LiteralPath $PSScriptRoot -Filter "paper-26.2-*.jar" -File |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1
if ($null -eq $paperJar) {
    throw "Paper 26.2 server JAR was not found in '$PSScriptRoot'."
}

$pluginSource = Join-Path (Split-Path -Parent $PSScriptRoot) "build\libs\GrindstoneEnchanter-1.0.0.jar"
$pluginDestination = Join-Path $PSScriptRoot "plugins\GrindstoneEnchanter-1.0.0.jar"
if (-not (Test-Path -LiteralPath $pluginSource)) {
    throw "Built plugin JAR was not found at '$pluginSource'. Run .\gradlew.bat build first."
}
Copy-Item -LiteralPath $pluginSource -Destination $pluginDestination -Force

Write-Host "Starting Paper 26.2 with GrindstoneEnchanter..." -ForegroundColor Green
Write-Host "Java: $java25Home"
Write-Host "Paper: $($paperJar.Name)"
Write-Host "Plugin: $([System.IO.Path]::GetFileName($pluginDestination))"

& $javaExe "-Xms2G" "-Xmx2G" "-jar" $paperJar.FullName "--nogui"
exit $LASTEXITCODE
