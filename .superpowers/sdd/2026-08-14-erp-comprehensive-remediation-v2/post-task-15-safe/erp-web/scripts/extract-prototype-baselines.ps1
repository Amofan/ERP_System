param(
    [string]$ManifestPath = (Join-Path $PSScriptRoot '..\..\docs\audits\visual-baseline-manifest.json')
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$manifestFile = (Resolve-Path $ManifestPath).Path
$repositoryRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$webRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$manifest = Get-Content -Raw $manifestFile | ConvertFrom-Json
$sourcePath = Join-Path $repositoryRoot $manifest.source

if (-not (Test-Path $sourcePath)) {
    throw "Prototype source not found: $sourcePath"
}

$actualHash = (Get-FileHash $sourcePath -Algorithm SHA256).Hash
if ($actualHash -ne $manifest.sourceSha256) {
    throw "Prototype SHA-256 mismatch. Expected $($manifest.sourceSha256), got $actualHash."
}

$source = [System.Drawing.Bitmap]::FromFile($sourcePath)
try {
    if ($source.Width -ne $manifest.sourceSize.width -or $source.Height -ne $manifest.sourceSize.height) {
        throw "Prototype dimensions mismatch. Expected $($manifest.sourceSize.width)x$($manifest.sourceSize.height), got $($source.Width)x$($source.Height)."
    }

    $sourceDirectory = Join-Path $webRoot 'e2e\baselines\source'
    New-Item -ItemType Directory -Force $sourceDirectory | Out-Null

    foreach ($page in $manifest.pages) {
        $rect = [System.Drawing.Rectangle]::new(
            [int]$page.sourceRect.x,
            [int]$page.sourceRect.y,
            [int]$page.sourceRect.width,
            [int]$page.sourceRect.height
        )
        $sourceBounds = [System.Drawing.Rectangle]::new(0, 0, $source.Width, $source.Height)
        if (-not $sourceBounds.Contains($rect)) {
            throw "Source rectangle for $($page.name) falls outside the prototype."
        }

        $crop = $source.Clone($rect, $source.PixelFormat)
        try {
            $sourceCropPath = Join-Path $sourceDirectory "$($page.name).png"
            $crop.Save($sourceCropPath, [System.Drawing.Imaging.ImageFormat]::Png)

            foreach ($viewport in $manifest.viewports | Where-Object { $_.width -ne 390 }) {
                $targetWidth = [int]$viewport.width
                $targetHeight = [int]$viewport.height
                $viewportKey = "${targetWidth}x${targetHeight}"
                $referenceDirectory = Join-Path $webRoot "e2e\baselines\reference\$viewportKey"
                New-Item -ItemType Directory -Force $referenceDirectory | Out-Null

                $canvas = New-Object System.Drawing.Bitmap($targetWidth, $targetHeight)
                try {
                    $graphics = [System.Drawing.Graphics]::FromImage($canvas)
                    try {
                        $scale = [Math]::Max($targetWidth / $crop.Width, $targetHeight / $crop.Height)
                        $drawWidth = [int][Math]::Ceiling($crop.Width * $scale)
                        $drawHeight = [int][Math]::Ceiling($crop.Height * $scale)
                        $graphics.DrawImage($crop, 0, 0, $drawWidth, $drawHeight)
                    }
                    finally {
                        $graphics.Dispose()
                    }

                    $desktopReferencePath = Join-Path $referenceDirectory "$($page.name).png"
                    $canvas.Save($desktopReferencePath, [System.Drawing.Imaging.ImageFormat]::Png)
                }
                finally {
                    $canvas.Dispose()
                }
            }
        }
        finally {
            $crop.Dispose()
        }
    }
}
finally {
    $source.Dispose()
}

Write-Output "Generated $($manifest.pages.Count) source crops and $($manifest.pages.Count * 2) desktop references."
