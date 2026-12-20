# Marshintine auto-setup (Windows PowerShell 5.1 or PowerShell 7).
# Gets everything a fresh PC or laptop needs to run Marshintine and MarshLauncher:
#   1. a Java 21 JDK (reuses one it finds, else winget Temurin 21, else the Adoptium zip into %USERPROFILE%\.jdks)
#   2. JAVA_HOME for your user account
#   3. the LWJGL 3.3.6 libraries (and FlatLaf for the launcher) from Maven Central into the Gradle cache layout,
#      exactly where uwu.starter.ps1 and MarshLauncher look for them
#   4. (OneDrive) pins the game folder to "Always keep on this device"
# Safe to run again: anything already present is left alone. Nothing in the game folder is changed or deleted.
#
#   .setup\setup.ps1              set everything up
#   .setup\setup.ps1 -Launch      ...then start MarshLauncher
#   .setup\setup.ps1 -NoPin       skip the OneDrive pin
param([switch]$Launch, [switch]$NoPin)

$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"   # Invoke-WebRequest is far faster without the progress bar
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$Game = Split-Path -Parent $PSScriptRoot
$Arch = if ($env:PROCESSOR_ARCHITECTURE -eq "ARM64" -or $env:PROCESSOR_ARCHITEW6432 -eq "ARM64") { "arm64" } else { "x64" }

function Say($m)  { Write-Host "[SETUP] $m" -ForegroundColor Magenta }
function Ok($m)   { Write-Host "  ok  $m" -ForegroundColor Green }
function Warn($m) { Write-Host "  !!  $m" -ForegroundColor Yellow }

Say "Marshintine setup - game folder: $Game ($Arch)"

# ---------------------------------------------------------------- 1. Java 21 JDK
function JdkMajor($dir) {
    $javac = Join-Path $dir "bin\javac.exe"; $java = Join-Path $dir "bin\java.exe"
    if (-not (Test-Path $javac) -or -not (Test-Path $java)) { return 0 }
    $rel = Join-Path $dir "release"
    if (Test-Path $rel) {
        $line = Select-String -Path $rel -Pattern '^JAVA_VERSION="(\d+)' | Select-Object -First 1
        if ($line) { return [int]$line.Matches[0].Groups[1].Value }
    }
    return 0
}

function FindJdk {
    $cands = @()
    if ($env:JAVA_HOME) { $cands += $env:JAVA_HOME }
    $cands += "$env:USERPROFILE\.jdks\jdk21.0.13_1"
    foreach ($root in @("$env:USERPROFILE\.jdks", "$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Java", "$env:ProgramFiles\Microsoft", "$env:ProgramFiles\Zulu")) {
        if (Test-Path $root) { $cands += (Get-ChildItem $root -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | ForEach-Object FullName) }
    }
    $onPath = Get-Command javac.exe -ErrorAction SilentlyContinue
    if ($onPath) { $cands += (Split-Path -Parent (Split-Path -Parent $onPath.Source)) }
    foreach ($c in $cands) { $m = JdkMajor $c; if ($m -ge 21 -and $m -le 25) { return $c } }
    return $null
}

Say "Looking for a Java 21-25 JDK..."
$jdk = FindJdk
if (-not $jdk) {
    $winget = Get-Command winget.exe -ErrorAction SilentlyContinue
    if ($winget) {
        Say "Installing Eclipse Temurin 21 JDK with winget (a Windows prompt may ask for permission)..."
        try { & winget install --id EclipseAdoptium.Temurin.21.JDK -e --silent --accept-package-agreements --accept-source-agreements | Out-Host } catch { Warn "winget failed: $_" }
        $jdk = FindJdk
    }
}
if (-not $jdk) {
    Say "Downloading the Temurin 21 JDK zip from Adoptium into $env:USERPROFILE\.jdks ..."
    $jdks = "$env:USERPROFILE\.jdks"; New-Item -ItemType Directory -Force -Path $jdks | Out-Null
    $aarch = if ($Arch -eq "arm64") { "aarch64" } else { "x64" }
    $zip = Join-Path $env:TEMP "temurin21.zip"
    Invoke-WebRequest -UseBasicParsing -Uri "https://api.adoptium.net/v3/binary/latest/21/ga/windows/$aarch/jdk/hotspot/normal/eclipse" -OutFile $zip
    $before = @(Get-ChildItem $jdks -Directory | ForEach-Object Name)
    Expand-Archive -Path $zip -DestinationPath $jdks -Force
    Remove-Item $zip -Force
    $new = Get-ChildItem $jdks -Directory | Where-Object { $before -notcontains $_.Name } | Select-Object -First 1
    if ($new) { $jdk = $new.FullName } else { $jdk = FindJdk }
}
if (-not $jdk) { throw "Could not find or install a Java 21 JDK. Install Temurin 21 JDK from adoptium.net, then run this again." }
Ok "JDK $(JdkMajor $jdk): $jdk"

if ($env:JAVA_HOME -ne $jdk) {
    [Environment]::SetEnvironmentVariable("JAVA_HOME", $jdk, "User")
    Ok "JAVA_HOME set for your account (new terminals will see it)"
}
$env:JAVA_HOME = $jdk; $env:PATH = "$jdk\bin;$env:PATH"

# uwu.starter.ps1 names C:\Users\wolfe\.jdks\jdk21.0.13_1 directly: on a PC where that is missing, point it at this JDK
$fixed = "$env:USERPROFILE\.jdks\jdk21.0.13_1"
if ($env:USERPROFILE -ieq "C:\Users\wolfe" -and -not (Test-Path $fixed) -and $jdk -ne $fixed) {
    New-Item -ItemType Directory -Force -Path (Split-Path $fixed) | Out-Null
    cmd /c mklink /J "`"$fixed`"" "`"$jdk`"" | Out-Null
    if (Test-Path $fixed) { Ok "linked $fixed -> $jdk (for uwu.starter.ps1)" } else { Warn "could not link $fixed; use MarshLauncher instead of uwu.starter.ps1" }
}

# ---------------------------------------------------------------- 2. LWJGL + FlatLaf into the Gradle cache
$gh = if ($env:GRADLE_USER_HOME) { $env:GRADLE_USER_HOME } else { "$env:USERPROFILE\.gradle" }
$cache = Join-Path $gh "caches\modules-2\files-2.1"
$natives = if ($Arch -eq "arm64") { "natives-windows-arm64" } else { "natives-windows" }
$libs = @(
    @("org.lwjgl", "lwjgl", "3.3.6", ""), @("org.lwjgl", "lwjgl", "3.3.6", $natives),
    @("org.lwjgl", "lwjgl-glfw", "3.3.6", ""), @("org.lwjgl", "lwjgl-glfw", "3.3.6", $natives),
    @("org.lwjgl", "lwjgl-opengl", "3.3.6", ""), @("org.lwjgl", "lwjgl-opengl", "3.3.6", $natives),
    @("org.lwjgl", "lwjgl-egl", "3.3.6", ""), @("org.lwjgl", "lwjgl-jawt", "3.3.6", ""), @("org.lwjgl", "lwjgl-vulkan", "3.3.6", ""),
    @("org.lwjglx", "lwjgl3-awt", "0.2.5", ""), @("com.formdev", "flatlaf", "3.5.4", "")
)
Say "Fetching libraries into $cache ..."
$sha = [Security.Cryptography.SHA1]::Create()
foreach ($l in $libs) {
    $g, $a, $v, $c = $l
    $file = if ($c) { "$a-$v-$c.jar" } else { "$a-$v.jar" }
    $dir = Join-Path $cache "$g\$a\$v"
    $have = if (Test-Path $dir) { Get-ChildItem $dir -Recurse -Filter $file -ErrorAction SilentlyContinue | Select-Object -First 1 } else { $null }
    if ($have) { Ok "$file (already there)"; continue }
    $url = "https://repo1.maven.org/maven2/$($g -replace '\.', '/')/$a/$v/$file"
    $tmp = Join-Path $env:TEMP $file
    try { Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $tmp } catch { Warn "could not download $file ($url): $_"; continue }
    $want = (Invoke-WebRequest -UseBasicParsing -Uri "$url.sha1").Content
    if ($want -is [byte[]]) { $want = [Text.Encoding]::ASCII.GetString($want) }
    $want = $want.Trim().Split(" ")[0].ToLower()
    $bytes = [IO.File]::ReadAllBytes($tmp)
    $got = ([BitConverter]::ToString($sha.ComputeHash($bytes)) -replace "-", "").ToLower()
    if ($got -ne $want) { Remove-Item $tmp -Force; Warn "$file failed its checksum - skipped"; continue }
    $hashDir = $got.TrimStart("0")          # Gradle names the folder by the SHA-1 without leading zeros
    $dest = Join-Path $dir $hashDir
    New-Item -ItemType Directory -Force -Path $dest | Out-Null
    Move-Item -Force $tmp (Join-Path $dest $file)
    Ok "$file"
}

# ---------------------------------------------------------------- 3. OneDrive: keep the game on this device
if (-not $NoPin -and $Game -match "OneDrive") {
    Say "Pinning the game folder to 'Always keep on this device' (OneDrive downloads it all now)..."
    try { & attrib.exe +P -U /S /D "$Game\*" | Out-Null; & attrib.exe +P -U "$Game" | Out-Null; Ok "pinned" } catch { Warn "could not pin: $_ (right-click the folder > Always keep on this device)" }
}

# ---------------------------------------------------------------- 4. check
Say "Checking..."
$jv = & "$jdk\bin\java.exe" -version 2>&1 | Select-Object -First 1
Ok "java: $jv"
if (Test-Path (Join-Path $Game "libs\rbis.jar")) { Ok "libs\rbis.jar present" } else { Warn "libs\rbis.jar is missing from the game folder (is OneDrive still syncing?)" }
if (Test-Path (Join-Path $Game "MarshLauncher\run-launcher.ps1")) { Ok "MarshLauncher found" } else { Warn "MarshLauncher folder not found next to .setup" }

Write-Host ""
Say "Done. Start the game with MarshLauncher\run-launcher.ps1 (or uwu.starter.ps1)."
if ($Launch) { Set-Location (Join-Path $Game "MarshLauncher"); & powershell -ExecutionPolicy Bypass -File ".\run-launcher.ps1" }
