<#
.SYNOPSIS
  Pull the version-independent files from another branch (usually main).

.DESCRIPTION
  Only the parts of Headware that do not touch Minecraft classes are copied:
  the web editor, the built-in models, the language files, and the three Java
  classes that only use the JDK plus Gson (EarConfig, EarState, EditorServer).

  EarModel, EarRenderLayer, HeadwareClient and EditorCommand are deliberately
  excluded: they are the version-specific adapter and must be edited in place
  on each version branch.

.EXAMPLE
  .\scripts\sync-shared.ps1

.EXAMPLE
  .\scripts\sync-shared.ps1 -From main -Commit

.EXAMPLE
  # used by sync-all.ps1: sync some other worktree from this copy of the script
  .\scripts\sync-shared.ps1 -Repo D:\code\Customizable-ears\versions\26.2 -Commit
#>
[CmdletBinding()]
param(
    [string]$From = "main",
    [string]$Repo = "",
    [switch]$Commit,
    [switch]$DryRun
)

$ErrorActionPreference = "Stop"

$shared = @(
    "src/main/resources/assets/headware/web",
    "src/main/resources/assets/headware/ears",
    "src/main/resources/assets/headware/lang",
    "src/client/java/com/headware/client/EarConfig.java",
    "src/client/java/com/headware/client/EarState.java",
    "src/client/java/com/headware/client/EditorServer.java",
    "scripts",
    "docs"
)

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
    # Keep native stderr ("Already up to date", progress output) from turning
    # into a terminating error while ErrorActionPreference is Stop.
    $ErrorActionPreference = "Continue"
    $output = & git -C $Repo @Arguments 2>&1
    $code = $LASTEXITCODE
    if ($code -ne 0) {
        throw "git $($Arguments -join ' ') failed:`n$output"
    }
    return $output
}

$repo = if ($Repo) { (Resolve-Path $Repo).Path } else { Get-RepoRoot }

if (-not (& git -C $repo rev-parse --verify --quiet $From)) {
    throw "Branch '$From' does not exist in $repo"
}

$current = (& git -C $repo rev-parse --abbrev-ref HEAD).Trim()
Write-Host "syncing shared files from '$From' into '$current'"

if ($DryRun) {
    $shared | ForEach-Object { Write-Host "  would update $_" }
    return
}

Invoke-Git -Repo $repo -Arguments (@("checkout", $From, "--") + $shared) | Out-Null
Invoke-Git -Repo $repo -Arguments (@("add", "--") + $shared) | Out-Null

$staged = (& git -C $repo diff --cached --name-only) -join ""
if (-not $staged) {
    Write-Host "nothing to sync - already up to date"
    return
}

$status = (& git -C $repo status --short -- $shared) -join "`n"
Write-Host $status

if ($Commit) {
    Invoke-Git -Repo $repo -Arguments @(
        "commit", "-q", "-m", "sync: shared editor/web files from $From"
    ) | Out-Null
    Write-Host "committed"
}
else {
    Write-Host "review the diff, then commit (or re-run with -Commit)"
}
