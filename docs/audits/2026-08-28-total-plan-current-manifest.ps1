[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'

$repositoryRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$outputPath = Join-Path $PSScriptRoot '2026-08-28-total-plan-current-file-manifest.txt'
$excludedDirectoryNames = @(
    'node_modules',
    'target',
    'dist',
    'test-results',
    'playwright-report',
    'artifacts',
    'coverage',
    '.superpowers',
    'backups',
    'dumps'
)
$sourceRoots = @('docs', 'erp-web', 'erp-server', 'sql')
$rootFiles = @('README.md', 'docker-compose.yml', '.env.example', '.gitignore')
$generatedAuditArtifacts = @(
    'docs/audits/2026-08-28-total-plan-current-file-manifest.txt',
    'docs/audits/2026-08-28-total-plan-current-baseline.md',
    'docs/audits/2026-08-28-total-plan-scan-results.md',
    'docs/audits/2026-08-28-literal-total-plan-verification.md'
)

function Test-ExcludedPath {
    param([Parameter(Mandatory)][System.IO.FileInfo]$File)

    $relativePath = $File.FullName.Substring($repositoryRoot.Length).TrimStart('\', '/')
    $segments = $relativePath -split '[\\/]'
    return @($segments | Where-Object { $excludedDirectoryNames -contains $_ }).Count -gt 0
}

function Get-RelativeManifestPath {
    param([Parameter(Mandatory)][System.IO.FileInfo]$File)

    return (($File.FullName.Substring($repositoryRoot.Length).TrimStart('\', '/')) -replace '\\', '/')
}

$candidateFiles = foreach ($sourceRoot in $sourceRoots) {
    $sourcePath = Join-Path $repositoryRoot $sourceRoot
    if (-not (Test-Path -LiteralPath $sourcePath -PathType Container)) {
        throw "Required source root is missing: $sourceRoot"
    }

    Get-ChildItem -LiteralPath $sourcePath -Recurse -File -Force |
        Where-Object { -not (Test-ExcludedPath $_) }
}

$rootConfigurationFiles = foreach ($rootFile in $rootFiles) {
    $rootPath = Join-Path $repositoryRoot $rootFile
    if (-not (Test-Path -LiteralPath $rootPath -PathType Leaf)) {
        throw "Required root configuration file is missing: $rootFile"
    }

    Get-Item -LiteralPath $rootPath
}

$candidateFiles = @($candidateFiles) + @($rootConfigurationFiles)

# Exclude generated evidence outputs so their own timestamps, hashes, and summaries
# do not make the current source manifest self-referential.
$manifestLines = $candidateFiles |
    Where-Object {
        $relativePath = Get-RelativeManifestPath $_
        $generatedAuditArtifacts -notcontains $relativePath
    } |
    Sort-Object FullName -Unique |
    ForEach-Object {
        $relativePath = Get-RelativeManifestPath $_
        $hash = (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
        '{0}{1}{2}{1}{3}' -f $relativePath, [char]9, $_.Length, $hash
    } |
    Sort-Object

$utf8WithoutBom = [System.Text.UTF8Encoding]::new($false)
$content = if ($manifestLines.Count -gt 0) {
    ($manifestLines -join [Environment]::NewLine) + [Environment]::NewLine
} else {
    ''
}
[System.IO.File]::WriteAllText($outputPath, $content, $utf8WithoutBom)

Write-Output ('Manifest entries: {0}' -f $manifestLines.Count)
