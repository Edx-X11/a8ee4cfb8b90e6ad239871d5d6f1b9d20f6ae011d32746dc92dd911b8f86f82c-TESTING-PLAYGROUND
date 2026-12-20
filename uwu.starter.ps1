Set-Location "C:\Users\wolfe\Documents\Games\Marshintine"
$logDir = "$env:USERPROFILE\Desktop\marshilogs"
New-Item -ItemType Directory -Force -Path $logDir | Out-Null
$latestLog = "$logDir\latest_run.log"

$env:JAVA_HOME = "C:\Users\wolfe\.jdks\jdk21.0.13_1"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
Get-Process java -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue

# 1. Auto-patch known builder typo in MarshintineItemRegistry.java
$regFile = "$PWD\src\main\java\xyz\etworks\marshintine\MarshintineItemRegistry.java"
if (Test-Path $regFile) {
    $raw = Get-Content $regFile -Raw
    if ($raw -match '\.maxStackOverride\(\d+\)') {
        Set-Content -Path $regFile -Value ($raw -replace '\.maxStackOverride\(\d+\)', '') -NoNewline
        Write-Host "[AUTOFIX] Patched MarshintineItemRegistry.java" -ForegroundColor Yellow
    }
}

# 2. Disable ensureAtlases() call in MarshintineGameApp.java & ImageIO.write overwrites
$appFile = "$PWD\src\main\java\xyz\etworks\marshintine\MarshintineGameApp.java"
if (Test-Path $appFile) {
    $appRaw = Get-Content $appFile -Raw
    if ($appRaw -match '(?m)^(\s*)(MarshintineAtlasGenerator\.ensureAtlases\([^\r\n]+)$') {
        $appRaw = $appRaw -replace '(?m)^(\s*)(MarshintineAtlasGenerator\.ensureAtlases\([^\r\n]+)$', '$1// DISABLED_BY_UWU: $2'
        Set-Content -Path $appFile -Value $appRaw -NoNewline
        Write-Host "[AUTOFIX] Disabled MarshintineAtlasGenerator.ensureAtlases() in MarshintineGameApp.java" -ForegroundColor Yellow
    }
}

Get-ChildItem "$PWD\src\main\java" -Recurse -Filter "*.java" | ForEach-Object {
    $javaRaw = Get-Content $_.FullName -Raw
    $updated = $javaRaw -replace '(?m)^(\s*)(ImageIO\.write\((terrain|tImg),[^\r\n]+)$', '$1// DISABLED_BY_UWU: $2'
    if ($updated -ne $javaRaw) {
        Set-Content -Path $_.FullName -Value $updated -NoNewline
        Write-Host "[AUTOFIX] Disabled terrain_atlas overwrite in $($_.Name)" -ForegroundColor Yellow
    }
}

# 3. Always restore master custom atlas to BOTH src\main\resources\textures and textures\
$masterAtlas = "$PWD\src\main\resources\textures\terrain_atlas_master.png"
$resAtlas    = "$PWD\src\main\resources\textures\terrain_atlas.png"
$rootAtlas   = "$PWD\textures\terrain_atlas.png"

New-Item -ItemType Directory -Force -Path "$PWD\textures" | Out-Null
if (Test-Path $masterAtlas) {
    Copy-Item $masterAtlas -Destination $resAtlas -Force
    Copy-Item $masterAtlas -Destination $rootAtlas -Force
    Write-Host "[SYNC] Restored custom terrain_atlas.png from master" -ForegroundColor Cyan
}

# 4. Build Java sources & resources
Write-Host "[AUTOFIX] Building Java sources & resources..." -ForegroundColor Cyan
./gradlew classes --no-daemon 2>&1 | Tee-Object -FilePath $latestLog
if ($LASTEXITCODE -ne 0) {
    Write-Host "[AUTOFIX] Build failed! Check $latestLog" -ForegroundColor Red
    exit 1
}

# 5. Launch with pinned LWJGL 3.3.6 jars
$lwjglBase = "C:\Users\wolfe\.gradle\caches\modules-2\files-2.1"
$jars = @(
    "$lwjglBase\org.lwjgl\lwjgl\3.3.6\9a29b6a22fc5184604b8cb434ee5d5ecc4bfcbee\lwjgl-3.3.6-natives-windows.jar",
    "$lwjglBase\org.lwjgl\lwjgl\3.3.6\ce7721d30cfaf47feaed10213e0c43eb55c49d68\lwjgl-3.3.6.jar",
    "$lwjglBase\org.lwjgl\lwjgl-egl\3.3.6\6842d0164e94dda0fb5ec1d55b67e69df7643f28\lwjgl-egl-3.3.6.jar",
    "$lwjglBase\org.lwjgl\lwjgl-glfw\3.3.6\7119f7d0eeb1e5502ff0ca71d2b4d47317da015\lwjgl-glfw-3.3.6.jar",
    "$lwjglBase\org.lwjgl\lwjgl-glfw\3.3.6\99ef08056feb9627f90425a4d2a22cd9fae8e39b\lwjgl-glfw-3.3.6-natives-windows.jar",
    "$lwjglBase\org.lwjgl\lwjgl-jawt\3.3.6\43299e222bd7db5e99254a8e620330954b73c2a6\lwjgl-jawt-3.3.6.jar",
    "$lwjglBase\org.lwjgl\lwjgl-opengl\3.3.6\18dc639ebc94aa5202c2157f7490d28997b697c5\lwjgl-opengl-3.3.6-natives-windows.jar",
    "$lwjglBase\org.lwjgl\lwjgl-opengl\3.3.6\ac2532612a4df374e9a9282bcf8ce2573018ebbb\lwjgl-opengl-3.3.6.jar",
    "$lwjglBase\org.lwjgl\lwjgl-vulkan\3.3.6\a403e0931b03b138854bb2ba9c48dab646cba6d8\lwjgl-vulkan-3.3.6.jar",
    "$lwjglBase\org.lwjglx\lwjgl3-awt\0.2.5\990a73c9233a6176369cc2f0871df83970c6f2a9\lwjgl3-awt-0.2.5.jar"
) -join ";"

$cp = "build\classes\java\main;build\resources\main;libs\rbis.jar;$jars"
java -cp "$cp" xyz.etworks.marshintine.MarshintineSafeLauncher 2>&1 | Tee-Object -FilePath $latestLog -Append
