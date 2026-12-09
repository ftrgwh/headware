<#
.SYNOPSIS
  Drop a ready-to-use IntelliJ configuration into the current Headware checkout.

.DESCRIPTION
  .idea/ is git-ignored, so a fresh checkout starts with IntelliJ defaults
  (wrong Gradle JVM, no run configurations). This copies the portable parts of
  a known-good configuration from scripts/idea-template:

    misc.xml                 project SDK (25)
    gradle.xml               Gradle JVM (25)
    compiler.xml             bytecode target (25)
    runConfigurations/       "Minecraft 26.3" and "Minecraft 26.2"

  Existing files are kept unless -Force is given. workspace.xml and the .iml
  module files are deliberately not copied: they carry per-machine state and
  IntelliJ regenerates them.

.EXAMPLE
  cd D:\code\Headware
  .\scripts\idea-init.ps1

.EXAMPLE
  .\scripts\idea-init.ps1 -Force      # overwrite existing files (keeps workspace.xml)
#>
[CmdletBinding()]
param(
    [switch]$Force,
    [string]$Repo = ""
)

$ErrorActionPreference = "Stop"

function Get-RepoRoot {
    $dir = $PSScriptRoot
    while ($dir) {
        if (Test-Path (Join-Path $dir ".git")) { return $dir }
        $parent = Split-Path $dir -Parent
        if (-not $parent -or $parent -eq $dir) { break }
        $dir = $parent
    }
    throw "Could not find the git repository above $PSScriptRoot"
}

$repo = if ($Repo) { (Resolve-Path $Repo).Path } else { Get-RepoRoot }
$template = Join-Path $PSScriptRoot "idea-template"
$target = Join-Path $repo ".idea"

if (-not (Test-Path $template)) {
    throw "Missing $template"
}

New-Item -ItemType Directory -Force -Path (Join-Path $target "runConfigurations") | Out-Null

$copied = 0
$skipped = 0

Get-ChildItem -Path $template -Recurse -File | ForEach-Object {
    $relative = $_.FullName.Substring($template.Length)
    while ($relative.StartsWith('\') -or $relative.StartsWith('/')) {
        $relative = $relative.Substring(1)
    }
    $destination = Join-Path $target $relative
    $destinationDirectory = Split-Path $destination -Parent
    if (-not (Test-Path $destinationDirectory)) {
        New-Item -ItemType Directory -Force -Path $destinationDirectory | Out-Null
    }
    if ((Test-Path $destination) -and -not $Force) {
        Write-Host "  keep    $relative"
        $skipped++
        return
    }
    Copy-Item -LiteralPath $_.FullName -Destination $destination -Force
    Write-Host "  write   $relative"
    $copied++
}

Write-Host ""
Write-Host "IntelliJ config in $target  (written: $copied, kept: $skipped)"
Write-Host ""
Write-Host "Then in IntelliJ:" -ForegroundColor Cyan
Write-Host "  File > Open > $repo"
Write-Host "  wait for the Gradle import, then Run 'Minecraft 26.3' or 'Minecraft 26.2'"
Write-Host ""
Write-Host "If the JDK '25' is not registered in this IDE build, fix it once in"
Write-Host "  Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JVM"
