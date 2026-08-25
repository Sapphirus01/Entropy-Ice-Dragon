param(
    [Parameter(Mandatory = $false)]
    [string]$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..\..")).Path
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

function Color([string]$Hex) {
    return [Drawing.ColorTranslator]::FromHtml($Hex)
}

function AlphaColor([string]$Hex, [int]$Alpha) {
    $base = Color $Hex
    $safeAlpha = [math]::Max(0, [math]::Min(255, $Alpha))
    return [Drawing.Color]::FromArgb($safeAlpha, $base.R, $base.G, $base.B)
}

function New-FacetedAtlas {
    param(
        [Parameter(Mandatory = $true)][string]$Path,
        [Parameter(Mandatory = $true)][int]$Size,
        [Parameter(Mandatory = $true)][string[]]$Palette,
        [Parameter(Mandatory = $false)][switch]$EntropyBands,
        [Parameter(Mandatory = $false)][switch]$GoldAccents,
        [Parameter(Mandatory = $false)][string]$BandDark = "#7624C8",
        [Parameter(Mandatory = $false)][string]$BandBright = "#E34DEB",
        [Parameter(Mandatory = $false)][int]$BaseAlpha = 178,
        [Parameter(Mandatory = $false)][int]$HighlightAlpha = 232
    )

    $directory = Split-Path -Parent $Path
    New-Item -ItemType Directory -Path $directory -Force | Out-Null
    $bitmap = [Drawing.Bitmap]::new($Size, $Size, [Drawing.Imaging.PixelFormat]::Format32bppArgb)
    try {
        $colors = @()
        for ($i = 0; $i -lt $Palette.Count; $i++) {
            $blend = if ($Palette.Count -le 1) { 0.0 } else { $i / [double]($Palette.Count - 1) }
            $alpha = [int][math]::Round($BaseAlpha + ($HighlightAlpha - $BaseAlpha) * $blend)
            $colors += AlphaColor $Palette[$i] $alpha
        }
        for ($y = 0; $y -lt $Size; $y++) {
            for ($x = 0; $x -lt $Size; $x++) {
                $facet = (([math]::Floor($x / 4) + [math]::Floor($y / 5)) % 3)
                $index = if ((($x + $y * 2) % 13) -eq 0) { 3 } elseif ($facet -eq 0) { 1 } else { 0 }
                $bitmap.SetPixel($x, $y, $colors[$index])
            }
        }

        $graphics = [Drawing.Graphics]::FromImage($bitmap)
        try {
            $graphics.SmoothingMode = [Drawing.Drawing2D.SmoothingMode]::None
            $graphics.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
            $graphics.PixelOffsetMode = [Drawing.Drawing2D.PixelOffsetMode]::Half
            $brushHighlight = [Drawing.SolidBrush]::new($colors[3])
            $brushBright = [Drawing.SolidBrush]::new($colors[4])
            try {
                $graphics.FillRectangle($brushHighlight, 1, 1, [math]::Max(2, [math]::Floor($Size / 3)), 2)
                $graphics.FillRectangle($brushBright, 2, [math]::Floor($Size / 2), [math]::Max(2, [math]::Floor($Size / 2)), 2)
                for ($offset = 4; $offset -lt $Size; $offset += 12) {
                    $graphics.FillRectangle($brushHighlight, $offset, [math]::Max(0, $offset - 3), 2, [math]::Min(8, $Size - [math]::Max(0, $offset - 3)))
                }
            } finally {
                $brushHighlight.Dispose()
                $brushBright.Dispose()
            }

            if ($EntropyBands) {
                $entropy = [Drawing.SolidBrush]::new((AlphaColor $BandBright $HighlightAlpha))
                $entropyDark = [Drawing.SolidBrush]::new((AlphaColor $BandDark ($BaseAlpha + 12)))
                try {
                    $bandY = [math]::Floor($Size * 0.68)
                    $graphics.FillRectangle($entropyDark, 0, $bandY, $Size, [math]::Max(2, [math]::Floor($Size * 0.12)))
                    $graphics.FillRectangle($entropy, [math]::Floor($Size * 0.18), $bandY + 1, [math]::Floor($Size * 0.42), 2)
                    $graphics.FillRectangle($entropy, [math]::Floor($Size * 0.58), [math]::Floor($Size * 0.38), 3, [math]::Floor($Size * 0.28))
                } finally {
                    $entropy.Dispose()
                    $entropyDark.Dispose()
                }
            }

            if ($GoldAccents) {
                $gold = [Drawing.SolidBrush]::new((AlphaColor "#D5A52E" $HighlightAlpha))
                try {
                    $graphics.FillRectangle($gold, [math]::Floor($Size * 0.72), [math]::Floor($Size * 0.7), [math]::Max(2, [math]::Floor($Size * 0.12)), 2)
                    $graphics.FillRectangle($gold, [math]::Floor($Size * 0.48), [math]::Floor($Size * 0.15), 2, [math]::Max(2, [math]::Floor($Size * 0.14)))
                } finally {
                    $gold.Dispose()
                }
            }
        } finally {
            $graphics.Dispose()
        }

        $bitmap.Save($Path, [Drawing.Imaging.ImageFormat]::Png)
    } finally {
        $bitmap.Dispose()
    }
}

function New-CrystalGradientAtlas {
    param(
        [Parameter(Mandatory = $true)][string]$Path,
        [Parameter(Mandatory = $true)][int]$Size,
        [Parameter(Mandatory = $true)]
        [ValidateSet("OrderMissile", "Scale", "Fragment")]
        [string]$Layout
    )

    $directory = Split-Path -Parent $Path
    New-Item -ItemType Directory -Path $directory -Force | Out-Null
    $bitmap = [Drawing.Bitmap]::new($Size, $Size, [Drawing.Imaging.PixelFormat]::Format32bppArgb)
    try {
        $ice = @(
            (AlphaColor "#4BBFE9" 158),
            (AlphaColor "#78E0F2" 190),
            (AlphaColor "#C6FAFF" 226)
        )
        $cobalt = @(
            (AlphaColor "#123B91" 174),
            (AlphaColor "#1F5BC0" 202),
            (AlphaColor "#428ADD" 224)
        )
        $purple = @(
            (AlphaColor "#612B99" 194),
            (AlphaColor "#9349C8" 218),
            (AlphaColor "#CF81E8" 238)
        )
        if ($Layout -eq "Scale") {
            $ice = @(
                (AlphaColor "#24BCEB" 174),
                (AlphaColor "#3FDDF7" 204),
                (AlphaColor "#B0F9FF" 232)
            )
            $cobalt = @(
                (AlphaColor "#082F9F" 188),
                (AlphaColor "#0758D6" 214),
                (AlphaColor "#2C82F4" 234)
            )
            $purple = @(
                (AlphaColor "#5410A8" 202),
                (AlphaColor "#821ED4" 224),
                (AlphaColor "#C14AF0" 240)
            )
        }

        for ($y = 0; $y -lt $Size; $y++) {
            for ($x = 0; $x -lt $Size; $x++) {
                $logicalX = $x * 16.0 / $Size
                $logicalY = $y * 16.0 / $Size
                $group = "cobalt"

                if ($Layout -eq "OrderMissile") {
                    $group = if (($x -ge 18 -and $y -lt 25) -or ($x -ge 44)) { "ice" } else { "cobalt" }
                    if ($y -ge 22 -and $y -le 35 -and $x -lt 45) {
                        $group = "purple"
                    }
                } elseif ($Layout -eq "Scale") {
                    $group = if ($logicalX -lt 8.0 -and $logicalY -lt 10.0) { "cobalt" } else { "ice" }
                    if ($logicalX -ge 14.0 -and $logicalY -ge 6.0 -and $logicalY -lt 10.0) {
                        $group = "purple"
                    }
                } else {
                    $group = if ($logicalY -lt 6.0) { "cobalt" } else { "ice" }
                    if ($logicalX -ge 14.0 -and $logicalY -ge 14.0) {
                        $group = "purple"
                    }
                }

                $palette = if ($group -eq "ice") { $ice } elseif ($group -eq "purple") { $purple } else { $cobalt }
                $facet = (([math]::Floor($x / 3) + [math]::Floor($y / 4)) % 3)
                $index = if ((($x * 3 + $y * 5) % 19) -eq 0) { 2 } elseif ($facet -eq 0) { 1 } else { 0 }
                $bitmap.SetPixel($x, $y, $palette[$index])
            }
        }

        $bitmap.Save($Path, [Drawing.Imaging.ImageFormat]::Png)
    } finally {
        $bitmap.Dispose()
    }
}

function Normalize-ItemModelUvs {
    param([Parameter(Mandatory = $true)][string]$Path)

    $content = [IO.File]::ReadAllText($Path)
    $pattern = '"uv"\s*:\s*\[(?<values>[^\]]+)\]'
    $matches = [regex]::Matches($content, $pattern)
    $maximum = 0.0
    foreach ($match in $matches) {
        foreach ($value in $match.Groups['values'].Value.Split(',')) {
            $number = [double]::Parse($value.Trim(), [Globalization.CultureInfo]::InvariantCulture)
            $maximum = [math]::Max($maximum, $number)
        }
    }
    if ($maximum -le 16.0) {
        return
    }

    $updated = [regex]::Replace(
        $content,
        $pattern,
        [Text.RegularExpressions.MatchEvaluator]{
            param($match)
            $scaled = $match.Groups['values'].Value.Split(',') | ForEach-Object {
                $number = [double]::Parse($_.Trim(), [Globalization.CultureInfo]::InvariantCulture) / 2.0
                $number.ToString('0.###', [Globalization.CultureInfo]::InvariantCulture)
            }
            '"uv": [' + [string]::Join(', ', $scaled) + ']'
        })
    [IO.File]::WriteAllText($Path, $updated, [Text.UTF8Encoding]::new($false))
}

$EntityTextureRoot = Join-Path $ProjectRoot "src\main\resources\assets\entropy_ice_dragon\textures\entity"
$ItemTextureRoot = Join-Path $ProjectRoot "src\main\resources\assets\entropy_ice_dragon\textures\item"

New-FacetedAtlas `
    -Path (Join-Path $EntityTextureRoot "entropy_icicle\entropy_icicle.png") `
    -Size 64 `
    -Palette @("#174B78", "#237CAD", "#39A9CF", "#68D9E7", "#CEF6F8") `
    -EntropyBands `
    -BandDark "#2B91C5" `
    -BandBright "#75E4ED"

New-FacetedAtlas `
    -Path (Join-Path $EntityTextureRoot "entropy_icicle\entropy_chaos_icicle.png") `
    -Size 64 `
    -Palette @("#170B2E", "#2B1547", "#452061", "#6B397E", "#B27BC2") `
    -EntropyBands `
    -BandDark "#35154D" `
    -BandBright "#7B418E"

New-CrystalGradientAtlas `
    -Path (Join-Path $EntityTextureRoot "entropy_order_missile\entropy_order_missile.png") `
    -Size 64 `
    -Layout OrderMissile

New-FacetedAtlas `
    -Path (Join-Path $ItemTextureRoot "entropy_icicle.png") `
    -Size 32 `
    -Palette @("#174B78", "#237CAD", "#39A9CF", "#68D9E7", "#CEF6F8") `
    -EntropyBands `
    -BandDark "#2B91C5" `
    -BandBright "#75E4ED"

New-FacetedAtlas `
    -Path (Join-Path $ItemTextureRoot "entropy_chaos_icicle.png") `
    -Size 32 `
    -Palette @("#170B2E", "#2B1547", "#452061", "#6B397E", "#B27BC2") `
    -EntropyBands `
    -BandDark "#35154D" `
    -BandBright "#7B418E"

New-CrystalGradientAtlas `
    -Path (Join-Path $ItemTextureRoot "entropy_ice_scale.png") `
    -Size 32 `
    -Layout Scale

New-CrystalGradientAtlas `
    -Path (Join-Path $ItemTextureRoot "entropy_order_fragment.png") `
    -Size 32 `
    -Layout Fragment

Normalize-ItemModelUvs -Path (Join-Path $ProjectRoot "src\main\resources\assets\entropy_ice_dragon\models\item\entropy_icicle.json")
Normalize-ItemModelUvs -Path (Join-Path $ProjectRoot "src\main\resources\assets\entropy_ice_dragon\models\item\entropy_chaos_icicle.json")
Normalize-ItemModelUvs -Path (Join-Path $ProjectRoot "src\main\resources\assets\entropy_ice_dragon\models\item\entropy_ice_scale.json")
Normalize-ItemModelUvs -Path (Join-Path $ProjectRoot "src\main\resources\assets\entropy_ice_dragon\models\item\entropy_order_fragment.json")

Write-Output "Generated three translucent 64x64 entity atlases and four translucent 32x32 item/display atlases."
