# Windows version of update-mods.sh: puts the latest Midway Misc Mods release in the mods folder, with the
# Fabric API and Polymer versions it needs. If GitHub can't be reached, the mods already here stay as they are.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$tmp = Join-Path ([IO.Path]::GetTempPath()) ([Guid]::NewGuid())
New-Item -ItemType Directory $tmp | Out-Null
try {
  try {
    $list = (Invoke-WebRequest -UseBasicParsing 'https://github.com/evanda/midway-minecraft-mod/releases/latest/download/server-mods.txt').Content
    # PowerShell 7 returns a release asset (served as a binary file) as bytes, not text
    if ($list -is [byte[]]) { $list = [Text.Encoding]::UTF8.GetString($list) }
  } catch { Write-Host "Couldn't get the latest release list from GitHub. Keeping the mods already here."; exit 0 }
  $entries = $list -split "`n" | Where-Object { $_.Trim() } | ForEach-Object { $n, $u = $_.Trim() -split ' ', 2; [pscustomobject]@{ Name = $n; Url = $u } }
  # every line must be a plain jar file name and an https address; anything else means the list is damaged
  $bad = $entries | Where-Object { $_.Name -notmatch '^[A-Za-z0-9][A-Za-z0-9._+-]*\.jar$' -or "$($_.Url)" -notmatch '^https://\S+$' }
  if ($bad) { Write-Host "The release list has a line this script doesn't understand. Keeping the mods already here."; exit 0 }
  New-Item -ItemType Directory -Force mods | Out-Null
  $new = $entries | Where-Object { -not (Test-Path (Join-Path mods $_.Name)) }
  if (-not $new) { Write-Host 'Mods are already the latest release.'; exit 0 }
  # server-mods.sha256 (sha256sum format) holds the hash of every jar the release was built and tested with.
  # Releases before it existed (2.2.0 and earlier) have none: their jars are used unchecked, with a warning.
  $sums = $null
  try {
    $text = (Invoke-WebRequest -UseBasicParsing 'https://github.com/evanda/midway-minecraft-mod/releases/latest/download/server-mods.sha256').Content
    if ($text -is [byte[]]) { $text = [Text.Encoding]::UTF8.GetString($text) }
    $sums = @{}
    foreach ($line in ($text -split "`n")) {
      if ($line.Trim() -match '^([0-9A-Fa-f]{64}) [ *](\S+)$') { $sums[$Matches[2]] = $Matches[1].ToLowerInvariant() }
    }
  } catch {
    $code = 0
    if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode }
    if ($code -ne 404) { Write-Host "Couldn't get the release's checksum file from GitHub. Keeping the mods already here."; exit 0 }
    Write-Host "Warning: this release has no checksum file (server-mods.sha256), so downloads can't be checked."
  }
  try { foreach ($e in $new) { Invoke-WebRequest -UseBasicParsing $e.Url -OutFile (Join-Path $tmp $e.Name) } }
  catch { Write-Host "Couldn't download the new mods. Keeping the mods already here."; exit 0 }
  if ($null -ne $sums) {
    foreach ($e in $new) {
      $got = (Get-FileHash -Algorithm SHA256 (Join-Path $tmp $e.Name)).Hash.ToLowerInvariant()
      if (-not $sums.ContainsKey($e.Name) -or $sums[$e.Name] -ne $got) {
        Write-Host "$($e.Name) doesn't match the release's checksum. Keeping the mods already here."; exit 0
      }
    }
  }
  # move the new jars in first, so a failed move stops the script before any old jar is gone
  foreach ($e in $new) { Move-Item (Join-Path $tmp $e.Name) (Join-Path mods $e.Name) }
  # then remove older copies of the same mods (anything the list doesn't name); anything else in mods\ is left alone
  $keep = $entries | ForEach-Object { $_.Name }
  foreach ($p in 'midway-misc-mods-', 'ligand-lab-', 'heat-treat-', 'fabric-api-', 'polymer-') {
    Get-ChildItem mods -Filter "$p*.jar" | Where-Object { $keep -notcontains $_.Name } | Remove-Item -ErrorAction SilentlyContinue
  }
  Write-Host 'Mods updated to the latest release.'
} finally { Remove-Item -Recurse -Force $tmp -ErrorAction SilentlyContinue }
