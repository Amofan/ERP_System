$ErrorActionPreference = 'Stop'

Add-Type -AssemblyName System.Drawing

$root = (Resolve-Path '.').Path
$outputRoot = Join-Path $root '.superpowers\sdd\2026-08-14-erp-comprehensive-remediation-v2'
$pages = @(
    'dashboard',
    'sales-orders',
    'purchase-orders',
    'inventory-list',
    'production-orders',
    'finance-receivables',
    'reports-sales',
    'customers',
    'suppliers',
    'system-users'
)

function New-ContactSheet {
    param(
        [Parameter(Mandatory)] [string] $InputDirectory,
        [Parameter(Mandatory)] [string] $OutputPath,
        [Parameter(Mandatory)] [int] $Columns,
        [Parameter(Mandatory)] [int] $ThumbWidth
    )

    $items = foreach ($name in $pages) {
        $path = Join-Path $InputDirectory "$name.png"
        if (-not (Test-Path -LiteralPath $path)) {
            throw "Missing screenshot: $path"
        }
        $image = [System.Drawing.Image]::FromFile($path)
        [pscustomobject]@{ Name = $name; Path = $path; Image = $image }
    }

    try {
        $labelHeight = 30
        $gap = 14
        $thumbHeight = [int][Math]::Round($ThumbWidth * $items[0].Image.Height / $items[0].Image.Width)
        $rows = [int][Math]::Ceiling($items.Count / $Columns)
        $canvasWidth = $gap + $Columns * ($ThumbWidth + $gap)
        $canvasHeight = $gap + $rows * ($labelHeight + $thumbHeight + $gap)
        $canvas = New-Object System.Drawing.Bitmap($canvasWidth, $canvasHeight)
        $graphics = [System.Drawing.Graphics]::FromImage($canvas)
        $graphics.Clear([System.Drawing.Color]::FromArgb(242, 244, 247))
        $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $font = New-Object System.Drawing.Font('Arial', 11, [System.Drawing.FontStyle]::Bold)
        $brush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(16, 24, 40))

        try {
            for ($index = 0; $index -lt $items.Count; $index++) {
                $column = $index % $Columns
                $row = [int][Math]::Floor($index / $Columns)
                $x = $gap + $column * ($ThumbWidth + $gap)
                $y = $gap + $row * ($labelHeight + $thumbHeight + $gap)
                $graphics.DrawString($items[$index].Name, $font, $brush, $x, $y)
                $graphics.DrawImage($items[$index].Image, $x, $y + $labelHeight, $ThumbWidth, $thumbHeight)
            }
            $canvas.Save($OutputPath, [System.Drawing.Imaging.ImageFormat]::Png)
        }
        finally {
            $brush.Dispose()
            $font.Dispose()
            $graphics.Dispose()
            $canvas.Dispose()
        }
    }
    finally {
        foreach ($item in $items) {
            $item.Image.Dispose()
        }
    }
}

New-ContactSheet -InputDirectory (Join-Path $root 'erp-web\test-results\visual\actual\1600x900') -OutputPath (Join-Path $outputRoot 'task-14-controller-actual-1600x900-contact-sheet.png') -Columns 2 -ThumbWidth 520
New-ContactSheet -InputDirectory (Join-Path $root 'erp-web\test-results\visual\actual\1920x1080') -OutputPath (Join-Path $outputRoot 'task-14-controller-actual-1920x1080-contact-sheet.png') -Columns 2 -ThumbWidth 520
New-ContactSheet -InputDirectory (Join-Path $root 'erp-web\test-results\visual\actual\390x844') -OutputPath (Join-Path $outputRoot 'task-14-controller-actual-390x844-contact-sheet.png') -Columns 5 -ThumbWidth 195
New-ContactSheet -InputDirectory (Join-Path $root 'erp-web\e2e\baselines\reference\390x844') -OutputPath (Join-Path $outputRoot 'task-14-controller-reference-390x844-contact-sheet.png') -Columns 5 -ThumbWidth 195
