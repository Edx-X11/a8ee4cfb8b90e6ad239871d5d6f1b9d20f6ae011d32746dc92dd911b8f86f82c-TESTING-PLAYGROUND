# Marshintine server setup - Windows (Alpha v0.1.167).
#
# Right-click > Run with PowerShell, or:  powershell -ExecutionPolicy Bypass -File setup-server.ps1
#
# Downloads the newest Marshintine server from GitHub, asks a few questions in one window, writes the settings file
# and can install the optional RbiJS module for JavaScript plugins. Run it again on the same folder to update the
# server: your settings, realms and plugins stay.
$ErrorActionPreference = 'Stop'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.Drawing
[System.Windows.Forms.Application]::EnableVisualStyles()

$Repo  = 'Edx-X11/a8ee4cfb8b90e6ad239871d5d6f1b9d20f6ae011d32746dc92dd911b8f86f82c-TESTING-PLAYGROUND'
$Api   = "https://api.github.com/repos/$Repo/releases?per_page=15"
$Maven = 'https://repo1.maven.org/maven2'
$Title = 'Marshintine Server Setup'
$RbiJsJars = @(
  'org.graalvm.polyglot:polyglot:24.1.1', 'org.graalvm.sdk:collections:24.1.1', 'org.graalvm.sdk:nativeimage:24.1.1',
  'org.graalvm.sdk:word:24.1.1', 'org.graalvm.truffle:truffle-api:24.1.1', 'org.graalvm.js:js-language:24.1.1',
  'org.graalvm.regex:regex:24.1.1', 'org.graalvm.shadowed:icu4j:24.1.1')

function Say($text, $icon = 'Information') { [void][System.Windows.Forms.MessageBox]::Show($text, $Title, 'OK', $icon) }
function Fail($text) { Say "Setup stopped: $text" 'Error'; exit 1 }

# ---- Java 21 ----
$java = 'java'
if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\java.exe")) { $java = "$env:JAVA_HOME\bin\java.exe" }
$javaOk = $false
try { $v = (& $java -version 2>&1 | Out-String); if ($v -match 'version "(\d+)') { $javaOk = [int]$Matches[1] -ge 21 } } catch { }
if (-not $javaOk) {
  $r = [System.Windows.Forms.MessageBox]::Show("Java 21 or newer is needed.`n`nInstall Eclipse Temurin 21 now with winget?", $Title, 'YesNo', 'Question')
  if ($r -ne 'Yes') { Fail 'Java 21 is needed. Get it from https://adoptium.net and run setup again.' }
  try { winget install --id EclipseAdoptium.Temurin.21.JRE -e --accept-package-agreements --accept-source-agreements | Out-Host }
  catch { Fail 'winget could not install Java. Get it from https://adoptium.net and run setup again.' }
  Say 'Java was installed. Run setup again (a new window picks up the new Java).'
  exit 0
}

# ---- the window ----
$f = New-Object System.Windows.Forms.Form
$f.Text = $Title; $f.Width = 560; $f.Height = 670; $f.StartPosition = 'CenterScreen'; $f.FormBorderStyle = 'FixedDialog'; $f.MaximizeBox = $false
$f.Font = New-Object System.Drawing.Font('Segoe UI', 9)
$y = 14
function Row($label, $control) {
  $l = New-Object System.Windows.Forms.Label; $l.Text = $label; $l.Left = 16; $l.Top = $script:y + 3; $l.Width = 170
  $control.Left = 190; $control.Top = $script:y; $control.Width = 330
  $f.Controls.Add($l); $f.Controls.Add($control); $script:y += 32; return $control
}
function Text($label, $value) { $t = New-Object System.Windows.Forms.TextBox; $t.Text = $value; return (Row $label $t) }
function Pick($label, $items, $value) { $c = New-Object System.Windows.Forms.ComboBox; $c.DropDownStyle = 'DropDownList'; [void]$c.Items.AddRange($items); $c.SelectedItem = $value; return (Row $label $c) }
function Tick($label, $on) { $c = New-Object System.Windows.Forms.CheckBox; $c.Text = $label; $c.Checked = $on; $c.Left = 190; $c.Top = $script:y; $c.Width = 340; $f.Controls.Add($c); $script:y += 26; return $c }

$tDest  = Text 'Folder' (Join-Path $env:USERPROFILE 'MarshintineServer')
$cChan  = Pick 'Builds' @('release', 'nightly') 'release'
$tName  = Text 'Server name' 'A Marshintine Server'
$tRealm = Text 'Realm (world) name' 'Server Realm'
$tSeed  = Text 'Seed (empty: random)' ''
$cType  = Pick 'World type' @('default', 'superflat', 'skyblock', 'deep_cavern', 'amplified_crags') 'default'
$cDiff  = Pick 'Difficulty' @('peaceful', 'easy', 'normal', 'hard') 'normal'
$tMax   = Text 'Most players (1-64)' '8'
$tPort  = Text 'Port' '48320'
$tOp    = Text 'Your name or UUID (operator)' ''
$tMem   = Text 'Memory (e.g. 2G, 4G)' '2G'
$xOpen  = Tick 'Let anyone join as a visitor' $false
$xWl    = Tick 'Use a whitelist (only listed players)' $false
$xUpnp  = Tick 'Open the port on the router automatically (UPnP)' $true
$xAuto  = Tick 'Download new versions by themselves' $false
$xJs    = Tick 'Install RbiJS for JavaScript plugins (about 30 MB)' $false
$xEula  = Tick 'I agree to the Marshintine EULA (EULA.md)' $false
$xStart = Tick 'Start the server when setup is done' $true

$ok = New-Object System.Windows.Forms.Button; $ok.Text = 'Set up'; $ok.Left = 330; $ok.Top = $y + 10; $ok.Width = 90; $ok.DialogResult = 'OK'
$no = New-Object System.Windows.Forms.Button; $no.Text = 'Cancel'; $no.Left = 430; $no.Top = $y + 10; $no.Width = 90; $no.DialogResult = 'Cancel'
$f.Controls.Add($ok); $f.Controls.Add($no); $f.AcceptButton = $ok; $f.CancelButton = $no
if ($f.ShowDialog() -ne 'OK') { exit 0 }

$dest = $tDest.Text.Trim()
$first = -not (Test-Path (Join-Path $dest 'marshintine_server_properties.prop'))
if ($first -and -not $xEula.Checked) { Fail 'the EULA must be accepted to run a server.' }
if ($tMem.Text -notmatch '^\d+[MGmg]$') { Fail 'memory looks like 2G or 4096M.' }
New-Item -ItemType Directory -Force -Path $dest | Out-Null

# ---- download ----
$headers = @{ 'User-Agent' = 'Marshintine-Setup'; 'Accept' = 'application/vnd.github+json' }
try { $rels = Invoke-RestMethod -Uri $Api -Headers $headers } catch { Fail 'could not reach GitHub.' }
$asset = $null; $ver = $null
foreach ($r in $rels) {
  if ($r.draft) { continue }
  $nightly = $r.prerelease -or ($r.tag_name -match 'nightly')
  if ($nightly -and $cChan.SelectedItem -ne 'nightly') { continue }
  $a = $r.assets | Where-Object { $_.name -like 'marshintine-server-*.zip' } | Select-Object -First 1
  if ($a) { $asset = $a; $ver = $r.tag_name; break }
}
if (-not $asset) { Fail 'no server download was found on the releases page.' }
$tmp = Join-Path ([IO.Path]::GetTempPath()) ('marshsetup-' + [guid]::NewGuid())
New-Item -ItemType Directory -Path $tmp | Out-Null
try {
  $zip = Join-Path $tmp 'server.zip'
  Invoke-WebRequest -Uri $asset.browser_download_url -OutFile $zip -Headers $headers -UseBasicParsing
  Expand-Archive -Path $zip -DestinationPath (Join-Path $tmp 'x') -Force
  $src = Join-Path $tmp 'x\headlessmarshintine'; if (-not (Test-Path $src)) { $src = Join-Path $tmp 'x' }
  Get-ChildItem -Path $src -Recurse -File | ForEach-Object {
    $rel = $_.FullName.Substring($src.Length + 1)
    if ($rel -eq 'marshintine_server_properties.prop' -or $rel -like 'realms\*' -or $rel -like 'plugins\*' -or $rel -like 'server\*') { return }
    $to = Join-Path $dest $rel
    New-Item -ItemType Directory -Force -Path (Split-Path $to) | Out-Null
    Copy-Item -LiteralPath $_.FullName -Destination $to -Force
  }
} finally { Remove-Item -Recurse -Force $tmp -ErrorAction SilentlyContinue }

Set-Location $dest
if ($first) {
  $args2 = @('-Djava.awt.headless=true', '-cp', 'lib\*', 'xyz.etworks.marshintine.MarshintineSafeLauncher', '--server', '--portable', '--write-config',
    '--realm', $tRealm.Text, '--world-type', $cType.SelectedItem, '--difficulty', $cDiff.SelectedItem, '--max-players', $tMax.Text, '--port', $tPort.Text, '--server-name', $tName.Text)
  if ($tSeed.Text) { $args2 += @('--seed', $tSeed.Text) }
  if ($tOp.Text) { $args2 += @('--op', $tOp.Text) }
  if ($xOpen.Checked) { $args2 += '--open' }
  if ($xWl.Checked) { $args2 += '--whitelist' }
  if (-not $xUpnp.Checked) { $args2 += '--no-upnp' }
  if ($xAuto.Checked) { $args2 += @('--auto-update', 'download') }
  & $java @args2 | Out-Null
}
Set-Content -Path 'memory.env' -Value ('MARSHINTINE_MEMORY=' + $tMem.Text) -Encoding ascii

if ($xJs.Checked -and -not (Test-Path 'rbijs')) {
  New-Item -ItemType Directory -Path 'rbijs' | Out-Null
  foreach ($j in $RbiJsJars) {
    $g, $a, $v = $j.Split(':')
    $url = "$Maven/$($g.Replace('.', '/'))/$a/$v/$a-$v.jar"
    try { Invoke-WebRequest -Uri $url -OutFile "rbijs\$a-$v.jar" -UseBasicParsing } catch { Say "Could not download $a; JavaScript plugins will wait until RbiJS is installed." 'Warning' }
  }
}

if ($xStart.Checked) { Start-Process -FilePath (Join-Path $dest 'start-server.bat') -WorkingDirectory $dest }
else { Say "Marshintine server $ver is ready in $dest.`nStart it with start-server.bat." }
