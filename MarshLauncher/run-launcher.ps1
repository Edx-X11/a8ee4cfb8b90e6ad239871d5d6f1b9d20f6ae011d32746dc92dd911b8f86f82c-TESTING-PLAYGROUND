# MarshLauncher without Gradle: builds build/libs/marshlauncher.jar with the JDK if it is missing or older than the
# sources, then starts it (with FlatLaf from the Gradle cache when it is there). Any JDK 21-25.
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
$bin = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin" } else { "" }
function Tool($n) { if ($bin) { Join-Path $bin "$n.exe" } else { $n } }
$jar = "build\libs\marshlauncher.jar"
$src = Get-ChildItem "src\main\java" -Recurse -Filter "*.java"
$newest = ($src | Measure-Object -Property LastWriteTime -Maximum).Maximum
if (-not (Test-Path $jar) -or (Get-Item $jar).LastWriteTime -lt $newest) {
    Write-Host "[LAUNCHER] Compiling MarshLauncher..." -ForegroundColor Cyan
    Remove-Item -Recurse -Force "build\launcher-classes" -ErrorAction SilentlyContinue
    New-Item -ItemType Directory -Force -Path "build\launcher-classes", "build\libs" | Out-Null
    & (Tool "javac") --release 21 -encoding UTF-8 -nowarn -d "build\launcher-classes" ($src | ForEach-Object { $_.FullName })
    if ($LASTEXITCODE -ne 0) { Write-Host "[LAUNCHER] Compile failed" -ForegroundColor Red; exit 1 }
    if (Test-Path "src\main\resources") { Copy-Item -Recurse -Force "src\main\resources\*" "build\launcher-classes\" }   # the hero art
    & (Tool "jar") --create --file $jar --main-class xyz.etworks.marshlauncher.MarshLauncherApp -C "build\launcher-classes" .
}
$cp = $jar
$gh = if ($env:GRADLE_USER_HOME) { $env:GRADLE_USER_HOME } else { Join-Path $env:USERPROFILE ".gradle" }
$flat = Get-ChildItem (Join-Path $gh "caches\modules-2\files-2.1\com.formdev\flatlaf") -Recurse -Filter "flatlaf-*.jar" -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -match '^flatlaf-[0-9.]+\.jar$' } | Sort-Object { [version]($_.Name -replace '^flatlaf-|\.jar$', '') } -Descending | Select-Object -First 1
if ($flat) { $cp = "$cp;$($flat.FullName)" }
& (Tool "java") -cp $cp xyz.etworks.marshlauncher.MarshLauncherApp @args
