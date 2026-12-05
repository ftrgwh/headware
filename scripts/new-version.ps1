<#
.SYNOPSIS
  Create a new Minecraft-version worktree for Headware.

.DESCRIPTION
  Clones the current repository state into ..\versions\<mc>, on a new branch
  mc/<mc>, and rewrites the three places that pin the target platform:
    - gradle.properties (minecraft_version, loader_version, fabric_version)
    - build.gradle       (loom plugin version, targetJavaVersion)
    - gradle/wrapper     (Gradle distribution version)

  The resulting folder is a full, independent project: its own run/ directory,
  its own IntelliJ project, and its own git branch. Nothing in the source tree
  is shared at runtime, so several versions can be launched at the same time.

.EXAMPLE
  .\scripts\new-version.ps1 1.21.8 -Java 21 -Loom 1.10 -Gradle 8.12

.EXAMPLE
  .\scripts\new-version.ps1 1.20.1 -Java 17 -Loom 1.7.4 -Gradle 8.8 -NoCommit
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true, Position = 0)]
    [string]$Mc,

    [string]$Java = "21",
    [string]$Loom = "",
    [string]$Gradle = "",
    [string]$Loader = "",
    [string]$FabricApi = "",
    [string]$From = "HEAD",
    [switch]$NoCommit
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

function Invoke-Git {
    param([string[]]$Arguments, [string]$Repo)
    # git writes progress ("Preparing worktree...") to stderr; do not let that
    # become a terminating error just because ErrorActionPreference is Stop.
    $ErrorActionPreference = "Continue"
    $output = & git -C $Repo @Arguments 2>&1
    $code = $LASTEXITCODE
    if ($code -ne 0) {
        throw "git $($Arguments -join ' ') failed:`n$output"
    }
    return $output
}

# Set-Content -Encoding utf8NoBOM only exists in PowerShell 7; Gradle cannot
# parse a properties file that starts with a BOM, so write raw UTF-8 via .NET.
function Write-TextFile {
    param([string]$Path, [string]$Text)
    $utf8 = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($Path, $Text, $utf8)
}

$repo = Get-RepoRoot
$root = Split-Path $repo -Parent
$destination = Join-Path (Join-Path $root "versions") $Mc
$branch = "mc/$Mc"

if (Test-Path $destination) {
    throw "$destination already exists. Remove it, or use a different version."
}

if ((& git -C $repo branch --list $branch)) {
    throw "Branch $branch already exists. Delete it first: git branch -D $branch"
}

Write-Host "repo        : $repo"
Write-Host "target mc   : $Mc"
Write-Host "worktree    : $destination"
Write-Host "branch      : $branch"

New-Item -ItemType Directory -Force -Path (Split-Path $destination -Parent) | Out-Null
Invoke-Git -Repo $repo -Arguments @("worktree", "add", $destination, "-b", $branch, $From) | Out-Null

# --- gradle.properties -------------------------------------------------------
$propertiesPath = Join-Path $destination "gradle.properties"
$properties = Get-Content -Raw -LiteralPath $propertiesPath
$properties = $properties -replace '(?m)^minecraft_version\s*=.*$', "minecraft_version=$Mc"
if ($Loader) {
    $properties = $properties -replace '(?m)^loader_version\s*=.*$', "loader_version=$Loader"
}
if ($FabricApi) {
    $properties = $properties -replace '(?m)^fabric_version\s*=.*$', "fabric_version=$FabricApi"
}
Write-TextFile -Path $propertiesPath -Text $properties

# --- build.gradle ------------------------------------------------------------
$buildPath = Join-Path $destination "build.gradle"
$build = Get-Content -Raw -LiteralPath $buildPath
if ($Loom) {
    $before = $build
    $build = $build -replace "id\s+'net\.fabricmc\.fabric-loom'\s+version\s+'[^']*'", `
        "id 'net.fabricmc.fabric-loom' version '$Loom'"
    if ($build -eq $before) {
        Write-Warning "Could not rewrite the loom plugin version in build.gradle; edit it by hand."
    }
}
$build = $build -replace 'targetJavaVersion\s*=\s*\d+', "targetJavaVersion = $Java"
Write-TextFile -Path $buildPath -Text $build

# --- gradle/wrapper/gradle-wrapper.properties --------------------------------
if ($Gradle) {
    $wrapperPath = Join-Path $destination "gradle/wrapper/gradle-wrapper.properties"
    $wrapper = Get-Content -Raw -LiteralPath $wrapperPath
    $updated = $wrapper -replace 'gradle-[0-9][0-9.]*-bin\.zip', "gradle-$Gradle-bin.zip"
    if ($updated -eq $wrapper) {
        Write-Warning "Could not rewrite the Gradle distribution in the wrapper; edit it by hand."
    }
    Write-TextFile -Path $wrapperPath -Text $updated
}

# --- commit ------------------------------------------------------------------
if (-not $NoCommit) {
    Invoke-Git -Repo $destination -Arguments @("add", "-A") | Out-Null
    Invoke-Git -Repo $destination -Arguments @(
        "commit", "-q", "-m", "port: target Minecraft $Mc"
    ) | Out-Null
    Write-Host "committed on $branch"
}

Write-Host ""
Write-Host "Next steps" -ForegroundColor Cyan
Write-Host "  1. Build it :  cd `"$destination`"; .\gradlew build"
Write-Host "  2. Fix APIs :  .\gradlew genSources, then port EarRenderLayer / EarModel"
Write-Host "  3. Run it   :  .\gradlew runClient  (then /ear in game)"
Write-Host ""
Write-Host "Shared editor files can be pulled in later with:"
Write-Host "  cd `"$destination`"; .\scripts\sync-shared.ps1"
