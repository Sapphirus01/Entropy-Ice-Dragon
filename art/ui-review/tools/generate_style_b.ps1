param(
    [string]$OutputDir = "art/ui-review/style_b_crystal"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

Add-Type -AssemblyName System.Drawing

function New-Color([string]$Hex) {
    $value = $Hex.TrimStart('#')
    return [System.Drawing.Color]::FromArgb(
        255,
        [Convert]::ToInt32($value.Substring(0, 2), 16),
        [Convert]::ToInt32($value.Substring(2, 2), 16),
        [Convert]::ToInt32($value.Substring(4, 2), 16)
    )
}

$C = @{
    transparent = [System.Drawing.Color]::FromArgb(0, 0, 0, 0)
    void        = New-Color '#050A1D'
    midnight    = New-Color '#061241'
    navy        = New-Color '#091B40'
    deep        = New-Color '#13235D'
    border      = New-Color '#1D3255'
    armor       = New-Color '#22397C'
    cobalt      = New-Color '#1E50D2'
    blue        = New-Color '#1181EE'
    steel       = New-Color '#3A6291'
    mist        = New-Color '#5587AE'
    pale        = New-Color '#86B6CB'
    cyan        = New-Color '#43D8F4'
    ice         = New-Color '#ADF7FF'
    white       = New-Color '#E8FBFF'
    violetDark  = New-Color '#3F2970'
    violet      = New-Color '#7331D3'
    membrane    = New-Color '#806697'
    magenta     = New-Color '#D746E7'
    goldDark    = New-Color '#806239'
    gold        = New-Color '#B78B43'
    goldLight   = New-Color '#BA923B'
}

$StyleId = 'style_b_crystal'
$ResolvedOutput = [System.IO.Path]::GetFullPath((Join-Path (Get-Location) $OutputDir))
[System.IO.Directory]::CreateDirectory($ResolvedOutput) | Out-Null

function New-Canvas([int]$Width, [int]$Height) {
    $bitmap = [System.Drawing.Bitmap]::new(
        $Width,
        $Height,
        [System.Drawing.Imaging.PixelFormat]::Format32bppArgb
    )
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    try {
        $graphics.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceCopy
        $graphics.Clear($C.transparent)
    }
    finally {
        $graphics.Dispose()
    }
    return $bitmap
}

function Set-Pixel($Bitmap, [int]$X, [int]$Y, [System.Drawing.Color]$Color) {
    if ($X -ge 0 -and $Y -ge 0 -and $X -lt $Bitmap.Width -and $Y -lt $Bitmap.Height) {
        $Bitmap.SetPixel($X, $Y, $Color)
    }
}

function Fill-Rect($Bitmap, [System.Drawing.Color]$Color, [int]$X, [int]$Y, [int]$Width, [int]$Height) {
    for ($py = $Y; $py -lt ($Y + $Height); $py++) {
        for ($px = $X; $px -lt ($X + $Width); $px++) {
            Set-Pixel $Bitmap $px $py $Color
        }
    }
}

function Draw-Line(
    $Bitmap,
    [System.Drawing.Color]$Color,
    [int]$X0,
    [int]$Y0,
    [int]$X1,
    [int]$Y1,
    [int]$Thickness = 1
) {
    $dx = [Math]::Abs($X1 - $X0)
    $sx = if ($X0 -lt $X1) { 1 } else { -1 }
    $dy = -[Math]::Abs($Y1 - $Y0)
    $sy = if ($Y0 -lt $Y1) { 1 } else { -1 }
    $err = $dx + $dy
    while ($true) {
        $radius = [Math]::Floor(($Thickness - 1) / 2)
        for ($oy = -$radius; $oy -le $radius; $oy++) {
            for ($ox = -$radius; $ox -le $radius; $ox++) {
                Set-Pixel $Bitmap ($X0 + $ox) ($Y0 + $oy) $Color
            }
        }
        if ($X0 -eq $X1 -and $Y0 -eq $Y1) { break }
        $e2 = 2 * $err
        if ($e2 -ge $dy) { $err += $dy; $X0 += $sx }
        if ($e2 -le $dx) { $err += $dx; $Y0 += $sy }
    }
}

function Draw-Polyline($Bitmap, [System.Drawing.Color]$Color, [array]$Points, [int]$Thickness = 1) {
    for ($i = 0; $i -lt ($Points.Count - 1); $i++) {
        Draw-Line $Bitmap $Color $Points[$i][0] $Points[$i][1] $Points[$i + 1][0] $Points[$i + 1][1] $Thickness
    }
}

function Fill-Polygon($Bitmap, [System.Drawing.Color]$Color, [array]$Points) {
    $drawingPoints = [System.Drawing.Point[]]@(
        $Points | ForEach-Object { [System.Drawing.Point]::new([int]$_[0], [int]$_[1]) }
    )
    $graphics = [System.Drawing.Graphics]::FromImage($Bitmap)
    $brush = [System.Drawing.SolidBrush]::new($Color)
    try {
        $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
        $graphics.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
        $graphics.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceCopy
        $graphics.FillPolygon($brush, $drawingPoints)
    }
    finally {
        $brush.Dispose()
        $graphics.Dispose()
    }
}

function Draw-RectOutline($Bitmap, [System.Drawing.Color]$Color, [int]$X, [int]$Y, [int]$Width, [int]$Height, [int]$Thickness = 1) {
    for ($i = 0; $i -lt $Thickness; $i++) {
        Draw-Line $Bitmap $Color ($X + $i) ($Y + $i) ($X + $Width - 1 - $i) ($Y + $i)
        Draw-Line $Bitmap $Color ($X + $i) ($Y + $Height - 1 - $i) ($X + $Width - 1 - $i) ($Y + $Height - 1 - $i)
        Draw-Line $Bitmap $Color ($X + $i) ($Y + $i) ($X + $i) ($Y + $Height - 1 - $i)
        Draw-Line $Bitmap $Color ($X + $Width - 1 - $i) ($Y + $i) ($X + $Width - 1 - $i) ($Y + $Height - 1 - $i)
    }
}

function Draw-Ring($Bitmap, [System.Drawing.Color]$Color, [int]$CX, [int]$CY, [int]$Radius, [int]$Thickness = 1) {
    $outer = $Radius * $Radius
    $innerRadius = [Math]::Max(0, $Radius - $Thickness)
    $inner = $innerRadius * $innerRadius
    for ($y = $CY - $Radius; $y -le $CY + $Radius; $y++) {
        for ($x = $CX - $Radius; $x -le $CX + $Radius; $x++) {
            $d = (($x - $CX) * ($x - $CX)) + (($y - $CY) * ($y - $CY))
            if ($d -le $outer -and $d -ge $inner) { Set-Pixel $Bitmap $x $y $Color }
        }
    }
}

function Convert-ToGrayscale($Bitmap) {
    for ($y = 0; $y -lt $Bitmap.Height; $y++) {
        for ($x = 0; $x -lt $Bitmap.Width; $x++) {
            $p = $Bitmap.GetPixel($x, $y)
            if ($p.A -eq 0) { continue }
            $gray = [int][Math]::Round((0.2126 * $p.R) + (0.7152 * $p.G) + (0.0722 * $p.B))
            $Bitmap.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255, $gray, $gray, $gray))
        }
    }
}

function Save-Bitmap($Bitmap, [string]$Filename) {
    $path = Join-Path $ResolvedOutput $Filename
    $Bitmap.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
    $Bitmap.Dispose()
}

function Draw-AbilityFrame($Bitmap) {
    Fill-Rect $Bitmap $C.void 0 0 32 32
    Draw-RectOutline $Bitmap $C.border 0 0 32 32 2
    Draw-RectOutline $Bitmap $C.midnight 2 2 28 28 1
    Fill-Polygon $Bitmap $C.deep @(@(3, 3), @(12, 3), @(3, 12))
    Fill-Polygon $Bitmap $C.navy @(@(29, 20), @(29, 29), @(20, 29))
    Draw-Line $Bitmap $C.armor 4 28 10 28
    Draw-Line $Bitmap $C.armor 28 4 28 10
    Set-Pixel $Bitmap 4 4 $C.gold
    Set-Pixel $Bitmap 27 27 $C.violet
}

function Draw-Core($Bitmap, [int]$CX, [int]$CY, [int]$Radius = 5) {
    Fill-Polygon $Bitmap $C.violetDark @(
        @($CX, ($CY - $Radius - 1)), @(($CX + $Radius + 1), $CY),
        @($CX, ($CY + $Radius + 1)), @(($CX - $Radius - 1), $CY)
    )
    Fill-Polygon $Bitmap $C.cobalt @(
        @($CX, ($CY - $Radius)), @(($CX + $Radius), $CY),
        @($CX, ($CY + $Radius)), @(($CX - $Radius), $CY)
    )
    Fill-Polygon $Bitmap $C.cyan @(
        @($CX, ($CY - $Radius + 1)), @(($CX + $Radius - 1), $CY), @($CX, $CY)
    )
    Fill-Polygon $Bitmap $C.blue @(
        @(($CX - $Radius + 1), $CY), @($CX, $CY), @($CX, ($CY + $Radius - 1))
    )
    Fill-Polygon $Bitmap $C.magenta @(
        @($CX, ($CY - 2)), @(($CX + 2), $CY), @($CX, ($CY + 3)), @(($CX - 2), $CY)
    )
    Set-Pixel $Bitmap $CX ($CY - 2) $C.white
}

function Draw-Shard($Bitmap, [int]$CX, [int]$CY, [int]$Length, [int]$Direction = 1, [System.Drawing.Color]$Color = $null) {
    if ($null -eq $Color) { $Color = $C.cyan }
    $dx = $Direction
    Fill-Polygon $Bitmap $C.deep @(
        @($CX, ($CY - 1)), @(($CX + ($dx * $Length)), ($CY - $Length)),
        @((($CX + ($dx * ($Length - 1)))), ($CY + 1)), @($CX, ($CY + 2))
    )
    Draw-Line $Bitmap $Color $CX $CY ($CX + ($dx * ($Length - 1))) ($CY - ($Length - 1))
    Set-Pixel $Bitmap ($CX + ($dx * ($Length - 1))) ($CY - ($Length - 1)) $C.ice
}

function Draw-Wing($Bitmap, [int]$CX, [int]$CY, [int]$Side, [int]$Scale = 1) {
    $p = { param([int]$DX) $CX + ($Side * $DX) }
    $outer = @(
        @((& $p 1), ($CY + 1)), @((& $p 4), ($CY - 4)), @((& $p 12), ($CY - 9)),
        @((& $p 10), ($CY - 2)), @((& $p 14), ($CY + 3)), @((& $p 7), ($CY + 2)),
        @((& $p 5), ($CY + 8)), @((& $p 2), ($CY + 4))
    )
    Fill-Polygon $Bitmap $C.deep $outer
    $inner = @(
        @((& $p 3), $CY), @((& $p 5), ($CY - 3)), @((& $p 10), ($CY - 6)),
        @((& $p 8), $CY), @((& $p 11), ($CY + 2)), @((& $p 6), ($CY + 1)),
        @((& $p 5), ($CY + 5))
    )
    # Ordinary Entropy Ice Dragon wings are blue, not the first dragon's purple ornament.
    Fill-Polygon $Bitmap $C.armor $inner
    Fill-Polygon $Bitmap $C.cobalt @(
        @((& $p 4), ($CY - 1)), @((& $p 6), ($CY - 3)), @((& $p 10), ($CY - 5)),
        @((& $p 8), $CY), @((& $p 10), ($CY + 1)), @((& $p 6), ($CY + 1))
    )
    # Gold is a load-bearing wing root/rib, never a decorative outline.
    Draw-Polyline $Bitmap $C.goldDark @(@((& $p 1), ($CY + 1)), @((& $p 4), ($CY - 4)), @((& $p 12), ($CY - 9))) 2
    Draw-Polyline $Bitmap $C.gold @(@((& $p 2), $CY), @((& $p 5), ($CY - 3)), @((& $p 11), ($CY - 8))) 1
    Draw-Polyline $Bitmap $C.cobalt @(@((& $p 2), $CY), @((& $p 8), $CY), @((& $p 11), ($CY + 2))) 1
    Draw-Polyline $Bitmap $C.cyan @(@((& $p 5), ($CY - 4)), @((& $p 10), ($CY - 6))) 1
    Fill-Rect $Bitmap $C.gold (& $p 1) ($CY - 1) 2 3
    Set-Pixel $Bitmap (& $p 12) ($CY - 9) $C.ice
}

function Draw-HornCrown($Bitmap, [int]$CX, [int]$Y) {
    Fill-Rect $Bitmap $C.goldDark ($CX - 4) ($Y + 3) 3 3
    Fill-Rect $Bitmap $C.gold ($CX + 2) ($Y + 3) 3 3
    Draw-Polyline $Bitmap $C.cobalt @(@(($CX - 3), ($Y + 4)), @(($CX - 7), ($Y + 1)), @(($CX - 10), ($Y - 2))) 2
    Draw-Polyline $Bitmap $C.cyan @(@(($CX + 3), ($Y + 4)), @(($CX + 7), ($Y + 1)), @(($CX + 10), ($Y - 2))) 2
    Set-Pixel $Bitmap ($CX - 10) ($Y - 2) $C.ice
    Set-Pixel $Bitmap ($CX + 10) ($Y - 2) $C.white
    Draw-Polyline $Bitmap $C.ice @(@(($CX - 2), ($Y + 4)), @($CX, $Y), @(($CX + 2), ($Y + 4))) 1
}

function Draw-TailArc($Bitmap, [System.Drawing.Color]$Color = $null, [int]$YBase = 26) {
    if ($null -eq $Color) { $Color = $C.cobalt }
    Draw-Polyline $Bitmap $C.deep @(@(4, ($YBase - 1)), @(7, ($YBase + 3)), @(16, ($YBase + 4)), @(25, ($YBase + 1)), @(28, ($YBase - 4))) 3
    Draw-Polyline $Bitmap $Color @(@(4, ($YBase - 1)), @(7, ($YBase + 2)), @(16, ($YBase + 3)), @(25, $YBase), @(28, ($YBase - 4))) 1
    Set-Pixel $Bitmap 28 ($YBase - 5) $C.ice
}

function Draw-DragonHead($Bitmap, [int]$X, [int]$Y, [int]$Facing = 1) {
    $p = { param([int]$DX) $X + ($Facing * $DX) }
    Fill-Polygon $Bitmap $C.deep @(
        @((& $p 0), ($Y + 1)), @((& $p 3), ($Y - 4)), @((& $p 9), ($Y - 3)),
        @((& $p 13), $Y), @((& $p 9), ($Y + 3)), @((& $p 4), ($Y + 4))
    )
    Fill-Polygon $Bitmap $C.cobalt @(
        @((& $p 2), $Y), @((& $p 4), ($Y - 3)), @((& $p 9), ($Y - 2)),
        @((& $p 12), $Y), @((& $p 8), ($Y + 2)), @((& $p 4), ($Y + 2))
    )
    Fill-Polygon $Bitmap $C.goldDark @(@((& $p 3),($Y+2)),@((& $p 8),($Y+2)),@((& $p 6),($Y+5)),@((& $p 2),($Y+4)))
    Fill-Rect $Bitmap $C.gold (& $p 4) ($Y + 2) 3 3
    Draw-Line $Bitmap $C.blue (& $p 3) ($Y - 2) (& $p 10) ($Y - 1)
    Draw-Line $Bitmap $C.cyan (& $p 7) ($Y + 2) (& $p 12) $Y
    Set-Pixel $Bitmap (& $p 7) ($Y - 1) $C.cyan
    Set-Pixel $Bitmap (& $p 8) ($Y - 1) $C.white
    Set-Pixel $Bitmap (& $p 12) $Y $C.ice
    Draw-Polyline $Bitmap $C.cobalt @(@((& $p 3), ($Y - 3)), @((& $p 1), ($Y - 7)), @((& $p -2), ($Y - 9))) 1
    Draw-Polyline $Bitmap $C.cyan @(@((& $p 6), ($Y - 3)), @((& $p 5), ($Y - 7)), @((& $p 3), ($Y - 8))) 1
    Set-Pixel $Bitmap (& $p -2) ($Y - 9) $C.ice
}

function Draw-Claw($Bitmap, [int]$CX, [int]$CY, [int]$Facing = 1) {
    Fill-Polygon $Bitmap $C.armor @(
        @(($CX - 3), ($CY - 3)), @(($CX + 3), ($CY - 2)), @(($CX + 4), ($CY + 3)),
        @($CX, ($CY + 5)), @(($CX - 4), ($CY + 2))
    )
    Draw-Polyline $Bitmap $C.cyan @(@(($CX + ($Facing * 2)), $CY), @(($CX + ($Facing * 6)), ($CY - 4)), @(($CX + ($Facing * 7)), ($CY - 7))) 1
    Draw-Polyline $Bitmap $C.ice @(@(($CX + ($Facing * 2)), ($CY + 2)), @(($CX + ($Facing * 7)), $CY), @(($CX + ($Facing * 8)), ($CY - 2))) 1
    Draw-Polyline $Bitmap $C.cobalt @(@($CX, ($CY + 3)), @(($CX + ($Facing * 5)), ($CY + 5)), @(($CX + ($Facing * 7)), ($CY + 4))) 1
    Set-Pixel $Bitmap ($CX + ($Facing * 7)) ($CY + 4) $C.gold
}

function Draw-ReverseScale($Bitmap, [int]$CX = 16, [int]$CY = 16) {
    # Original dragon scale: horn-root shoulders, inverted-V belly and two split lower tips.
    Fill-Polygon $Bitmap $C.deep @(
        @($CX,($CY-12)),@(($CX+8),($CY-6)),@(($CX+7),($CY+4)),
        @(($CX+4),($CY+8)),@(($CX+5),($CY+12)),@($CX,($CY+8)),
        @(($CX-5),($CY+12)),@(($CX-4),($CY+8)),@(($CX-7),($CY+4)),@(($CX-8),($CY-6))
    )
    Fill-Polygon $Bitmap $C.cobalt @(
        @($CX,($CY-9)),@(($CX+6),($CY-4)),@(($CX+5),($CY+3)),
        @($CX,($CY+7)),@(($CX-5),($CY+3)),@(($CX-6),($CY-4))
    )
    Fill-Polygon $Bitmap $C.cyan @(@($CX,($CY-8)),@(($CX+5),($CY-3)),@($CX,($CY+1)))
    Fill-Polygon $Bitmap $C.blue @(@(($CX-5),($CY-3)),@($CX,($CY+1)),@($CX,($CY+6)),@(($CX-4),($CY+3)))
    Draw-Polyline $Bitmap $C.midnight @(@(($CX-5),($CY+1)),@($CX,($CY+6)),@(($CX+5),($CY+1))) 2
    Draw-Polyline $Bitmap $C.cyan @(@(($CX-7),($CY-5)),@(($CX-4),($CY-10)),@(($CX-1),($CY-11))) 2
    Draw-Polyline $Bitmap $C.ice @(@(($CX+7),($CY-5)),@(($CX+4),($CY-10)),@(($CX+1),($CY-11))) 2
    Fill-Rect $Bitmap $C.goldDark ($CX-2) ($CY-10) 4 2
    Fill-Polygon $Bitmap $C.magenta @(@($CX,($CY-2)),@(($CX+2),$CY),@($CX,($CY+3)),@(($CX-2),$CY))
}

function Draw-CommonGrowth($Bitmap, [int]$Tier) {
    if ($Tier -ge 2) { Draw-Wing $Bitmap 16 16 -1 }
    if ($Tier -ge 3) { Draw-Wing $Bitmap 16 16 1 }
    if ($Tier -ge 4) {
        Draw-HornCrown $Bitmap 16 7
        Draw-TailArc $Bitmap $C.cobalt 26
        Draw-Shard $Bitmap 5 9 4 -1 $C.cyan
        Draw-Shard $Bitmap 27 11 4 1 $C.magenta
    }
}

function Draw-UnlearnedSeal($Bitmap) {
    # A broken frost lock makes level zero structurally, not merely chromatically, distinct.
    Draw-Polyline $Bitmap $C.white @(@(3,11),@(3,6),@(8,6)) 1
    Draw-Polyline $Bitmap $C.pale @(@(24,26),@(28,26),@(28,21)) 1
    Set-Pixel $Bitmap 5 9 $C.ice
    Set-Pixel $Bitmap 26 23 $C.ice
}

function Reduce-UnlearnedGlyph($Bitmap, [string]$Id) {
    # Each multi-level family keeps its semantic anchor but loses one complete structural lobe.
    switch ($Id) {
        'entropy_order_missile'      { Fill-Polygon $Bitmap $C.void @(@(3,18),@(10,18),@(17,25),@(13,29),@(3,29)); Draw-Line $Bitmap $C.pale 9 18 14 24 1 }
        'entropy_reverse_scale'      { Fill-Polygon $Bitmap $C.void @(@(16,3),@(27,6),@(27,26),@(16,29)); Draw-Line $Bitmap $C.pale 16 7 16 25 1 }
        'entropy_ice_magic'          { Fill-Polygon $Bitmap $C.void @(@(17,5),@(27,7),@(27,25),@(17,28)); Draw-Line $Bitmap $C.pale 17 8 17 25 1 }
        'entropy_ice_core'           { Fill-Polygon $Bitmap $C.void @(@(17,5),@(27,9),@(27,24),@(17,28)); Draw-Line $Bitmap $C.pale 17 8 17 25 1 }
        'entropy_to_order'           { Fill-Polygon $Bitmap $C.void @(@(15,11),@(27,11),@(27,27),@(15,27)); Draw-Line $Bitmap $C.pale 15 12 15 24 1 }
        'entropy_ice_claw_and_teeth' { Fill-Polygon $Bitmap $C.void @(@(17,5),@(28,5),@(28,25),@(17,23)); Draw-Line $Bitmap $C.pale 17 8 17 22 1 }
        'entropy_ice_avatar'         { Fill-Polygon $Bitmap $C.void @(@(11,17),@(25,17),@(25,28),@(11,28)); Draw-Line $Bitmap $C.pale 12 17 24 17 1 }
        'entropy_ice_area'           { Fill-Polygon $Bitmap $C.void @(@(16,7),@(28,8),@(28,25),@(16,25)); Draw-Line $Bitmap $C.pale 16 9 16 23 1 }
        'entropy_rift_leap'          { Fill-Polygon $Bitmap $C.void @(@(20,3),@(29,3),@(29,29),@(20,29)); Draw-Line $Bitmap $C.pale 20 8 20 24 1 }
        'entropy_ice_condensation'   { Fill-Polygon $Bitmap $C.void @(@(16,4),@(25,8),@(25,26),@(16,29)); Draw-Line $Bitmap $C.pale 16 7 16 26 1 }
        'magic_resistance'           { Fill-Polygon $Bitmap $C.void @(@(16,3),@(27,7),@(27,25),@(16,29)); Draw-Line $Bitmap $C.pale 16 7 16 26 1 }
        'low_entropy_resistance'     { Fill-Polygon $Bitmap $C.void @(@(16,4),@(27,6),@(27,27),@(16,27)); Draw-Line $Bitmap $C.pale 16 8 16 24 1 }
        'entropy_chaos_breath'       { Fill-Polygon $Bitmap $C.void @(@(16,7),@(30,7),@(30,24),@(16,24)); Draw-Line $Bitmap $C.pale 16 11 16 21 1 }
        default { throw "No unlearned reduction plan for multi-level ability: $Id" }
    }
}

function Draw-SemanticGlyph($Bitmap, [string]$Id, [int]$Tier) {
    switch ($Id) {
        'entropy_order_missile' {
            Fill-Polygon $Bitmap $C.deep @(@(4, 27), @(8, 20), @(22, 6), @(27, 4), @(24, 10), @(10, 25))
            Fill-Polygon $Bitmap $C.cobalt @(@(6, 25), @(10, 19), @(23, 6), @(25, 6), @(22, 11), @(10, 24))
            Draw-Line $Bitmap $C.cyan 8 23 23 8 3
            Draw-Line $Bitmap $C.ice 10 23 24 9 1
            Draw-Core $Bitmap 15 16 4
            Draw-Polyline $Bitmap $C.cobalt @(@(20, 10), @(21, 6), @(24, 4)) 1
            Set-Pixel $Bitmap 24 4 $C.gold
            if ($Tier -ge 2) {
                Draw-Shard $Bitmap 7 15 4 -1 $C.cyan
                Fill-Polygon $Bitmap $C.deep @(@(3,10),@(8,7),@(12,12),@(8,17),@(3,15))
                Fill-Polygon $Bitmap $C.cyan @(@(4,11),@(8,9),@(10,12),@(7,15),@(4,14))
            }
            if ($Tier -ge 3) {
                Draw-Shard $Bitmap 23 19 4 1 $C.magenta
                Fill-Polygon $Bitmap $C.deep @(@(16,4),@(21,1),@(27,2),@(24,7),@(19,10))
                Draw-Line $Bitmap $C.ice 18 5 24 3 2
            }
            if ($Tier -ge 4) {
                Draw-Polyline $Bitmap $C.white @(@(4,21),@(3,26),@(8,29),@(18,29)) 2
                Fill-Polygon $Bitmap $C.cobalt @(@(20,23),@(27,20),@(30,24),@(26,29),@(20,28))
                Fill-Polygon $Bitmap $C.cyan @(@(23,24),@(27,22),@(29,24),@(26,27),@(22,27))
            }
        }
        'entropy_reverse_scale' {
            Draw-ReverseScale $Bitmap 16 16
            # One authored scale remains the anchor; upgrades add recording and rewind structure, not gem copies.
            Draw-Polyline $Bitmap $C.ice @(@(7,23),@(4,18),@(5,10),@(10,5),@(18,3),@(25,7)) 1
            if ($Tier -ge 2) {
                Draw-Polyline $Bitmap $C.cobalt @(@(7,24),@(3,19),@(4,11),@(9,5)) 2
                Fill-Polygon $Bitmap $C.cyan @(@(4,11),@(1,9),@(3,15))
                Fill-Polygon $Bitmap $C.deep @(@(3,17),@(8,20),@(7,27),@(2,25))
                Draw-Line $Bitmap $C.cyan 4 19 5 25 2
            }
            if ($Tier -ge 3) {
                Draw-Polyline $Bitmap $C.cyan @(@(24,6),@(29,11),@(29,19),@(25,24)) 2
                Fill-Polygon $Bitmap $C.ice @(@(29,19),@(31,23),@(26,21))
                Fill-Polygon $Bitmap $C.deep @(@(26,9),@(30,12),@(30,20),@(25,23),@(23,18))
                Draw-Line $Bitmap $C.cyan 28 12 28 20 2
            }
            if ($Tier -ge 4) {
                Draw-Polyline $Bitmap $C.magenta @(@(25,25),@(20,29),@(11,29),@(7,25)) 2
                Fill-Polygon $Bitmap $C.magenta @(@(7,25),@(4,27),@(7,29))
                Fill-Polygon $Bitmap $C.deep @(@(9,24),@(14,27),@(12,31),@(6,29))
                Fill-Polygon $Bitmap $C.cobalt @(@(23,24),@(27,27),@(25,31),@(19,28))
                Draw-Line $Bitmap $C.ice 10 27 24 27 2
            }
        }
        'entropy_exile_breath' {
            Draw-DragonHead $Bitmap 4 16 1
            Fill-Polygon $Bitmap $C.violet @(@(18, 15), @(22, 9), @(25, 12), @(29, 8), @(27, 16), @(30, 20), @(23, 19))
            Draw-Line $Bitmap $C.cyan 16 16 27 14 2
            Draw-Shard $Bitmap 23 21 4 1 $C.magenta
            if ($Tier -ge 4) {
                # The learned state severs the target into a displaced branch timeline.
                Draw-Polyline $Bitmap $C.ice @(@(18,11),@(21,7),@(26,6),@(29,3)) 1
                Draw-Polyline $Bitmap $C.cobalt @(@(18,20),@(22,24),@(27,24),@(30,27)) 2
                Fill-Polygon $Bitmap $C.deep @(@(24,9),@(29,10),@(30,15),@(27,18),@(23,16))
                Draw-Line $Bitmap $C.magenta 25 11 29 15 2
            }
        }
        'natural_entropy_change' {
            Draw-Core $Bitmap 16 16 4
            Draw-Polyline $Bitmap $C.cyan @(@(5, 17), @(7, 10), @(12, 7), @(18, 8), @(23, 5)) 2
            Draw-Polyline $Bitmap $C.magenta @(@(27, 16), @(25, 22), @(20, 25), @(13, 23), @(8, 27)) 2
            if ($Tier -ge 4) {
                # Ordered particles enter the chest; unstable particles leave the back and tail.
                Draw-DragonHead $Bitmap 4 14 1
                Fill-Polygon $Bitmap $C.deep @(@(10,16),@(17,12),@(24,15),@(23,21),@(15,23),@(9,20))
                Draw-Line $Bitmap $C.cobalt 11 17 23 17 3
                Fill-Rect $Bitmap $C.gold 11 20 6 2
                Draw-Shard $Bitmap 5 7 3 -1 $C.ice
                Draw-Shard $Bitmap 27 25 3 1 $C.magenta
            }
        }
        'entropy_balance_law' {
            Draw-ReverseScale $Bitmap 16 16
            Draw-Polyline $Bitmap $C.steel @(@(6, 10), @(10, 14), @(16, 12), @(22, 14), @(26, 10)) 2
            Set-Pixel $Bitmap 16 12 $C.gold
            Fill-Polygon $Bitmap $C.cyan @(@(4, 8), @(9, 8), @(7, 14))
            Fill-Polygon $Bitmap $C.magenta @(@(23, 8), @(28, 8), @(25, 14))
            if ($Tier -ge 4) {
                Draw-Polyline $Bitmap $C.ice @(@(4,21),@(8,18),@(12,21),@(8,25),@(4,21)) 2
                Draw-Polyline $Bitmap $C.violet @(@(20,18),@(25,20),@(22,23),@(28,26)) 2
                Draw-Line $Bitmap $C.cyan 8 18 12 15 1
                Draw-Line $Bitmap $C.magenta 24 19 28 16 1
            }
        }
        'entropy_to_order' {
            Draw-Core $Bitmap 16 16 4
            $positions = @(@(16, 6), @(25, 16), @(16, 26), @(7, 16))
            for ($i = 0; $i -lt [Math]::Min($Tier, 4); $i++) {
                $q = $positions[$i]
                Fill-Polygon $Bitmap $C.cyan @(@($q[0], ($q[1] - 3)), @(($q[0] + 3), $q[1]), @($q[0], ($q[1] + 3)), @(($q[0] - 3), $q[1]))
                Set-Pixel $Bitmap $q[0] $q[1] $C.ice
            }
            Draw-Ring $Bitmap $C.cobalt 16 16 (7 + $Tier) 1
        }
        'entropy_ice_claw_and_teeth' {
            Draw-Claw $Bitmap 11 17 1
            Fill-Polygon $Bitmap $C.deep @(@(19, 7), @(27, 8), @(23, 22), @(19, 18))
            Fill-Polygon $Bitmap $C.ice @(@(21, 9), @(25, 9), @(22, 19), @(20, 17))
            if ($Tier -ge 2) { Draw-Claw $Bitmap 18 21 -1 }
            if ($Tier -ge 3) {
                Draw-Line $Bitmap $C.magenta 7 8 24 25 2
                Fill-Polygon $Bitmap $C.deep @(@(5,5),@(12,6),@(10,18),@(6,15))
                Fill-Polygon $Bitmap $C.ice @(@(7,7),@(10,7),@(9,15),@(7,14))
            }
            if ($Tier -ge 4) {
                Draw-Polyline $Bitmap $C.cyan @(@(5,25),@(10,28),@(21,28),@(28,22)) 2
                Fill-Polygon $Bitmap $C.armor @(@(4,21),@(10,18),@(16,22),@(12,27),@(6,26))
                Draw-Line $Bitmap $C.gold 7 22 12 24 2
            }
        }
        'entropy_ice_wings' {
            Draw-Wing $Bitmap 16 17 -1
            Draw-DragonHead $Bitmap 9 16 1
            Fill-Polygon $Bitmap $C.deep @(@(10,18),@(18,15),@(24,18),@(23,23),@(15,25),@(9,22))
            Fill-Rect $Bitmap $C.goldDark 11 21 6 2
            if ($Tier -ge 4) {
                Draw-Wing $Bitmap 17 17 1
                Draw-TailArc $Bitmap $C.cyan 25
                Draw-Polyline $Bitmap $C.ice @(@(5,26),@(4,21),@(6,16)) 1
                Draw-Polyline $Bitmap $C.cyan @(@(27,25),@(29,20),@(27,15)) 1
            }
        }
        'entropy_ice_spin' {
            Draw-Ring $Bitmap $C.deep 16 16 11 4
            Draw-Polyline $Bitmap $C.cobalt @(@(5, 17), @(7, 10), @(13, 6), @(21, 8), @(27, 14), @(24, 23), @(17, 27), @(9, 24)) 3
            Draw-DragonHead $Bitmap 17 9 1
            Draw-Line $Bitmap $C.cyan 8 22 5 17 1
            Draw-Line $Bitmap $C.magenta 24 22 19 26 1
            if ($Tier -ge 4) {
                Draw-Wing $Bitmap 15 16 -1
                Fill-Polygon $Bitmap $C.armor @(@(8,18),@(13,14),@(22,15),@(25,20),@(19,23),@(11,22))
                Draw-Polyline $Bitmap $C.ice @(@(4,13),@(2,17),@(5,21)) 2
                Draw-Polyline $Bitmap $C.cyan @(@(27,10),@(30,15),@(28,20)) 2
            }
        }
        'entropy_ice_avatar' {
            # Modular shell follows the species document: chest core first, then shoulder,
            # wing-root, spine, limb and tail plates.  The side-view dragon never changes anchor.
            Draw-DragonHead $Bitmap 4 13 1
            Fill-Polygon $Bitmap $C.deep @(@(10,15),@(17,11),@(24,14),@(25,21),@(20,25),@(12,24),@(8,20))
            Fill-Polygon $Bitmap $C.armor @(@(11,16),@(17,13),@(22,15),@(22,21),@(18,23),@(12,21))
            Draw-Core $Bitmap 15 19 3
            Fill-Polygon $Bitmap $C.cyan @(@(11,18),@(14,14),@(18,16),@(16,20),@(13,22))
            if ($Tier -ge 2) {
                Fill-Polygon $Bitmap $C.deep @(@(12,13),@(15,6),@(20,4),@(23,8),@(20,14))
                Fill-Polygon $Bitmap $C.cobalt @(@(14,12),@(16,8),@(19,6),@(21,8),@(19,13))
                Draw-Line $Bitmap $C.gold 14 13 19 8 2
            }
            if ($Tier -ge 3) {
                Fill-Polygon $Bitmap $C.deep @(@(10,14),@(11,8),@(14,5),@(16,11))
                Fill-Polygon $Bitmap $C.cyan @(@(11,12),@(12,8),@(14,7),@(15,12))
                Fill-Polygon $Bitmap $C.deep @(@(12,22),@(10,28),@(15,29),@(18,23))
                Fill-Rect $Bitmap $C.goldDark 11 25 4 3
                Draw-Line $Bitmap $C.ice 12 24 11 28 1
            }
            if ($Tier -ge 4) {
                Fill-Polygon $Bitmap $C.deep @(@(20,22),@(27,20),@(29,24),@(26,28),@(20,27))
                Fill-Polygon $Bitmap $C.cobalt @(@(21,23),@(26,22),@(27,24),@(25,26),@(20,25))
                Draw-Polyline $Bitmap $C.cyan @(@(20,23),@(26,21),@(29,17)) 2
                Draw-Polyline $Bitmap $C.ice @(@(7,24),@(5,20),@(6,16)) 1
                Draw-Polyline $Bitmap $C.cyan @(@(24,14),@(27,16),@(28,20)) 1
            }
        }
        'entropy_ice_timeline' {
            Draw-Core $Bitmap 9 21 4
            Draw-Polyline $Bitmap $C.cyan @(@(9, 18), @(11, 12), @(16, 9), @(16, 4)) 2
            Draw-Polyline $Bitmap $C.magenta @(@(12, 14), @(20, 15), @(25, 10), @(28, 10)) 2
            Draw-Polyline $Bitmap $C.ice @(@(15, 10), @(21, 7), @(25, 4)) 1
            Draw-DragonHead $Bitmap 7 22 1
            if ($Tier -ge 4) {
                Draw-DragonHead $Bitmap 14 14 1
                Draw-DragonHead $Bitmap 18 22 1
                Draw-Polyline $Bitmap $C.cobalt @(@(11,20),@(15,16),@(18,11),@(22,6)) 1
                Set-Pixel $Bitmap 22 6 $C.white
            }
        }
        'entropy_ice_area' {
            Draw-Core $Bitmap 16 16 4
            Draw-Polyline $Bitmap $C.cobalt @(@(13,13),@(10,9),@(8,7)) 2
            Draw-Polyline $Bitmap $C.cyan @(@(19,13),@(22,9),@(24,7)) 2
            Draw-Ring $Bitmap $C.cobalt 16 16 (7 + $Tier) 1
            Draw-Polyline $Bitmap $C.cyan @(@(5, 16), @(10, 13), @(10, 19), @(5, 16)) 2
            Draw-Polyline $Bitmap $C.magenta @(@(27, 16), @(22, 13), @(22, 19), @(27, 16)) 2
            if ($Tier -ge 3) { Draw-Polyline $Bitmap $C.ice @(@(16, 4), @(13, 9), @(19, 9), @(16, 4)) 1 }
        }
        'entropy_ice_storm' {
            Draw-DragonHead $Bitmap 6 15 1
            Draw-Polyline $Bitmap $C.cobalt @(@(8, 24), @(15, 27), @(24, 23), @(27, 15), @(23, 8), @(15, 5), @(8, 9)) 3
            Draw-Shard $Bitmap 7 9 4 -1 $C.cyan
            Draw-Shard $Bitmap 24 11 5 1 $C.magenta
            Draw-Shard $Bitmap 21 25 4 -1 $C.ice
            Draw-Core $Bitmap 17 17 3
            if ($Tier -ge 4) {
                Draw-Ring $Bitmap $C.cyan 17 17 11 1
                Draw-Shard $Bitmap 6 23 4 -1 $C.cyan
                Draw-Shard $Bitmap 27 18 4 1 $C.ice
                Draw-Polyline $Bitmap $C.violet @(@(7,14),@(12,9),@(20,7),@(27,11)) 2
            }
        }
        'entropy_rift_leap' {
            Fill-Polygon $Bitmap $C.violetDark @(@(7, 5), @(12, 3), @(10, 13), @(12, 18), @(8, 29), @(4, 26), @(7, 17))
            Fill-Polygon $Bitmap $C.cobalt @(@(24, 3), @(28, 6), @(25, 15), @(28, 23), @(23, 29), @(21, 18))
            Draw-DragonHead $Bitmap 7 16 1
            Draw-Polyline $Bitmap $C.cyan @(@(10, 20), @(16, 17), @(22, 13), @(27, 10)) 2
            if ($Tier -ge 2) {
                Draw-Shard $Bitmap 6 8 5 -1 $C.cyan
                Fill-Polygon $Bitmap $C.deep @(@(2,4),@(8,2),@(12,7),@(9,13),@(3,12),@(1,8))
                Draw-Ring $Bitmap $C.cyan 6 8 5 2
            }
            if ($Tier -ge 3) {
                Draw-Shard $Bitmap 25 24 5 1 $C.magenta
                Fill-Polygon $Bitmap $C.deep @(@(20,20),@(26,17),@(31,21),@(30,27),@(25,30),@(20,27))
                Draw-Ring $Bitmap $C.ice 26 24 5 2
            }
            if ($Tier -ge 4) { Draw-TailArc $Bitmap $C.ice 25 }
        }
        'entropy_ice_condensation' {
            Fill-Polygon $Bitmap $C.deep @(@(16, 5), @(23, 14), @(20, 24), @(16, 28), @(12, 24), @(9, 14))
            Fill-Polygon $Bitmap $C.cobalt @(@(16, 7), @(21, 15), @(18, 23), @(16, 25), @(14, 23), @(11, 15))
            Draw-Core $Bitmap 16 17 4
            Draw-Polyline $Bitmap $C.cobalt @(@(10, 10), @(6, 8), @(4, 5)) 2
            Draw-Polyline $Bitmap $C.cyan @(@(22, 10), @(26, 8), @(28, 5)) 2
            Set-Pixel $Bitmap 4 5 $C.gold
            Set-Pixel $Bitmap 28 5 $C.gold
            if ($Tier -ge 2) {
                Draw-Shard $Bitmap 7 21 4 -1 $C.cyan
                Fill-Polygon $Bitmap $C.deep @(@(3,6),@(8,3),@(12,6),@(9,22),@(6,28),@(4,22))
                Fill-Polygon $Bitmap $C.cyan @(@(5,7),@(8,5),@(10,7),@(8,20),@(6,25),@(6,20))
            }
            if ($Tier -ge 3) {
                Draw-Shard $Bitmap 25 21 4 1 $C.magenta
                Fill-Polygon $Bitmap $C.deep @(@(21,7),@(27,5),@(30,12),@(27,24),@(23,28),@(19,22),@(18,13))
                Fill-Polygon $Bitmap $C.violet @(@(22,9),@(26,7),@(28,12),@(26,22),@(23,25),@(21,21),@(20,13))
            }
            if ($Tier -ge 4) { Draw-Ring $Bitmap $C.ice 16 17 11 1 }
        }
        'entropy_ice_revival' {
            Draw-DragonHead $Bitmap 4 19 1
            Fill-Polygon $Bitmap $C.deep @(@(10,20),@(17,16),@(24,19),@(23,25),@(14,27),@(8,24))
            Draw-Core $Bitmap 15 21 3
            Fill-Polygon $Bitmap $C.cobalt @(@(16,4),@(22,9),@(20,16),@(16,19),@(12,16),@(10,9))
            Draw-Polyline $Bitmap $C.cyan @(@(11,11),@(16,16),@(21,11)) 2
            Fill-Rect $Bitmap $C.gold 14 16 4 2
            if ($Tier -ge 4) {
                Draw-Ring $Bitmap $C.ice 16 11 9 1
                Draw-Shard $Bitmap 6 8 4 -1 $C.cyan
                Draw-Shard $Bitmap 26 8 4 1 $C.ice
                Draw-Shard $Bitmap 8 25 3 -1 $C.cobalt
                Draw-Shard $Bitmap 25 25 3 1 $C.magenta
                Draw-Line $Bitmap $C.white 16 1 16 5 2
            }
        }
        'entropy_ice_power' {
            Draw-DragonHead $Bitmap 4 13 1
            Fill-Polygon $Bitmap $C.deep @(@(10,15),@(18,10),@(25,14),@(26,21),@(20,25),@(11,23))
            Fill-Polygon $Bitmap $C.armor @(@(11,16),@(18,12),@(23,15),@(23,20),@(18,23),@(12,21))
            Draw-Core $Bitmap 16 18 3
            Fill-Rect $Bitmap $C.goldDark 11 21 8 2
            if ($Tier -ge 4) {
                Draw-Wing $Bitmap 16 15 1
                Draw-Claw $Bitmap 12 24 1
                Fill-Polygon $Bitmap $C.cyan @(@(12,15),@(15,11),@(18,13),@(16,17))
                Fill-Polygon $Bitmap $C.cobalt @(@(18,13),@(22,11),@(24,15),@(21,18))
                Draw-TailArc $Bitmap $C.cobalt 26
            }
        }
        'entropy_ice_tenacity' {
            # A broad dragon scale contains the ordered lattice that disperses impact.
            Fill-Polygon $Bitmap $C.deep @(@(16,3),@(25,9),@(24,22),@(16,29),@(8,22),@(7,9))
            Fill-Polygon $Bitmap $C.armor @(@(16,6),@(22,10),@(21,20),@(16,25),@(11,20),@(10,10))
            Draw-RectOutline $Bitmap $C.cyan 12 10 9 12 1
            Draw-Line $Bitmap $C.ice 16 10 16 22 1
            Draw-Line $Bitmap $C.cobalt 12 14 20 14 1
            Draw-Line $Bitmap $C.cobalt 12 18 20 18 1
            Fill-Rect $Bitmap $C.goldDark 14 24 5 2
            if ($Tier -ge 4) {
                Fill-Polygon $Bitmap $C.violet @(@(2,8),@(7,11),@(7,15),@(2,13))
                Fill-Polygon $Bitmap $C.cobalt @(@(30,8),@(25,11),@(25,15),@(30,13))
                Fill-Polygon $Bitmap $C.ice @(@(3,21),@(8,19),@(9,23),@(5,27))
                Draw-Polyline $Bitmap $C.cyan @(@(4,6),@(9,9),@(10,13)) 2
                Draw-Polyline $Bitmap $C.ice @(@(28,6),@(23,9),@(22,13)) 2
                Draw-Polyline $Bitmap $C.cobalt @(@(5,25),@(10,22),@(11,19)) 2
            }
        }
        'magic_resistance' {
            # Negative magic strikes a six-sided frost ripple, then freezes and shatters.
            Fill-Polygon $Bitmap $C.deep @(@(16,7),@(23,11),@(23,21),@(16,25),@(9,21),@(9,11))
            Draw-Polyline $Bitmap $C.cyan @(@(16,8),@(23,12),@(23,20),@(16,24),@(9,20),@(9,12),@(16,8)) 2
            Draw-Core $Bitmap 16 16 3
            if ($Tier -ge 2) {
                Draw-Polyline $Bitmap $C.cobalt @(@(16,4),@(26,9),@(26,23),@(16,28),@(6,23),@(6,9),@(16,4)) 2
                Draw-Line $Bitmap $C.ice 10 8 14 6 1
            }
            if ($Tier -ge 3) {
                Fill-Polygon $Bitmap $C.violet @(@(2,13),@(6,10),@(8,14),@(5,17),@(1,16))
                Draw-Polyline $Bitmap $C.magenta @(@(2,13),@(6,14),@(4,17)) 2
                Draw-Shard $Bitmap 8 8 3 -1 $C.ice
                Draw-Shard $Bitmap 25 23 3 1 $C.cyan
            }
            if ($Tier -ge 4) {
                Draw-Polyline $Bitmap $C.ice @(@(16,2),@(28,8),@(29,20),@(25,27)) 1
                Draw-Polyline $Bitmap $C.cyan @(@(7,27),@(3,21),@(3,9),@(12,3)) 1
                Draw-Shard $Bitmap 27 7 3 1 $C.cyan
                Draw-Shard $Bitmap 4 25 3 -1 $C.ice
            }
        }
        'low_entropy_resistance' {
            Fill-Polygon $Bitmap $C.deep @(@(16,4),@(24,8),@(27,16),@(23,24),@(16,28),@(9,24),@(5,16),@(8,8))
            Fill-Polygon $Bitmap $C.armor @(@(16,7),@(22,10),@(24,16),@(21,22),@(16,25),@(11,22),@(8,16),@(11,10))
            Draw-Core $Bitmap 16 16 3
            Draw-Polyline $Bitmap $C.cyan @(@(16,6),@(23,10),@(25,16),@(22,23),@(16,26),@(9,23),@(7,16),@(10,9),@(16,6)) 1
            if ($Tier -ge 2) {
                Draw-Line $Bitmap $C.ice 10 11 22 21 1
                Draw-Line $Bitmap $C.cobalt 22 11 10 21 1
                Fill-Polygon $Bitmap $C.steel @(@(11,12),@(15,9),@(15,15),@(12,17))
                Fill-Polygon $Bitmap $C.cobalt @(@(21,12),@(17,9),@(17,15),@(20,17))
                Fill-Polygon $Bitmap $C.blue @(@(11,20),@(15,17),@(15,23),@(13,24))
                Fill-Polygon $Bitmap $C.cyan @(@(21,20),@(17,17),@(17,23),@(19,24))
            }
            if ($Tier -ge 3) {
                Fill-Polygon $Bitmap $C.violet @(@(2,13),@(6,9),@(7,15),@(4,20),@(1,18))
                Draw-Polyline $Bitmap $C.pale @(@(5,10),@(3,7),@(6,4)) 1
                Draw-Polyline $Bitmap $C.ice @(@(7,9),@(6,5),@(9,2)) 1
            }
            if ($Tier -ge 4) {
                Draw-Polyline $Bitmap $C.ice @(@(11,3),@(16,1),@(21,3)) 2
                Draw-Polyline $Bitmap $C.pale @(@(24,7),@(27,4),@(29,7)) 1
                Draw-Shard $Bitmap 27 24 3 1 $C.cyan
                Draw-Polyline $Bitmap $C.pale @(@(25,12),@(29,10),@(30,6)) 2
                Draw-Polyline $Bitmap $C.ice @(@(22,27),@(26,29),@(29,27)) 2
                Fill-Polygon $Bitmap $C.cobalt @(@(25,14),@(29,15),@(30,20),@(27,23),@(24,20))
            }
        }
        'entropy_chaos_breath' {
            Draw-DragonHead $Bitmap 3 16 1
            Fill-Polygon $Bitmap $C.violet @(@(16, 14), @(20, 10), @(22, 13), @(28, 8), @(26, 15), @(30, 18), @(23, 19), @(20, 23), @(18, 19))
            Draw-Line $Bitmap $C.cyan 14 16 26 15 2
            Draw-Line $Bitmap $C.magenta 18 18 28 10 2
            if ($Tier -ge 2) {
                Draw-Shard $Bitmap 21 24 4 -1 $C.magenta
                Fill-Polygon $Bitmap $C.violetDark @(@(18,11),@(24,8),@(29,12),@(27,18),@(20,20),@(16,16))
                Fill-Polygon $Bitmap $C.violet @(@(20,12),@(24,10),@(27,12),@(25,16),@(21,18),@(18,16))
            }
            if ($Tier -ge 3) {
                Fill-Polygon $Bitmap $C.deep @(@(20,9),@(25,4),@(30,5),@(27,10),@(30,13),@(24,13))
                Fill-Polygon $Bitmap $C.cyan @(@(22,9),@(26,5),@(29,6),@(26,10),@(28,12),@(24,11))
                Draw-Shard $Bitmap 24 8 4 1 $C.cyan
            }
            if ($Tier -ge 4) {
                Draw-Polyline $Bitmap $C.white @(@(15,13),@(20,8),@(27,6)) 1
                Fill-Polygon $Bitmap $C.magenta @(@(22,4),@(29,3),@(27,9),@(30,13),@(23,12),@(19,8))
                Draw-Line $Bitmap $C.ice 22 6 28 5 2
            }
        }
        default { throw "Unknown ability id: $Id" }
    }
}

function New-CoreAbility([int]$Level) {
    $bitmap = New-Canvas 32 32
    Draw-AbilityFrame $bitmap
    $tier = if ($Level -eq 0) { 1 } else { $Level }
    if ($tier -ge 3) {
        Fill-Polygon $bitmap $C.armor @(@(4, 12), @(10, 8), @(13, 13), @(10, 22), @(5, 20))
        Draw-Line $bitmap $C.cyan 5 13 10 10 1
    }
    if ($tier -ge 4) {
        Fill-Polygon $bitmap $C.cobalt @(@(28, 12), @(22, 8), @(19, 13), @(22, 22), @(27, 20))
        Draw-Line $bitmap $C.magenta 27 13 22 10 1
    }
    if ($tier -ge 2) {
        Fill-Polygon $bitmap $C.deep @(@(16, 4), @(23, 10), @(22, 23), @(16, 29), @(10, 23), @(9, 10))
        Draw-RectOutline $bitmap $C.cyan 10 9 13 15 1
    }
    if ($tier -ge 5) {
        Fill-Polygon $bitmap $C.deep @(@(14,9),@(9,4),@(2,6),@(7,13),@(2,21),@(11,20),@(15,16))
        Fill-Polygon $bitmap $C.armor @(@(12,10),@(8,6),@(4,7),@(9,12),@(5,18),@(11,17),@(14,14))
        Draw-Polyline $bitmap $C.cyan @(@(14,10),@(8,5),@(2,6)) 2
        Draw-Polyline $bitmap $C.gold @(@(14,12),@(9,8),@(4,7)) 1
        Set-Pixel $bitmap 2 6 $C.ice
    }
    if ($tier -ge 6) {
        Fill-Polygon $bitmap $C.deep @(@(18,9),@(23,4),@(30,6),@(25,13),@(30,21),@(21,20),@(17,16))
        Fill-Polygon $bitmap $C.armor @(@(20,10),@(24,6),@(28,7),@(23,12),@(27,18),@(21,17),@(18,14))
        Draw-Polyline $bitmap $C.cobalt @(@(18,10),@(24,5),@(30,6)) 2
        Draw-Polyline $bitmap $C.gold @(@(18,12),@(23,8),@(28,7)) 1
        Set-Pixel $bitmap 30 6 $C.ice
    }
    Fill-Polygon $bitmap $C.armor @(@(16, 6), @(20, 10), @(20, 23), @(16, 27), @(12, 23), @(12, 10))
    Draw-Line $bitmap $C.steel 12 10 16 6 1
    Draw-Line $bitmap $C.cyan 20 10 16 6 1
    Draw-Line $bitmap $C.goldDark 16 6 16 26 2
    Draw-Line $bitmap $C.gold 16 7 16 25 1
    if($tier -ge 3){Draw-Line $bitmap $C.gold 16 12 9 10 1}
    if($tier -ge 4){Draw-Line $bitmap $C.gold 16 12 23 10 1}
    Draw-Core $bitmap 16 16 5
    if ($tier -ge 7) {
        Draw-HornCrown $bitmap 16 8
        Draw-TailArc $bitmap $C.cobalt 26
        Draw-Shard $bitmap 5 8 4 -1 $C.cyan
        Draw-Shard $bitmap 27 9 4 1 $C.magenta
    }
    if ($Level -eq 0) { Reduce-UnlearnedGlyph $bitmap 'entropy_ice_core'; Draw-UnlearnedSeal $bitmap; Convert-ToGrayscale $bitmap }
    return $bitmap
}

function New-MagicAbility([int]$Level) {
    $bitmap = New-Canvas 32 32
    Draw-AbilityFrame $bitmap
    $tier = if ($Level -eq 0) { 1 } else { $Level }
    if ($tier -ge 8) { Draw-TailArc $bitmap $C.cobalt 25 }
    if ($tier -ge 4) { Draw-Wing $bitmap 16 16 -1 }
    if ($tier -ge 5) { Draw-Wing $bitmap 16 16 1 }
    if ($tier -ge 3) {
        Fill-Polygon $bitmap $C.deep @(@(11,18),@(21,18),@(23,24),@(16,30),@(9,24))
        Fill-Polygon $bitmap $C.armor @(@(13,19),@(19,19),@(20,23),@(16,27),@(12,23))
        Draw-Polyline $bitmap $C.cyan @(@(16,18),@(16,22),@(13,25),@(16,29),@(19,25),@(16,22)) 2
        Set-Pixel $bitmap 16 22 $C.gold
    }
    if ($tier -ge 6) { Draw-Claw $bitmap 8 21 1 }
    if ($tier -ge 7) { Draw-Claw $bitmap 24 21 -1 }
    if ($tier -ge 9) {
        Draw-Ring $bitmap $C.violet 16 16 13 1
        foreach ($q in @(@(16,3),@(29,16),@(16,29),@(3,16))) {
            Fill-Polygon $bitmap $C.cyan @(@($q[0],($q[1]-2)),@(($q[0]+2),$q[1]),@($q[0],($q[1]+2)),@(($q[0]-2),$q[1]))
        }
    }
    # The level-one anchor is already a dragon sternum, never a lone generic gem.
    Fill-Polygon $bitmap $C.deep @(@(8,10),@(13,7),@(15,13),@(12,18),@(8,16))
    Fill-Polygon $bitmap $C.armor @(@(24,10),@(19,7),@(17,13),@(20,18),@(24,16))
    Draw-Line $bitmap $C.cobalt 9 11 13 8 1
    Draw-Line $bitmap $C.cyan 23 11 19 8 1
    Fill-Polygon $bitmap $C.deep @(@(12,19),@(16,28),@(20,19),@(18,17),@(14,17))
    Draw-Line $bitmap $C.cyan 16 20 16 27 1
    if ($tier -ge 2) {
        Fill-Polygon $bitmap $C.deep @(@(13,10),@(9,6),@(5,3),@(8,11))
        Fill-Polygon $bitmap $C.armor @(@(19,10),@(23,6),@(27,3),@(24,11))
        Draw-HornCrown $bitmap 16 8
    }
    Draw-Core $bitmap 16 16 5
    if ($tier -ge 10) {
        Fill-Polygon $bitmap $C.deep @(@(4,4),@(10,4),@(14,10),@(9,12),@(3,9))
        Fill-Polygon $bitmap $C.cobalt @(@(28,4),@(22,4),@(18,10),@(23,12),@(29,9))
        Fill-Polygon $bitmap $C.cyan @(@(5,5),@(9,5),@(12,9),@(9,10),@(4,8))
        Fill-Polygon $bitmap $C.magenta @(@(27,5),@(23,5),@(20,9),@(23,10),@(28,8))
        Draw-Line $bitmap $C.white 7 5 11 9 2
        Draw-Line $bitmap $C.white 25 5 21 9 2
        Fill-Polygon $bitmap $C.cyan @(@(4,24),@(9,22),@(8,28),@(5,30))
        Fill-Polygon $bitmap $C.magenta @(@(28,24),@(23,22),@(24,28),@(27,30))
        Set-Pixel $bitmap 16 4 $C.white
        Set-Pixel $bitmap 4 16 $C.ice
        Set-Pixel $bitmap 28 16 $C.ice
    }
    if ($Level -eq 0) { Reduce-UnlearnedGlyph $bitmap 'entropy_ice_magic'; Draw-UnlearnedSeal $bitmap; Convert-ToGrayscale $bitmap }
    return $bitmap
}

function New-AbilityIcon([string]$Id, [int]$Level, [int]$MaxLevel) {
    if ($Id -eq 'entropy_ice_core') { return New-CoreAbility $Level }
    if ($Id -eq 'entropy_ice_magic') { return New-MagicAbility $Level }
    $bitmap = New-Canvas 32 32
    Draw-AbilityFrame $bitmap
    $tier = if ($Level -eq 0) { 1 } elseif ($MaxLevel -eq 1) { 4 } else { $Level }
    # Every family owns its learned-state anatomy.  A generic wing/core overlay made unrelated
    # passives collapse into the same frontal emblem and is intentionally not used here.
    Draw-SemanticGlyph $bitmap $Id $tier
    if ($Level -eq 0) {
        if($MaxLevel -gt 1){Reduce-UnlearnedGlyph $bitmap $Id}
        Draw-UnlearnedSeal $bitmap
        Convert-ToGrayscale $bitmap
    }
    return $bitmap
}

function Draw-MiniCore($Bitmap, [int]$CX = 9, [int]$CY = 9) {
    Fill-Polygon $Bitmap $C.deep @(@($CX,($CY-5)),@(($CX+5),$CY),@($CX,($CY+5)),@(($CX-5),$CY))
    Fill-Polygon $Bitmap $C.cyan @(@($CX,($CY-4)),@(($CX+4),$CY),@($CX,$CY))
    Fill-Polygon $Bitmap $C.cobalt @(@(($CX-4),$CY),@($CX,$CY),@($CX,($CY+4)))
    Fill-Polygon $Bitmap $C.magenta @(@($CX,($CY-2)),@(($CX+2),$CY),@($CX,($CY+2)),@(($CX-2),$CY))
    Set-Pixel $Bitmap $CX ($CY-2) $C.white
}

function New-EffectIcon([string]$Id) {
    $b = New-Canvas 18 18
    switch ($Id) {
        'entropy_ice_scale' {
            Fill-Polygon $b $C.deep @(@(9,1),@(15,6),@(13,14),@(9,17),@(5,14),@(3,6))
            Fill-Polygon $b $C.cobalt @(@(9,2),@(13,6),@(12,13),@(9,15),@(6,13),@(5,6))
            Draw-Polyline $b $C.midnight @(@(5,9),@(9,13),@(13,9)) 2
            Draw-Polyline $b $C.cobalt @(@(5,6),@(7,2),@(9,1)) 1
            Draw-Polyline $b $C.cyan @(@(13,6),@(11,2),@(9,1)) 1
            Set-Pixel $b 9 1 $C.gold
            Set-Pixel $b 9 7 $C.magenta
        }
        'entropy_ice_avatar_effect' {
            Fill-Polygon $b $C.deep @(@(9,1),@(16,5),@(15,13),@(9,17),@(3,13),@(2,5))
            Fill-Polygon $b $C.membrane @(@(3,6),@(7,4),@(8,10),@(4,12))
            Fill-Polygon $b $C.armor @(@(15,6),@(11,4),@(10,10),@(14,12))
            Draw-MiniCore $b 9 10
            Draw-Line $b $C.cobalt 7 5 4 1 1
            Draw-Line $b $C.cyan 11 5 14 1 1
            Set-Pixel $b 4 1 $C.gold
            Set-Pixel $b 14 1 $C.gold
        }
        'timeline_effect' {
            # Three offset side profiles split from one present-time anchor.
            Fill-Polygon $b $C.deep @(@(2,12),@(4,9),@(8,9),@(11,11),@(8,13),@(4,13))
            Fill-Polygon $b $C.cobalt @(@(3,11),@(5,10),@(8,10),@(10,11),@(7,12),@(4,12))
            Fill-Polygon $b $C.steel @(@(5,8),@(7,5),@(11,5),@(14,7),@(11,9),@(7,9))
            Fill-Polygon $b $C.blue @(@(6,7),@(8,6),@(11,6),@(13,7),@(10,8),@(7,8))
            Draw-Polyline $b $C.cyan @(@(4,10),@(6,6),@(8,2)) 1
            Draw-Polyline $b $C.magenta @(@(7,11),@(12,13),@(16,11)) 1
            Draw-Polyline $b $C.ice @(@(10,6),@(13,3),@(16,3)) 1
            Set-Pixel $b 8 10 $C.cyan
        }
        'entropy_ice_storm_effect' {
            # Inner and outer counter-rotating tracks carry several readable ice cones.
            Draw-Ring $b $C.cobalt 9 9 7 1
            Draw-Ring $b $C.cyan 9 9 4 1
            Fill-Polygon $b $C.cyan @(@(2,7),@(5,6),@(7,7),@(4,9))
            Fill-Polygon $b $C.ice @(@(13,2),@(14,5),@(13,7),@(12,4))
            Fill-Polygon $b $C.cobalt @(@(16,10),@(13,11),@(11,10),@(14,8))
            Fill-Polygon $b $C.pale @(@(5,16),@(5,13),@(7,11),@(7,14))
            Fill-Polygon $b $C.violet @(@(10,14),@(12,16),@(9,17),@(8,15))
            Set-Pixel $b 9 9 $C.magenta
        }
        'entropy_reduction_area_effect' {
            # Spherical latitude/longitude lattice with flow converging on the ordered core.
            Draw-Ring $b $C.cyan 9 9 7 1
            Draw-Ring $b $C.cobalt 9 9 4 1
            Draw-Line $b $C.ice 9 2 9 16 1
            Draw-Line $b $C.cobalt 3 9 15 9 1
            Draw-MiniCore $b 9 9
            Fill-Polygon $b $C.ice @(@(1,9),@(5,6),@(5,12))
            Fill-Polygon $b $C.cyan @(@(17,9),@(13,6),@(13,12))
        }
        'entropy_increase_area_effect' {
            # Faceted high-entropy polyhedron: bright vertices and outward leakage.
            Draw-Polyline $b $C.violet @(@(9,1),@(15,5),@(17,11),@(12,17),@(5,15),@(1,9),@(4,3),@(9,1)) 1
            Draw-Polyline $b $C.magenta @(@(4,3),@(15,5),@(5,15),@(17,11),@(1,9),@(12,17),@(9,1)) 1
            Draw-MiniCore $b 9 9
            Fill-Polygon $b $C.magenta @(@(1,9),@(5,6),@(5,12))
            Fill-Polygon $b $C.magenta @(@(17,9),@(13,6),@(13,12))
            Set-Pixel $b 9 1 $C.white
            Set-Pixel $b 12 17 $C.cyan
        }
        'time_stop' {
            Draw-Ring $b $C.cobalt 9 9 7 2
            Draw-Line $b $C.ice 9 3 9 15 2
            Draw-Line $b $C.cyan 3 9 15 9 2
            Set-Pixel $b 9 9 $C.magenta
            Draw-Line $b $C.cobalt 5 4 3 1 1
            Draw-Line $b $C.cyan 13 4 15 1 1
        }
        'time_slow' {
            Draw-MiniCore $b 11 9
            Draw-Polyline $b $C.cobalt @(@(14,3),@(8,2),@(3,6),@(2,12),@(6,16)) 2
            Draw-Polyline $b $C.cyan @(@(7,4),@(3,7),@(3,11)) 1
            Set-Pixel $b 1 14 $C.magenta
        }
        'time_acceleration' {
            Draw-MiniCore $b 7 9
            Draw-Polyline $b $C.cyan @(@(10,4),@(15,9),@(10,14)) 2
            Draw-Polyline $b $C.magenta @(@(13,3),@(17,9),@(13,15)) 2
            Set-Pixel $b 16 9 $C.white
        }
        'entropy_ice' {
            # Enlarged redraw of the existing 9x9 fractured diagonal crystal HUD language.
            Fill-Polygon $b $C.deep @(@(2,13),@(5,8),@(12,2),@(15,3),@(12,8),@(6,15))
            Fill-Polygon $b $C.cobalt @(@(4,13),@(6,8),@(12,3),@(13,4),@(10,9),@(6,14))
            Draw-Line $b $C.cyan 5 12 12 5 2
            Draw-Line $b $C.ice 7 12 13 6 1
            Fill-Polygon $b $C.magenta @(@(8,8),@(10,7),@(11,9),@(9,11),@(7,10))
            Fill-Polygon $b $C.cyan @(@(2,5),@(5,3),@(4,7))
            Fill-Polygon $b $C.cobalt @(@(13,12),@(17,10),@(15,14))
            Set-Pixel $b 2 14 $C.white
            Set-Pixel $b 4 15 $C.white
        }
        default { throw "Unknown effect id: $Id" }
    }
    return $b
}

function New-ManaIcon([string]$State) {
    $b = New-Canvas 9 9
    $outline = if ($State -eq 'empty') { $C.steel } else { $C.deep }
    Fill-Polygon $b $outline @(@(4,0),@(6,2),@(8,3),@(7,7),@(4,8),@(1,7),@(0,3),@(2,2))
    Draw-Line $b $(if($State -eq 'empty'){$C.mist}else{$C.cobalt}) 2 2 1 0 1
    Draw-Line $b $(if($State -eq 'empty'){$C.mist}else{$C.cyan}) 6 2 7 0 1
    if ($State -ne 'empty') {
        $fill = switch ($State) { 'full' {$C.cyan}; 'reserved' {$C.violet}; 'recovery' {$C.blue} }
        Fill-Polygon $b $fill @(@(4,1),@(7,4),@(4,7),@(1,4))
        Set-Pixel $b 4 4 $C.magenta
        if ($State -eq 'full') { Set-Pixel $b 4 2 $C.white }
        if ($State -eq 'recovery') { Set-Pixel $b 7 2 $C.ice; Set-Pixel $b 8 3 $C.cyan }
        if ($State -eq 'reserved') { Draw-Line $b $C.ice 2 6 6 2 1 }
    }
    return $b
}

function New-GrowthCrystal([string]$State) {
    $b = New-Canvas 8 16
    Fill-Polygon $b $C.deep @(@(4,0),@(7,5),@(6,13),@(4,15),@(2,13),@(1,5))
    $fill = if ($State -eq 'full') { $C.cyan } else { $C.steel }
    Fill-Polygon $b $fill @(@(4,2),@(6,6),@(5,12),@(4,14),@(3,12),@(2,6))
    Draw-Line $b $(if($State -eq 'full'){$C.ice}else{$C.mist}) 4 2 5 10 1
    Set-Pixel $b 3 8 $(if($State -eq 'full'){$C.magenta}else{$C.border})
    Set-Pixel $b 2 5 $C.magenta
    return $b
}

function New-GrowthArrow([string]$Direction, [string]$State) {
    $b = New-Canvas 12 16
    $side = if ($Direction -eq 'right') { 1 } else { -1 }
    $cx = if ($Direction -eq 'right') { 5 } else { 6 }
    $p = { param([int]$DX) $cx + ($side * $DX) }
    $body = if ($State -eq 'hover') { $C.cobalt } else { $C.armor }
    Fill-Polygon $b $C.deep @(
        @((& $p -4),5),@((& $p 1),5),@((& $p 1),1),@((& $p 6),8),@((& $p 1),15),@((& $p 1),11),@((& $p -4),11)
    )
    Fill-Polygon $b $body @(
        @((& $p -3),7),@((& $p 2),7),@((& $p 2),4),@((& $p 5),8),@((& $p 2),12),@((& $p 2),9),@((& $p -3),9)
    )
    Draw-Line $b $(if($State -eq 'hover'){$C.cyan}else{$C.steel}) (& $p -2) 7 (& $p 4) 8 1
    Set-Pixel $b (& $p 5) 8 $(if($State -eq 'hover'){$C.white}else{$C.pale})
    Set-Pixel $b (& $p 0) 5 $C.magenta
    return $b
}

function New-StageIcon([string]$Stage, [string]$State) {
    $b = New-Canvas 20 20
    $rank = @{ newborn=1; young=2; adult=3; ancient=4 }[$Stage]
    # DS stage grammar: one side-profile head that becomes larger and more crested with age.
    $back = 6 - [Math]::Min(2,$rank-1)
    $snout = 15 + [Math]::Min(2,$rank-1)
    Fill-Polygon $b $C.deep @(@(2,10),@($back,6),@(12,6),@($snout,9),@($snout,11),@(12,13),@(6,14),@(3,12))
    Fill-Polygon $b $C.cobalt @(@(4,10),@(($back+1),7),@(12,7),@(($snout-1),9),@(($snout-1),10),@(11,12),@(6,12))
    Set-Pixel $b 11 8 $C.cyan
    Set-Pixel $b 12 8 $C.white
    Fill-Polygon $b $C.cobalt @(@($back,7),@((5-$rank),(4-$rank)),@(($back+3),6))
    Fill-Polygon $b $C.cyan @(@(($back+1),6),@((6-$rank),(5-$rank)),@(($back+2),6))
    if ($rank -ge 2) {
        Fill-Polygon $b $C.cobalt @(@(8,6),@(5,1),@(11,5))
        Fill-Polygon $b $C.cyan @(@(8,5),@(6,1),@(10,5))
        Set-Pixel $b 6 1 $C.ice
    }
    if ($rank -ge 3) {
        Fill-Polygon $b $C.cobalt @(@(11,6),@(12,0),@(14,6))
        Fill-Polygon $b $C.cyan @(@(12,5),@(13,1),@(13,5))
        Set-Pixel $b 13 1 $C.white
        Fill-Polygon $b $C.armor @(@(5,14),@(3,17),@(3,19),@(8,17),@(9,14))
        Draw-Line $b $C.cyan 5 15 3 18 1
    }
    if ($rank -ge 4) {
        Fill-Polygon $b $C.cobalt @(@(5,7),@(1,2),@(7,6))
        Fill-Polygon $b $C.cyan @(@(5,6),@(2,2),@(6,6))
        Set-Pixel $b 2 1 $C.ice
        Draw-Line $b $C.ice 16 7 18 5 1
    }
    Draw-Line $b $C.midnight 10 11 $snout 11 1
    Fill-Polygon $b $C.cobalt @(@(8,12),@($snout,12),@(($snout-2),14),@(10,15),@(6,14))
    # Gold throat plates sit below the jaw, never on the horn tips.
    Fill-Polygon $b $C.goldDark @(@(6,14),@(10,15),@(9,18),@(6,17),@(5,15))
    Fill-Rect $b $C.gold 7 15 (2+[Math]::Min(1,$rank-1)) 2
    Set-Pixel $b ($snout-1) 9 $C.midnight
    if ($State -eq 'main') { Convert-ToGrayscale $b }
    return $b
}

function Draw-BannerDragon($Bitmap, [int]$YOffset, [bool]$Gray) {
    # DS banner grammar is a large side-profile portrait: head, neck and part of one folded wing.
    $py = { param([int]$DY) $YOffset + $DY }
    # Long blocky muzzle and heavy jaw.
    Fill-Polygon $Bitmap $C.deep @(@(2,(&$py 38)),@(7,(&$py 25)),@(20,(&$py 18)),@(35,(&$py 23)),@(46,(&$py 34)),@(45,(&$py 45)),@(31,(&$py 51)),@(13,(&$py 49)))
    Fill-Polygon $Bitmap $C.cobalt @(@(3,(&$py 37)),@(9,(&$py 28)),@(21,(&$py 22)),@(34,(&$py 26)),@(43,(&$py 34)),@(42,(&$py 41)),@(29,(&$py 46)),@(12,(&$py 45)))
    Fill-Polygon $Bitmap $C.blue @(@(7,(&$py 32)),@(20,(&$py 25)),@(34,(&$py 29)),@(41,(&$py 35)),@(31,(&$py 37)),@(11,(&$py 39)))
    Draw-Line $Bitmap $C.cyan 3 (&$py 41) 28 (&$py 44) 2
    Set-Pixel $Bitmap 29 (&$py 30) $C.cyan
    Set-Pixel $Bitmap 30 (&$py 30) $C.white
    # Three ice crest clusters; gold remains at their load-bearing roots.
    foreach($horn in @(@(12,24,5,7),@(20,22,10,5),@(29,25,18,12))){
        $hx=$horn[0];$hy=$horn[1];$tx=$horn[2];$ty=$horn[3]
        Fill-Rect $Bitmap $C.goldDark ($hx-1) (&$py ($hy-1)) 3 3
        Fill-Polygon $Bitmap $C.cobalt @(@(($hx-2),(&$py ($hy+1))),@($tx,(&$py $ty)),@(($hx+3),(&$py ($hy+2))))
        Fill-Polygon $Bitmap $C.cyan @(@(($hx-1),(&$py $hy)),@(($tx+1),(&$py ($ty+1))),@(($hx+2),(&$py ($hy+1))))
        Set-Pixel $Bitmap ($tx+1) (&$py ($ty+1)) $C.ice
    }
    Draw-Line $Bitmap $C.midnight 17 (&$py 40) 43 (&$py 41) 2
    Fill-Polygon $Bitmap $C.cobalt @(@(14,(&$py 42)),@(43,(&$py 42)),@(37,(&$py 49)),@(20,(&$py 51)),@(10,(&$py 47)))
    # Neck descends through the full banner and carries blocky throat/belly armour.
    Fill-Polygon $Bitmap $C.deep @(@(17,(&$py 44)),@(34,(&$py 43)),@(41,(&$py 67)),@(37,(&$py 99)),@(31,(&$py 137)),@(9,(&$py 139)),@(15,(&$py 103)),@(10,(&$py 70)))
    Fill-Polygon $Bitmap $C.armor @(@(20,(&$py 47)),@(31,(&$py 46)),@(37,(&$py 68)),@(33,(&$py 99)),@(28,(&$py 132)),@(13,(&$py 134)),@(18,(&$py 101)),@(14,(&$py 71)))
    Draw-Polyline $Bitmap $C.cyan @(@(33,(&$py 49)),@(38,(&$py 68)),@(34,(&$py 98)),@(29,(&$py 131))) 2
    foreach($plateY in 52,62,73,84,95,106,117,128){
        Fill-Polygon $Bitmap $C.goldDark @(@(15,(&$py $plateY)),@(21,(&$py ($plateY-2))),@(23,(&$py ($plateY+2))),@(17,(&$py ($plateY+5))))
        Fill-Rect $Bitmap $C.gold 18 (&$py ($plateY+1)) 4 3
    }
    # One folded bat wing, with a gold root and one structural gold rib.
    Fill-Polygon $Bitmap $C.deep @(@(33,(&$py 67)),@(47,(&$py 55)),@(44,(&$py 88)),@(47,(&$py 119)),@(34,(&$py 105)),@(27,(&$py 132)),@(25,(&$py 89)))
    Fill-Polygon $Bitmap $C.armor @(@(35,(&$py 69)),@(44,(&$py 62)),@(41,(&$py 87)),@(44,(&$py 111)),@(34,(&$py 99)),@(29,(&$py 121)),@(29,(&$py 86)))
    Fill-Polygon $Bitmap $C.cobalt @(@(36,(&$py 72)),@(42,(&$py 68)),@(39,(&$py 87)),@(42,(&$py 103)),@(34,(&$py 94)),@(31,(&$py 111)),@(31,(&$py 84)))
    Fill-Rect $Bitmap $C.goldDark 29 (&$py 68) 5 7
    Draw-Polyline $Bitmap $C.gold @(@(32,(&$py 71)),@(43,(&$py 62)),@(40,(&$py 88)),@(43,(&$py 110))) 2
    Draw-Polyline $Bitmap $C.cyan @(@(34,(&$py 69)),@(46,(&$py 57)),@(43,(&$py 88))) 1
    if ($Gray) {
        for ($y=$YOffset; $y -lt ($YOffset+147); $y++) {
            for ($x=0; $x -lt 49; $x++) {
                $p=$Bitmap.GetPixel($x,$y); if($p.A -eq 0){continue}
                $g=[int][Math]::Round((0.2126*$p.R)+(0.7152*$p.G)+(0.0722*$p.B))
                $Bitmap.SetPixel($x,$y,[Drawing.Color]::FromArgb(255,$g,$g,$g))
            }
        }
    }
}

function New-Banner() {
    $b=New-Canvas 49 294
    Draw-BannerDragon $b 0 $false
    Draw-BannerDragon $b 147 $true
    return $b
}

function Draw-CastDragon($Bitmap, [int]$Side) {
    # ONE continuous reclining dragon. The central torso is implied behind the UI aperture.
    # Left: upward-curled tail, hindquarters, rear legs and the single folded wing.
    Draw-Polyline $Bitmap $C.deep @(@(29,31),@(17,34),@(7,30),@(4,20),@(8,10),@(14,5)) 6
    Draw-Polyline $Bitmap $C.cobalt @(@(29,31),@(17,33),@(9,29),@(7,20),@(10,11),@(14,6)) 3
    Fill-Rect $Bitmap $C.goldDark 6 20 7 4
    Fill-Rect $Bitmap $C.gold 8 20 5 3
    Fill-Polygon $Bitmap $C.deep @(@(23,23),@(43,18),@(76,22),@(77,36),@(54,38),@(31,35))
    Fill-Polygon $Bitmap $C.armor @(@(27,24),@(45,21),@(76,24),@(76,33),@(54,35),@(32,33))
    Fill-Polygon $Bitmap $C.cobalt @(@(29,9),@(45,2),@(73,9),@(57,15),@(75,24),@(48,20),@(31,28),@(37,16))
    Fill-Polygon $Bitmap $C.armor @(@(35,10),@(46,5),@(66,9),@(52,14),@(68,21),@(48,17),@(34,23),@(40,14))
    Draw-Polyline $Bitmap $C.goldDark @(@(34,23),@(39,10),@(47,4),@(70,10)) 3
    Draw-Polyline $Bitmap $C.gold @(@(36,22),@(41,11),@(48,6),@(67,10)) 1
    Draw-Polyline $Bitmap $C.cyan @(@(31,9),@(45,2),@(73,9)) 2
    foreach($leg in @(@(37,31),@(59,31))){
        $lx=$leg[0];$ly=$leg[1]
        Fill-Rect $Bitmap $C.goldDark $lx $ly 5 4
        Draw-Line $Bitmap $C.cobalt ($lx+2) ($ly+2) ($lx+1) 38 3
        Draw-Line $Bitmap $C.ice ($lx+1) 38 ($lx-2) 40 1
        Draw-Line $Bitmap $C.ice ($lx+1) 38 ($lx+3) 40 1
    }
    # Right: rising neck, long muzzle, three ice crests, gold throat and foreclaws.
    Fill-Polygon $Bitmap $C.deep @(@(114,24),@(132,19),@(142,10),@(158,8),@(171,14),@(166,29),@(146,36),@(114,36))
    Fill-Polygon $Bitmap $C.armor @(@(114,26),@(132,22),@(144,13),@(157,11),@(166,15),@(162,26),@(145,33),@(114,33))
    Draw-Polyline $Bitmap $C.cyan @(@(115,25),@(132,21),@(143,11)) 2
    Fill-Polygon $Bitmap $C.deep @(@(143,10),@(154,6),@(172,8),@(181,12),@(194,14),@(193,23),@(178,25),@(162,23),@(148,20))
    Fill-Polygon $Bitmap $C.cobalt @(@(146,11),@(156,8),@(171,10),@(180,14),@(191,15),@(191,20),@(177,22),@(163,20),@(150,18))
    Draw-Line $Bitmap $C.cyan 162 20 190 19 2
    Set-Pixel $Bitmap 171 13 $C.cyan
    Set-Pixel $Bitmap 172 13 $C.white
    foreach($horn in @(@(151,9,146,1),@(158,8,156,0),@(165,9,168,2))){
        Fill-Rect $Bitmap $C.goldDark ($horn[0]-1) ($horn[1]-1) 3 3
        Fill-Polygon $Bitmap $C.cobalt @(@(($horn[0]-2),($horn[1]+1)),@($horn[2],$horn[3]),@(($horn[0]+3),($horn[1]+2)))
        Fill-Polygon $Bitmap $C.cyan @(@(($horn[0]-1),$horn[1]),@(($horn[2]+1),($horn[3]+1)),@(($horn[0]+2),($horn[1]+1)))
        Set-Pixel $Bitmap $horn[2] $horn[3] $C.ice
    }
    Draw-Line $Bitmap $C.midnight 165 21 192 21 2
    Fill-Polygon $Bitmap $C.cobalt @(@(162,21),@(192,22),@(186,26),@(170,26),@(158,23))
    Set-Pixel $Bitmap 190 17 $C.midnight
    foreach($plateY in 23,27,31){
        Fill-Polygon $Bitmap $C.goldDark @(@(146,$plateY),@(157,($plateY-2)),@(160,($plateY+2)),@(149,($plateY+5)))
        Fill-Rect $Bitmap $C.gold 150 ($plateY+1) 7 3
    }
    foreach($leg in @(@(161,31),@(181,30))){
        $lx=$leg[0];$ly=$leg[1]
        Fill-Rect $Bitmap $C.goldDark $lx $ly 5 4
        Draw-Line $Bitmap $C.cobalt ($lx+2) ($ly+2) ($lx+2) 38 3
        Draw-Line $Bitmap $C.ice ($lx+2) 38 ($lx-1) 40 1
        Draw-Line $Bitmap $C.ice ($lx+2) 38 ($lx+5) 40 1
    }
}

function New-CastBar() {
    $b=New-Canvas 196 47
    Draw-CastDragon $b 1
    # The DS progress rail is one uninterrupted uniform strip.
    Fill-Rect $b $C.deep 2 41 191 4
    Draw-Line $b $C.border 0 40 195 40 1
    Draw-Line $b $C.midnight 0 45 195 45 2
    Set-Pixel $b 0 45 $C.goldDark; Set-Pixel $b 195 45 $C.goldDark
    return $b
}

function New-Soul() {
    $b=New-Canvas 16 16
    # Tiny side-profile long muzzle plus one folded wing and a fractured entropy core.
    Fill-Polygon $b $C.deep @(@(1,7),@(4,4),@(9,4),@(12,6),@(15,7),@(15,10),@(10,11),@(5,10),@(2,9))
    Fill-Polygon $b $C.cobalt @(@(2,7),@(5,5),@(9,5),@(12,7),@(14,7),@(14,9),@(9,9),@(5,8))
    Set-Pixel $b 9 6 $C.cyan
    Set-Pixel $b 10 6 $C.white
    Fill-Polygon $b $C.cobalt @(@(5,5),@(2,0),@(8,4))
    Fill-Polygon $b $C.cyan @(@(5,4),@(3,0),@(7,4))
    Fill-Polygon $b $C.cobalt @(@(8,5),@(7,0),@(11,4))
    Fill-Polygon $b $C.cyan @(@(9,4),@(8,0),@(10,4))
    Set-Pixel $b 3 0 $C.ice; Set-Pixel $b 8 0 $C.white
    Draw-Line $b $C.midnight 8 9 15 9 1
    Fill-Polygon $b $C.cobalt @(@(6,9),@(14,10),@(11,12),@(7,12),@(4,10))
    Fill-Rect $b $C.goldDark 5 9 5 3
    Fill-Rect $b $C.gold 7 10 3 3
    Fill-Polygon $b $C.deep @(@(4,9),@(0,10),@(1,15),@(5,13),@(8,15),@(7,10))
    Fill-Polygon $b $C.armor @(@(4,10),@(2,11),@(2,14),@(5,12),@(7,14),@(6,11))
    Draw-Line $b $C.gold 4 10 2 14 1
    Fill-Polygon $b $C.cyan @(@(11,10),@(14,12),@(12,15),@(9,13))
    Set-Pixel $b 11 12 $C.magenta
    Set-Pixel $b 12 13 $C.void
    Set-Pixel $b 10 14 $C.ice
    return $b
}

function Draw-FoodGlyph($Bitmap, [int]$OffsetX, [int]$Index) {
    $x = $OffsetX
    switch ($Index) {
        0 { # neutral ration / no affinity
            Draw-Polyline $Bitmap $C.deep @(@(($x+1),1),@(($x+4),3),@(($x+7),7)) 3
            Draw-Line $Bitmap $C.steel ($x+1) 1 ($x+5) 5 1
        }
        1 { # large affinity cue
            Fill-Polygon $Bitmap $C.goldDark @(@(($x+5),0),@(($x+8),2),@(($x+6),5),@(($x+8),8),@(($x+4),7),@(($x+3),3))
            Draw-Line $Bitmap $C.cyan ($x+5) 1 ($x+6) 6 1
            Set-Pixel $Bitmap ($x+7) 2 $C.ice
        }
        2 { # small affinity remnant
            Fill-Polygon $Bitmap $C.gold @(@(($x+6),5),@(($x+8),6),@(($x+7),8),@(($x+5),7))
            Set-Pixel $Bitmap ($x+7) 5 $C.ice
        }
        3 { # principal hunger/affinity burst
            Fill-Polygon $Bitmap $C.deep @(@(($x+4),0),@(($x+8),4),@(($x+5),8),@(($x+1),7),@($x,3))
            Fill-Polygon $Bitmap $C.cobalt @(@(($x+4),1),@(($x+7),4),@(($x+4),7),@(($x+1),5))
            Draw-Line $Bitmap $C.cyan ($x+2) 5 ($x+6) 2 1
            Set-Pixel $Bitmap ($x+4) 4 $C.magenta
        }
        { $_ -ge 4 -and $_ -le 11 } {
            $pair = [Math]::Floor(($Index - 4) / 2)
            $half = (($Index - 4) % 2) -eq 1
            switch ($pair) {
                0 { # slender ordered ice cone
                    Fill-Polygon $Bitmap $C.deep @(@(($x+4),0),@(($x+7),3),@(($x+5),8),@(($x+2),6))
                    if($half){Fill-Polygon $Bitmap $C.transparent @(@($x,0),@(($x+4),0),@(($x+4),8),@($x,8))}
                    Draw-Line $Bitmap $C.cyan ($x+4) 1 ($x+5) 7 1
                }
                1 { # broad entropy scale
                    Fill-Polygon $Bitmap $C.deep @(@(($x+4),0),@(($x+8),3),@(($x+6),8),@(($x+4),6),@(($x+2),8),@($x,3))
                    Fill-Polygon $Bitmap $C.cobalt @(@(($x+4),1),@(($x+7),3),@(($x+4),6),@(($x+1),3))
                    if($half){Fill-Polygon $Bitmap $C.transparent @(@($x,0),@(($x+4),0),@(($x+4),8),@($x,8))}
                    Set-Pixel $Bitmap ($x+4) 3 $C.gold
                }
                2 { # short unstable bipyramid
                    Fill-Polygon $Bitmap $C.violetDark @(@(($x+4),0),@(($x+8),4),@(($x+4),8),@($x,4))
                    Fill-Polygon $Bitmap $C.violet @(@(($x+4),1),@(($x+7),4),@(($x+4),7),@(($x+2),4))
                    if($half){Fill-Polygon $Bitmap $C.transparent @(@($x,0),@(($x+4),0),@(($x+4),8),@($x,8))}
                    Draw-Line $Bitmap $C.magenta ($x+3) 2 ($x+5) 6 1
                }
                3 { # hooked dragon tooth
                    Fill-Polygon $Bitmap $C.deep @(@(($x+1),1),@(($x+6),1),@(($x+8),3),@(($x+5),4),@(($x+4),8),@(($x+2),5))
                    if($half){Fill-Polygon $Bitmap $C.transparent @(@($x,0),@(($x+4),0),@(($x+4),8),@($x,8))}
                    Draw-Line $Bitmap $C.ice ($x+2) 2 ($x+6) 2 1
                    Set-Pixel $Bitmap ($x+5) 4 $C.cyan
                }
            }
        }
        12 { # rejected / harmful food
            Draw-Polyline $Bitmap $C.violetDark @(@(($x+4),0),@(($x+8),3),@(($x+7),7),@(($x+4),8),@(($x+1),7),@($x,3),@(($x+4),0)) 2
            Draw-Line $Bitmap $C.magenta ($x+1) 7 ($x+7) 1 1
        }
        13 { # accepted / matching food
            Draw-Polyline $Bitmap $C.cobalt @(@(($x+4),0),@(($x+8),3),@(($x+7),7),@(($x+4),8),@(($x+1),7),@($x,3),@(($x+4),0)) 2
            Draw-Polyline $Bitmap $C.cyan @(@(($x+2),4),@(($x+4),6),@(($x+7),2)) 1
        }
        default { throw "Unexpected food atlas cell: $Index" }
    }
}

function New-FoodAtlas() {
    $b=New-Canvas 256 256
    for($i=0;$i -lt 14;$i++){Draw-FoodGlyph $b ($i*9) $i}
    return $b
}

function New-FoodTooltip() {
    $b=New-Canvas 27 18
    # Three diet glyphs: ordered cone, dragon scale and unstable bipyramid.
    Fill-Polygon $b $C.deep @(@(4,0),@(7,3),@(5,8),@(2,6))
    Draw-Line $b $C.cyan 4 1 5 7 1
    Set-Pixel $b 4 1 $C.white

    Fill-Polygon $b $C.deep @(@(13,0),@(17,3),@(15,8),@(13,6),@(11,8),@(9,3))
    Fill-Polygon $b $C.cobalt @(@(13,1),@(16,3),@(13,6),@(10,3))
    Set-Pixel $b 13 3 $C.gold

    Fill-Polygon $b $C.violetDark @(@(22,0),@(26,4),@(22,8),@(18,4))
    Fill-Polygon $b $C.violet @(@(22,1),@(25,4),@(22,7),@(20,4))
    Draw-Line $b $C.magenta 21 2 23 6 1

    # Matching saturation row uses three distinct crystal-flow traces.
    Draw-Polyline $b $C.deep @(@(1,15),@(3,11),@(7,10),@(8,14),@(5,17)) 2
    Draw-Polyline $b $C.cyan @(@(2,15),@(4,12),@(7,11)) 1
    Set-Pixel $b 6 15 $C.ice

    Draw-Polyline $b $C.deep @(@(10,10),@(13,9),@(16,11),@(16,16),@(13,17),@(10,15)) 2
    Draw-Line $b $C.gold 13 10 13 16 1
    Set-Pixel $b 15 13 $C.cyan

    Draw-Polyline $b $C.violetDark @(@(19,16),@(21,11),@(25,10),@(26,14),@(23,17)) 2
    Draw-Polyline $b $C.magenta @(@(20,15),@(22,12),@(25,11)) 1
    Set-Pixel $b 24 15 $C.ice
    return $b
}

function New-CorrodedCore() {
    $b=New-Canvas 32 32
    Draw-AbilityFrame $b
    Draw-Wing $b 16 17 -1
    Draw-Wing $b 16 17 1
    Draw-Core $b 16 16 6
    Draw-HornCrown $b 16 8
    Fill-Polygon $b $C.void @(@(13,7),@(17,11),@(14,15),@(19,18),@(15,24),@(12,19),@(14,16),@(10,13))
    Draw-Polyline $b $C.magenta @(@(13,7),@(17,11),@(14,15),@(19,18),@(15,24)) 2
    Draw-Line $b $C.violetDark 7 24 11 20 2
    Draw-Line $b $C.violetDark 25 24 21 20 2
    return $b
}

$abilities = [ordered]@{
    entropy_order_missile       = 4
    entropy_reverse_scale       = 4
    entropy_exile_breath        = 1
    natural_entropy_change      = 1
    entropy_balance_law         = 1
    entropy_ice_magic           = 10
    entropy_ice_core            = 7
    entropy_to_order            = 4
    entropy_ice_claw_and_teeth  = 4
    entropy_ice_wings           = 1
    entropy_ice_spin            = 1
    entropy_ice_avatar          = 4
    entropy_ice_timeline        = 1
    entropy_ice_area            = 4
    entropy_ice_storm           = 1
    entropy_rift_leap           = 4
    entropy_ice_condensation    = 4
    entropy_ice_revival         = 1
    entropy_ice_power           = 1
    entropy_ice_tenacity        = 1
    magic_resistance            = 4
    low_entropy_resistance      = 4
    entropy_chaos_breath        = 4
}

foreach($entry in $abilities.GetEnumerator()){
    for($level=0;$level -le [int]$entry.Value;$level++){
        $b=New-AbilityIcon $entry.Key $level ([int]$entry.Value)
        Save-Bitmap $b ("{0}_{1}_level_{2}_32x32.png" -f $entry.Key,$StyleId,$level)
    }
}

$effects = @(
    'entropy_ice_scale','entropy_ice_avatar_effect','timeline_effect','entropy_ice_storm_effect',
    'entropy_reduction_area_effect','entropy_increase_area_effect','time_stop','time_slow',
    'time_acceleration','entropy_ice'
)
foreach($effect in $effects){
    Save-Bitmap (New-EffectIcon $effect) ("{0}_{1}_state_visible_18x18.png" -f $effect,$StyleId)
}

Save-Bitmap (New-CastBar) ("cast_bar_{0}_state_frame_196x47.png" -f $StyleId)
foreach($state in @('full','reserved','recovery','empty')){
    Save-Bitmap (New-ManaIcon $state) ("mana_{0}_state_{1}_9x9.png" -f $StyleId,$state)
}
foreach($state in @('empty','full')){
    Save-Bitmap (New-GrowthCrystal $state) ("growth_crystal_{0}_state_{1}_8x16.png" -f $StyleId,$state)
}
foreach($direction in @('left','right')){
    foreach($state in @('main','hover')){
        Save-Bitmap (New-GrowthArrow $direction $state) ("growth_arrow_{0}_{1}_{2}_12x16.png" -f $StyleId,$direction,$state)
    }
}
foreach($stage in @('newborn','young','adult','ancient')){
    foreach($state in @('main','hover')){
        Save-Bitmap (New-StageIcon $stage $state) ("stage_icons_{0}_{1}_{2}_20x20.png" -f $StyleId,$stage,$state)
    }
}
Save-Bitmap (New-Banner) ("altar_banner_{0}_state_sheet_49x294.png" -f $StyleId)
Save-Bitmap (New-FoodAtlas) ("food_sprites_{0}_state_atlas_256x256.png" -f $StyleId)
Save-Bitmap (New-FoodTooltip) ("food_tooltip_icons_{0}_state_sheet_27x18.png" -f $StyleId)
Save-Bitmap (New-Soul) ("entropy_ice_dragon_soul_{0}_state_default_16x16.png" -f $StyleId)
Save-Bitmap (New-CorrodedCore) ("entropy_corroded_core_{0}_state_concept_32x32.png" -f $StyleId)

# Static validation: exact count, dimensions encoded in filenames, 32-bit alpha,
# no partial alpha, grayscale level zero, and readable per-level deltas.
$files = @(Get-ChildItem -LiteralPath $ResolvedOutput -File -Filter '*.png')
if($files.Count -ne 128){throw "Expected 128 PNG files, found $($files.Count)"}

$validation = [ordered]@{
    files = $files.Count
    dimension_errors = 0
    partial_alpha_errors = 0
    level_zero_color_errors = 0
    sequence_delta_errors = 0
    identity_gold_errors = 0
    contract_errors = 0
    minimum_adjacent_changed_pixels = [int]::MaxValue
}

$goldArgb = @($C.gold.ToArgb(), $C.goldLight.ToArgb(), $C.goldDark.ToArgb())
foreach($file in $files){
    if($file.Name -notmatch '_([0-9]+)x([0-9]+)\.png$'){throw "Missing encoded dimensions: $($file.Name)"}
    $expectedW=[int]$Matches[1];$expectedH=[int]$Matches[2]
    $b=[Drawing.Bitmap]::new($file.FullName)
    try{
        if($b.Width -ne $expectedW -or $b.Height -ne $expectedH){$validation.dimension_errors++}
        $identityPixels = 0
        $identityGoldPixels = 0
        for($y=0;$y -lt $b.Height;$y++){
            for($x=0;$x -lt $b.Width;$x++){
                $p=$b.GetPixel($x,$y)
                if($p.A -ne 0 -and $p.A -ne 255){$validation.partial_alpha_errors++}
                $isIdentitySample = (
                    ($file.Name -like 'altar_banner_*' -and $y -lt 147) -or
                    ($file.Name -like 'cast_bar_*' -and $y -lt 40) -or
                    ($file.Name -like 'entropy_ice_dragon_soul_*') -or
                    ($file.Name -like 'stage_icons_*_hover_20x20.png')
                )
                if($isIdentitySample -and $p.A -gt 0){
                    $identityPixels++
                    if($goldArgb -contains $p.ToArgb()){$identityGoldPixels++}
                }
                if($file.Name -match '_level_0_32x32\.png$' -and $p.A -gt 0 -and ($p.R -ne $p.G -or $p.G -ne $p.B)){
                    $validation.level_zero_color_errors++
                }
            }
        }
        if($identityPixels -gt 0){
            $ratio = 100.0 * $identityGoldPixels / $identityPixels
            $minimum = if($file.Name -like 'entropy_ice_dragon_soul_*'){4.0}else{5.0}
            $maximum = if($file.Name -like 'entropy_ice_dragon_soul_*'){22.0}elseif($file.Name -like 'stage_icons_*'){18.0}else{16.0}
            if($ratio -lt $minimum -or $ratio -gt $maximum){$validation.identity_gold_errors++}
        }
    } finally {$b.Dispose()}
}

foreach($entry in $abilities.GetEnumerator()){
    for($level=0;$level -lt [int]$entry.Value;$level++){
        $aPath=Join-Path $ResolvedOutput ("{0}_{1}_level_{2}_32x32.png" -f $entry.Key,$StyleId,$level)
        $bPath=Join-Path $ResolvedOutput ("{0}_{1}_level_{2}_32x32.png" -f $entry.Key,$StyleId,($level+1))
        $a=[Drawing.Bitmap]::new($aPath);$b=[Drawing.Bitmap]::new($bPath)
        $changed=0
        try{
            for($y=0;$y -lt 32;$y++){for($x=0;$x -lt 32;$x++){
                if($a.GetPixel($x,$y).ToArgb() -ne $b.GetPixel($x,$y).ToArgb()){$changed++}
            }}
        } finally {$a.Dispose();$b.Dispose()}
        if($changed -lt $validation.minimum_adjacent_changed_pixels){$validation.minimum_adjacent_changed_pixels=$changed}
        $requiredDelta = if([int]$entry.Value -eq 1){20}elseif([int]$entry.Value -eq 4){12}else{8}
        if($changed -lt $requiredDelta){$validation.sequence_delta_errors++}
    }
}

function Test-SameAlpha([string]$LeftName, [string]$RightName){
    $left=[Drawing.Bitmap]::new((Join-Path $ResolvedOutput $LeftName))
    $right=[Drawing.Bitmap]::new((Join-Path $ResolvedOutput $RightName))
    try{
        for($y=0;$y -lt $left.Height;$y++){
            for($x=0;$x -lt $left.Width;$x++){
                if($left.GetPixel($x,$y).A -ne $right.GetPixel($x,$y).A){return $false}
            }
        }
        return $true
    } finally {$left.Dispose();$right.Dispose()}
}

$cast=[Drawing.Bitmap]::new((Join-Path $ResolvedOutput "cast_bar_${StyleId}_state_frame_196x47.png"))
try{
    for($y=3;$y -le 38;$y++){for($x=78;$x -le 113;$x++){
        if($cast.GetPixel($x,$y).A -ne 0){$validation.contract_errors++}
    }}
    $fillColors=[Collections.Generic.HashSet[int]]::new()
    for($y=41;$y -le 44;$y++){for($x=2;$x -le 192;$x++){
        [void]$fillColors.Add($cast.GetPixel($x,$y).ToArgb())
    }}
    if($fillColors.Count -gt 1){$validation.contract_errors++}
} finally {$cast.Dispose()}

$banner=[Drawing.Bitmap]::new((Join-Path $ResolvedOutput "altar_banner_${StyleId}_state_sheet_49x294.png"))
try{
    for($y=0;$y -lt 147;$y++){for($x=0;$x -lt 49;$x++){
        if($banner.GetPixel($x,$y).A -ne $banner.GetPixel($x,$y+147).A){$validation.contract_errors++}
    }}
} finally {$banner.Dispose()}

if(-not(Test-SameAlpha "growth_crystal_${StyleId}_state_empty_8x16.png" "growth_crystal_${StyleId}_state_full_8x16.png")){$validation.contract_errors++}
foreach($direction in @('left','right')){
    if(-not(Test-SameAlpha "growth_arrow_${StyleId}_${direction}_main_12x16.png" "growth_arrow_${StyleId}_${direction}_hover_12x16.png")){$validation.contract_errors++}
}
foreach($stage in @('newborn','young','adult','ancient')){
    if(-not(Test-SameAlpha "stage_icons_${StyleId}_${stage}_main_20x20.png" "stage_icons_${StyleId}_${stage}_hover_20x20.png")){$validation.contract_errors++}
}

if($validation.dimension_errors -or $validation.partial_alpha_errors -or $validation.level_zero_color_errors -or $validation.sequence_delta_errors -or $validation.identity_gold_errors -or $validation.contract_errors){
    throw ($validation | ConvertTo-Json -Compress)
}

$validation | ConvertTo-Json
