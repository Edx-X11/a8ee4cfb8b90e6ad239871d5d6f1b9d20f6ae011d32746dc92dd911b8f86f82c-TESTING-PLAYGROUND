# Marshintine packaging for Windows (Alpha v0.1.11). Linux and macOS: packaging/package.sh.
#
#   powershell -ExecutionPolicy Bypass -File packaging\package.ps1              zip, exe and msi
#   powershell ... -File packaging\package.ps1 -Types app,zip                   only some outputs (app zip exe msi)
#   powershell ... -File packaging\package.ps1 -SkipBuild                       reuse the staged game and launcher
#
# Needs a JDK 21 (jlink, jpackage, jdeps) on PATH or in JAVA_HOME. The .exe and .msi installers need the WiX
# Toolset 3 (candle.exe, light.exe) on PATH; without it they are skipped and the zip is still made.
param([string[]]$Types = @("app", "zip", "exe", "msi"), [switch]$SkipBuild)
$ErrorActionPreference = "Stop"
if ($Types.Count -eq 1 -and $Types[0] -like "*,*") { $Types = $Types[0].Split(",") }   # "-Types app,zip" through powershell -File arrives as one string
$Root = Split-Path -Parent $PSScriptRoot
Set-Location $Root
if ($env:JAVA_HOME) { $env:PATH = "$env:JAVA_HOME\bin;$env:PATH" }
foreach ($t in "jlink", "jpackage", "jdeps") { if (-not (Get-Command $t -ErrorAction SilentlyContinue)) { throw "[PKG] $t not found: use a full JDK 21" } }

$Version = ((Select-String -Path build.gradle -Pattern "^version = '([^']+)'").Matches[0].Groups[1].Value)
$Work = "$Root\build\package"; $Dist = "$Root\build\dist"; $Icons = "$Root\packaging\icons"
$Name = "Marshintine"; $Vendor = "RBIndustries"
# Keep this GUID forever: it lets a newer MSI upgrade an older one in place.
$UpgradeUuid = "6f1b8a52-3c7e-4d39-9a0b-6c1e5d2f7a41"
New-Item -ItemType Directory -Force -Path $Work, $Dist | Out-Null

if (-not $SkipBuild) {
    $arm = $env:PROCESSOR_ARCHITECTURE -eq "ARM64"
    $nat = if ($arm) { "natives-windows-arm64" } else { "natives-windows" }
    & .\gradlew.bat --no-daemon stageGame "-PlwjglTargets=$nat"; if ($LASTEXITCODE -ne 0) { throw "[PKG] game build failed" }
    & .\gradlew.bat --no-daemon -p MarshLauncher stageLauncher; if ($LASTEXITCODE -ne 0) { throw "[PKG] launcher build failed" }
}
$Game = "$Work\game"; $Launcher = "$Root\MarshLauncher\build\package\launcher"
if (-not (Test-Path "$Game\lib\marshintine.jar")) { throw "[PKG] $Game\lib\marshintine.jar is missing" }
if (-not (Test-Path "$Launcher\marshlauncher.jar")) { throw "[PKG] $Launcher\marshlauncher.jar is missing" }

foreach ($d in "$Work\input", "$Work\runtime", "$Work\image") { if (Test-Path $d) { Remove-Item -Recurse -Force $d } }
New-Item -ItemType Directory -Force -Path "$Work\input" | Out-Null
Copy-Item -Recurse "$Launcher\*" "$Work\input\"
Copy-Item -Recurse $Game "$Work\input\game"
foreach ($f in "LICENSE", "EULA.md", "README.md") { if (Test-Path "$Root\$f") { Copy-Item "$Root\$f" "$Work\input\" } }   # v0.1.18: legal files ship inside

$Base = "java.base,java.desktop,java.logging,java.management,java.naming,java.net.http,java.scripting,jdk.crypto.ec,jdk.httpserver,jdk.unsupported,jdk.zipfs"
$jars = Get-ChildItem -Recurse "$Work\input" -Filter *.jar | ForEach-Object { $_.FullName }
$found = (& jdeps --multi-release 21 --ignore-missing-deps --print-module-deps @jars 2>$null)
$Mods = (($Base + "," + $found).Split(",") | Where-Object { $_ } | Sort-Object -Unique) -join ","
Write-Host "[PKG] runtime modules: $Mods"
& jlink --add-modules $Mods --strip-debug --no-header-files --no-man-pages --compress=zip-6 --output "$Work\runtime"
if ($LASTEXITCODE -ne 0) { throw "[PKG] jlink failed" }

$common = @("--name", $Name, "--app-version", $Version, "--vendor", $Vendor, "--description", "Marshintine - a Scottish Highlands sandbox", "--icon", "$Icons\marshintine.ico")
& jpackage --type app-image @common --input "$Work\input" --main-jar marshlauncher.jar --main-class xyz.etworks.marshlauncher.MarshLauncherApp `
    --runtime-image "$Work\runtime" --java-options "-Dfile.encoding=UTF-8" --dest "$Work\image"
if ($LASTEXITCODE -ne 0) { throw "[PKG] jpackage app-image failed" }
$Img = "$Work\image\$Name"
Write-Host "[PKG] app image: $Img"

if ($Types -contains "app") { if (Test-Path "$Dist\$Name") { Remove-Item -Recurse -Force "$Dist\$Name" }; Copy-Item -Recurse $Img "$Dist\$Name" }
if ($Types -contains "zip") {
    $zip = "$Dist\$Name-$Version-windows-x64.zip"; if (Test-Path $zip) { Remove-Item $zip }
    Compress-Archive -Path $Img -DestinationPath $zip; Write-Host "[PKG] $zip"
}
$wix = (Get-Command candle.exe -ErrorAction SilentlyContinue) -and (Get-Command light.exe -ErrorAction SilentlyContinue)
foreach ($t in "exe", "msi") {
    if ($Types -notcontains $t) { continue }
    if (-not $wix) { Write-Host "[PKG] skipped .$t`: install the WiX Toolset 3 (candle.exe, light.exe) and put it on PATH" -ForegroundColor Yellow; continue }
    & jpackage --type $t --app-image $Img @common --dest $Dist --win-menu --win-menu-group $Name --win-shortcut --win-dir-chooser --win-upgrade-uuid $UpgradeUuid --win-per-user-install --license-file "$Root\LICENSE"
    if ($LASTEXITCODE -ne 0) { throw "[PKG] jpackage $t failed" }
    Write-Host "[PKG] .$t in $Dist"
}
Write-Host "[PKG] done: $Dist"
