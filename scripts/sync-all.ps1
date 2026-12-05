<#
.SYNOPSIS
  Push the shared editor files from one branch into every version worktree.

.DESCRIPTION
  Runs sync-shared.ps1 inside each sibling worktree (..\versions\*), so a change
  made once in main reaches every Minecraft version you maintain.

  A worktree that has uncommitted edits inside the shared paths is skipped,
  because syncing would overwrite that work. Use -Force to overwrite anyway.

.EXAMPLE
  .\scripts\sync-all.ps1

.EXAMPLE
  .\scripts\sync-all.ps1 -DryRun
#>
[CmdletBinding()]
param(
    [string]$From = "main",
    [switch]$DryRun,
    [switch]$Force
)

$ErrorActionPreference = "Stop"

$sharedPrefixes = @(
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

$repo = Get-RepoRoot

# --- enumerate worktrees ------------------------------------------------------
$worktrees = @()
$currentPath = $null
foreach ($line in (& git -C $repo worktree list --porcelain)) {
    if ($line -match '^worktree (.+)$') {
        $currentPath = $Matches[1] -replace '/', '\'
        $worktrees += [pscustomobject]@{ Path = $currentPath; Branch = $null }
    }
    elseif ($line -match '^branch refs/heads/(.+)$') {
        $worktrees[-1].Branch = $Matches[1]
    }
}

$self = (Resolve-Path $repo).Path
$targets = $worktrees | Where-Object {
    $_.Branch -and $_.Branch.StartsWith("mc/") -and $_.Path -ne $self
}

if (-not $targets) {
    Write-Host "no version worktrees found under $((Split-Path $repo -Parent))\versions"
    return
}

$failed = 0
foreach ($target in $targets) {
    Write-Host ""
    Write-Host "=== $($target.Branch)  ($($target.Path))" -ForegroundColor Cyan

    # Run the *current* copy of sync-shared.ps1 (this worktree's), pointed at the
    # target; otherwise a version directory still running an older copy of the
    # script would sync by the old rules.
    $script = Join-Path $PSScriptRoot "sync-shared.ps1"
    if (-not (Test-Path $script)) {
        Write-Warning "sync-shared.ps1 not found next to sync-all.ps1"
        $failed++
        continue
    }

    $dirty = & git -C $target.Path status --short -- $sharedPrefixes
    if ($dirty -and -not $Force) {
        Write-Warning "uncommitted shared edits present; skipping (use -Force to overwrite)"
        $dirty | ForEach-Object { Write-Host "    $_" }
        $failed++
        continue
    }

    try {
        if ($DryRun) {
            & $script -Repo $target.Path -From $From -DryRun
        }
        else {
            & $script -Repo $target.Path -From $From -Commit
        }
    }
    catch {
        Write-Warning $_.Exception.Message
        $failed++
    }
}

Write-Host ""
if ($failed) {
    Write-Host "$failed worktree(s) need attention" -ForegroundColor Yellow
}
else {
    Write-Host "all version worktrees up to date" -ForegroundColor Green
}
