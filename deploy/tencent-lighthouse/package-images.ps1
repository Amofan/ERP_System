[CmdletBinding()]
param(
    [Parameter(Mandatory)]
    [ValidatePattern('^[A-Za-z0-9][A-Za-z0-9._-]{0,63}$')]
    [string]$ReleaseTag
)

$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\\..')).Path
$artifacts = Join-Path $PSScriptRoot 'artifacts'
$backendImage = "erp-demo-backend:$ReleaseTag"
$frontendImage = "erp-demo-frontend:$ReleaseTag"
$archive = Join-Path $artifacts "erp-demo-images-$ReleaseTag.tar"
$checksum = "$archive.sha256"

& docker version --format '{{.Server.Version}}' | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Docker Desktop is not ready.' }

New-Item -ItemType Directory -Force -Path $artifacts | Out-Null
& docker build --tag $backendImage (Join-Path $repoRoot 'erp-server')
if ($LASTEXITCODE -ne 0) { throw 'Backend image build failed.' }

& docker build --tag $frontendImage (Join-Path $repoRoot 'erp-web')
if ($LASTEXITCODE -ne 0) { throw 'Frontend image build failed.' }

& docker save --output $archive $backendImage $frontendImage
if ($LASTEXITCODE -ne 0) { throw 'Docker image archive creation failed.' }

(Get-FileHash -Algorithm SHA256 $archive).Hash | Set-Content -NoNewline -Encoding ascii $checksum
Write-Host "Created $archive"
Write-Host "Created $checksum"
