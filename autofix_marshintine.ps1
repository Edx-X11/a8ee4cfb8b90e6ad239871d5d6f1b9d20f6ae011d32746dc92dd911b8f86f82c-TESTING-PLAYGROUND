Set-Location "C:\Users\wolfe\Documents\Games\Marshintine"
$logDir = "$env:USERPROFILE\Desktop\marshilogs"
New-Item -ItemType Directory -Force -Path $logDir | Out-Null
$stamp = Get-Date -Format "yyyy-MM-dd_HH-mm-ss"
$latestLog = "$logDir\latest_run.log"

$env:JAVA_HOME = "C:\Users\wolfe\.jdks\jdk21.0.13_1"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
Get-Process java -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue

# Only invoke Gradle if any .java file is newer than MarshintineGameApp.class
$classFile = "$PWD\build\classes\java\main\xyz\etworks\marshintine\MarshintineGameApp.class"
$needsCompile = -not (Test-Path $classFile)
if (-not $needsCompile) {
    $classTime = (Get-Item $classFile).LastWriteTime
    $newerSrc = Get-ChildItem "$PWD\src\main\java" -Recurse -Filter "*.java" | Where-Object { $_.LastWriteTime -gt $classTime }
    if ($newerSrc) { $needsCompile = $true }
}

if ($needsCompile) {
    Write-Host "[AUTOFIX] Compiling updated Java sources..." -ForegroundColor Cyan
    ./gradlew compileJava --no-daemon 2>&1 | Tee-Object -FilePath $latestLog
    if ($LASTEXITCODE -ne 0) {
        Write-Host "[AUTOFIX] Compile failed! Check $latestLog" -ForegroundColor Red
        exit 1
    }
} else {
    Write-Host "[AUTOFIX] Classes up-to-date - instant launch!" -ForegroundColor Green
}

$jars = (Get-ChildItem "$env:USERPROFILE\.gradle\caches\modules-2\files-2.1" -Recurse -Filter "*.jar" | Where-Object { $_.FullName -match "lwjgl|joml|gson|slf4j" } | Select-Object -ExpandProperty FullName) -join ";"
$cp = "build\classes\java\main;build\resources\main;$jars"
java -cp "$cp" xyz.etworks.marshintine.MarshintineSafeLauncher 2>&1 | Tee-Object -FilePath $latestLog -Append