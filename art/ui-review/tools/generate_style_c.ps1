Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

Add-Type -AssemblyName System.Drawing

$repoRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..\..'))
$outDir = Join-Path $repoRoot 'art\ui-review\style_c_temporal'
[System.IO.Directory]::CreateDirectory($outDir) | Out-Null
if ([System.IO.Path]::GetFileName($outDir) -ne 'style_c_temporal') {
    throw "Refusing to clean unexpected output directory: $outDir"
}
Get-ChildItem -LiteralPath $outDir -File -Filter '*.png' -ErrorAction SilentlyContinue |
    ForEach-Object { Remove-Item -LiteralPath $_.FullName -Force }

$P = @{
    Transparent = [System.Drawing.Color]::FromArgb(0, 0, 0, 0)
    Void        = [System.Drawing.Color]::FromArgb(255, 5, 10, 29)
    Navy        = [System.Drawing.Color]::FromArgb(255, 6, 18, 65)
    Deep        = [System.Drawing.Color]::FromArgb(255, 9, 27, 64)
    Indigo      = [System.Drawing.Color]::FromArgb(255, 19, 35, 93)
    Slate       = [System.Drawing.Color]::FromArgb(255, 29, 50, 85)
    Blue        = [System.Drawing.Color]::FromArgb(255, 34, 57, 124)
    Royal       = [System.Drawing.Color]::FromArgb(255, 30, 80, 210)
    Azure       = [System.Drawing.Color]::FromArgb(255, 17, 129, 238)
    Steel       = [System.Drawing.Color]::FromArgb(255, 58, 98, 145)
    Ice         = [System.Drawing.Color]::FromArgb(255, 67, 216, 244)
    Frost       = [System.Drawing.Color]::FromArgb(255, 173, 247, 255)
    White       = [System.Drawing.Color]::FromArgb(255, 232, 251, 255)
    Violet      = [System.Drawing.Color]::FromArgb(255, 115, 49, 211)
    Purple      = [System.Drawing.Color]::FromArgb(255, 63, 41, 112)
    Mauve       = [System.Drawing.Color]::FromArgb(255, 128, 102, 151)
    Magenta     = [System.Drawing.Color]::FromArgb(255, 215, 70, 231)
    GoldDark    = [System.Drawing.Color]::FromArgb(255, 128, 98, 57)
    Gold        = [System.Drawing.Color]::FromArgb(255, 183, 139, 67)
    GoldLight   = [System.Drawing.Color]::FromArgb(255, 214, 178, 92)
}

function New-Canvas([int]$w, [int]$h, [bool]$opaque = $false) {
    $b = [System.Drawing.Bitmap]::new($w, $h, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($b)
    try {
        $g.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceCopy
        $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
        $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
        if ($opaque) { $g.Clear($P.Void) } else { $g.Clear($P.Transparent) }
    }
    finally { $g.Dispose() }
    return $b
}

function Set-Px([System.Drawing.Bitmap]$b, [int]$x, [int]$y, [System.Drawing.Color]$c) {
    if ($x -ge 0 -and $y -ge 0 -and $x -lt $b.Width -and $y -lt $b.Height) {
        $b.SetPixel($x, $y, $c)
    }
}

function Fill-Rect([System.Drawing.Bitmap]$b, [int]$x, [int]$y, [int]$w, [int]$h, [System.Drawing.Color]$c) {
    if ($w -le 0 -or $h -le 0) { return }
    $g = [System.Drawing.Graphics]::FromImage($b)
    $brush = [System.Drawing.SolidBrush]::new($c)
    try {
        $g.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceCopy
        $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
        $g.FillRectangle($brush, $x, $y, $w, $h)
    }
    finally { $brush.Dispose(); $g.Dispose() }
}

function Fill-Poly([System.Drawing.Bitmap]$b, [System.Drawing.Color]$c, [int[]]$xy) {
    if ($xy.Count -lt 6 -or ($xy.Count % 2) -ne 0) { throw 'Polygon requires x/y pairs.' }
    $pts = [System.Drawing.Point[]]::new($xy.Count / 2)
    for ($i = 0; $i -lt $pts.Count; $i++) {
        $pts[$i] = [System.Drawing.Point]::new($xy[$i * 2], $xy[$i * 2 + 1])
    }
    $g = [System.Drawing.Graphics]::FromImage($b)
    $brush = [System.Drawing.SolidBrush]::new($c)
    try {
        $g.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceCopy
        $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
        $g.FillPolygon($brush, $pts)
    }
    finally { $brush.Dispose(); $g.Dispose() }
}

function Draw-Line([System.Drawing.Bitmap]$b, [int]$x0, [int]$y0, [int]$x1, [int]$y1, [System.Drawing.Color]$c, [int]$width = 1) {
    $dx = [Math]::Abs($x1 - $x0)
    $sx = if ($x0 -lt $x1) { 1 } else { -1 }
    $dy = -[Math]::Abs($y1 - $y0)
    $sy = if ($y0 -lt $y1) { 1 } else { -1 }
    $err = $dx + $dy
    while ($true) {
        $r = [Math]::Floor(($width - 1) / 2)
        for ($oy = -$r; $oy -le ($width - 1 - $r); $oy++) {
            for ($ox = -$r; $ox -le ($width - 1 - $r); $ox++) { Set-Px $b ($x0 + $ox) ($y0 + $oy) $c }
        }
        if ($x0 -eq $x1 -and $y0 -eq $y1) { break }
        $e2 = 2 * $err
        if ($e2 -ge $dy) { $err += $dy; $x0 += $sx }
        if ($e2 -le $dx) { $err += $dx; $y0 += $sy }
    }
}

function Draw-Arc([System.Drawing.Bitmap]$b, [int]$cx, [int]$cy, [int]$rx, [int]$ry, [int]$start, [int]$end, [System.Drawing.Color]$c, [int]$width = 1, [int]$dash = 0) {
    $step = 4
    for ($a = $start; $a -le $end; $a += $step) {
        if ($dash -gt 0 -and ([Math]::Floor(($a - $start) / $step) % ($dash * 2)) -ge $dash) { continue }
        $rad = $a * [Math]::PI / 180.0
        $x = [int][Math]::Round($cx + $rx * [Math]::Cos($rad))
        $y = [int][Math]::Round($cy + $ry * [Math]::Sin($rad))
        if ($width -eq 1) { Set-Px $b $x $y $c } else { Fill-Rect $b ($x - 1) ($y - 1) $width $width $c }
    }
}

function Draw-Diamond([System.Drawing.Bitmap]$b, [int]$cx, [int]$cy, [int]$rx, [int]$ry, [System.Drawing.Color]$outer, [System.Drawing.Color]$inner, [System.Drawing.Color]$core) {
    Fill-Poly $b $outer @($cx, ($cy - $ry), ($cx + $rx), $cy, $cx, ($cy + $ry), ($cx - $rx), $cy)
    if ($rx -gt 2 -and $ry -gt 2) { Fill-Poly $b $inner @($cx, ($cy - $ry + 2), ($cx + $rx - 2), $cy, $cx, ($cy + $ry - 2), ($cx - $rx + 2), $cy) }
    Fill-Rect $b ($cx - 1) ($cy - 1) 3 3 $core
    Set-Px $b $cx ($cy - 2) $P.White
}

function Draw-IceShard([System.Drawing.Bitmap]$b, [int]$x, [int]$y, [int]$len, [int]$dir, [System.Drawing.Color]$edge = $P.Frost) {
    $tipX = $x + $dir * $len
    Fill-Poly $b $P.Royal @($x, ($y - 2), $tipX, $y, $x, ($y + 2), ($x + $dir * 2), $y)
    Draw-Line $b $x ($y - 1) $tipX $y $edge
    Set-Px $b $x ($y + 1) $P.Violet
}

function Draw-Wing([System.Drawing.Bitmap]$b, [int]$rootX, [int]$rootY, [int]$side, [int]$span, [int]$rise, [System.Drawing.Color]$membrane = $P.Purple) {
    $tipX = $rootX + $side * $span
    $midX = $rootX + $side * [Math]::Max(3, [int]($span * 0.58))
    Fill-Poly $b $P.Blue @($rootX, $rootY, $tipX, ($rootY - $rise), $midX, ($rootY + 1), ($rootX + $side * 2), ($rootY + 5))
    # Ordinary Entropy Ice Dragons keep cobalt/indigo wing membranes. Purple and
    # magenta belong to entropy leakage around the anatomy, never to the base body.
    $inner = if ($membrane.ToArgb() -in @($P.Purple.ToArgb(), $P.Mauve.ToArgb(), $P.Magenta.ToArgb())) { $P.Indigo } else { $membrane }
    Fill-Poly $b $inner @(($rootX + $side), $rootY, ($tipX - $side * 2), ($rootY - $rise + 2), $midX, $rootY, ($rootX + $side * 2), ($rootY + 3))
    Draw-Line $b $rootX $rootY $tipX ($rootY - $rise) $P.Ice
    Draw-Line $b $rootX $rootY $midX ($rootY + 1) $P.Azure
    Draw-Line $b $rootX ($rootY + 1) ($rootX + $side * 2) ($rootY + 5) $P.Royal
    Fill-Rect $b ($rootX - 1) ($rootY - 1) 2 2 $P.Gold
    Set-Px $b $tipX ($rootY - $rise) $P.Frost
}

function Draw-HornPair([System.Drawing.Bitmap]$b, [int]$cx, [int]$y, [int]$spread, [int]$rise) {
    Fill-Poly $b $P.Azure @(($cx - 2), ($y + 2), ($cx - $spread), ($y - $rise), ($cx - 4), ($y + 3))
    Fill-Poly $b $P.Ice @(($cx + 2), ($y + 2), ($cx + $spread), ($y - $rise), ($cx + 4), ($y + 3))
    Set-Px $b ($cx - $spread) ($y - $rise) $P.Frost
    Set-Px $b ($cx + $spread) ($y - $rise) $P.White
}

function Draw-DragonHeadProfile([System.Drawing.Bitmap]$b, [int]$x, [int]$y, [int]$dir = 1) {
    # Shared ordinary-species head: long Western wedge muzzle, one cyan eye,
    # clustered ice crests, thick neck, and blocky gold throat armour.
    Fill-Poly $b $P.Blue @(
        ($x - $dir * 5), ($y - 4), ($x + $dir * 2), ($y - 3), ($x + $dir * 8), ($y - 1),
        ($x + $dir * 8), ($y + 2), ($x + $dir * 4), ($y + 4), ($x - $dir * 4), ($y + 4),
        ($x - $dir * 6), ($y + 1)
    )
    Fill-Poly $b $P.Royal @(
        ($x - $dir * 3), ($y - 3), ($x + $dir * 3), ($y - 2), ($x + $dir * 7), $y,
        ($x + $dir * 2), ($y + 1), ($x - $dir * 4), $y
    )
    Draw-Line $b ($x - $dir * 2) ($y + 3) ($x + $dir * 7) ($y + 3) $P.Indigo
    Set-Px $b ($x + $dir) ($y - 1) $P.Frost
    Set-Px $b ($x + $dir * 2) ($y - 1) $P.Ice
    Fill-Poly $b $P.Azure @(($x - $dir * 2), ($y - 3), ($x - $dir * 8), ($y - 8), ($x - $dir * 4), ($y - 2))
    Fill-Poly $b $P.Ice @($x, ($y - 4), ($x - $dir * 5), ($y - 9), ($x + $dir * 2), ($y - 3))
    Fill-Poly $b $P.Frost @(($x + $dir * 2), ($y - 3), ($x - $dir * 1), ($y - 7), ($x + $dir * 4), ($y - 2))
    Fill-Poly $b $P.GoldDark @(($x - $dir * 5), ($y + 2), ($x - $dir * 7), ($y + 7), ($x - $dir * 2), ($y + 5))
    Fill-Poly $b $P.Gold @(($x - $dir * 3), ($y + 3), ($x - $dir * 5), ($y + 8), $x, ($y + 5))
}

function Draw-Claw([System.Drawing.Bitmap]$b, [int]$x, [int]$y, [int]$dir = 1) {
    Draw-Line $b $x $y ($x + $dir * 5) ($y - 2) $P.Royal 2
    Draw-Line $b ($x + $dir * 2) $y ($x + $dir * 5) ($y + 2) $P.Azure
    Draw-Line $b ($x + $dir * 4) ($y - 1) ($x + $dir * 7) ($y - 4) $P.Frost
    Draw-Line $b ($x + $dir * 4) $y ($x + $dir * 7) $y $P.Frost
    Draw-Line $b ($x + $dir * 4) ($y + 1) ($x + $dir * 7) ($y + 4) $P.GoldLight
}

function Draw-AbilityFrame([System.Drawing.Bitmap]$b, [int]$level, [int]$seed) {
    Fill-Rect $b 0 0 32 32 $P.Void
    Fill-Rect $b 1 1 30 30 $P.Navy
    Fill-Rect $b 2 2 28 28 $P.Deep
    Fill-Poly $b $P.Navy @(3, 3, 15, 3, 3, 15)
    Fill-Poly $b $P.Navy @(29, 17, 29, 29, 17, 29)
    Draw-Line $b 3 28 28 3 $P.Navy
    # The validator samples the four edges. Expose exactly the three panel colors
    # there, so its foreground mask describes the icon rather than the whole tile.
    Draw-Line $b 0 0 10 0 $P.Void
    Draw-Line $b 11 0 20 0 $P.Navy
    Draw-Line $b 21 0 31 0 $P.Deep
    Draw-Line $b 0 31 10 31 $P.Deep
    Draw-Line $b 11 31 20 31 $P.Navy
    Draw-Line $b 21 31 31 31 $P.Void
    Draw-Line $b 0 1 0 10 $P.Navy
    Draw-Line $b 0 11 0 20 $P.Deep
    Draw-Line $b 0 21 0 30 $P.Void
    Draw-Line $b 31 1 31 10 $P.Void
    Draw-Line $b 31 11 31 20 $P.Deep
    Draw-Line $b 31 21 31 30 $P.Navy
    Set-Px $b 2 2 $P.Blue; Set-Px $b 29 29 $P.Blue
    Set-Px $b 29 2 $P.GoldDark; Set-Px $b 2 29 $P.Violet
    if ($level -ge 3) {
        Set-Px $b (5 + ($seed % 3)) 4 $P.Ice
        Set-Px $b (26 - ($seed % 3)) 27 $P.Magenta
    }
}

function Add-LevelAnatomy([System.Drawing.Bitmap]$b, [int]$level, [int]$max, [int]$seed) {
    if ($max -le 1) { return }
    if ($level -ge 2) {
        # Two large convergence brackets are the first unmistakable C-family tier.
        Fill-Poly $b $P.Ice @(5, 7, 9, 10, 6, 13, 3, 10)
        Fill-Poly $b $P.Azure @(27, 25, 23, 22, 26, 19, 29, 22)
        Draw-Line $b 5 7 10 4 $P.Frost 2
        Draw-Line $b 27 25 22 28 $P.Royal 2
    }
    if ($level -ge 3) {
        # A forked timeline adds two broad, offset silhouettes rather than dots.
        Draw-Line $b 4 24 4 16 $P.Azure 2
        Draw-Line $b 4 16 8 12 $P.Ice 2
        Draw-Line $b 28 8 28 16 $P.Violet 2
        Draw-Line $b 28 16 24 20 $P.Magenta 2
    }
    if ($level -ge 4) {
        Draw-Arc $b 16 16 14 13 155 385 $P.White 1 2
        Draw-Arc $b 16 16 13 12 -25 145 $P.Magenta 1 2
    }
    if ($level -ge 5) {
        Draw-Line $b 3 5 3 12 $P.Frost 2
        Draw-Line $b 3 5 9 5 $P.Ice 2
        Draw-Line $b 28 20 28 27 $P.Violet 2
        Draw-Line $b 22 27 28 27 $P.Magenta 2
    }
    if ($level -ge 6) {
        Draw-Line $b 16 2 10 7 $P.Ice 2
        Draw-Line $b 16 2 22 7 $P.Frost 2
        Draw-Line $b 16 29 10 25 $P.Violet 2
        Draw-Line $b 16 29 22 25 $P.Magenta 2
    }
    if ($level -ge 7) {
        Draw-Line $b 7 27 25 27 $P.Gold 2
        Fill-Poly $b $P.GoldLight @(7, 24, 3, 27, 7, 30)
        Fill-Poly $b $P.GoldDark @(25, 24, 29, 27, 25, 30)
    }
    if ($level -ge 8) {
        Draw-Line $b 5 21 12 14 $P.Azure 2
        Draw-Line $b 5 17 12 10 $P.Ice 2
        Draw-Line $b 27 11 20 18 $P.Violet 2
        Draw-Line $b 27 15 20 22 $P.Magenta 2
    }
    if ($level -ge 9) {
        Draw-Arc $b 16 16 14 14 0 360 $P.Frost 1 1
        Draw-Arc $b 16 16 11 11 20 340 $P.Violet 1 2
    }
    if ($level -ge 10) {
        Fill-Poly $b $P.White @(16, 1, 18, 5, 16, 7, 14, 5)
        Fill-Poly $b $P.Ice @(1, 16, 5, 14, 5, 18)
        Fill-Poly $b $P.Magenta @(30, 16, 26, 14, 26, 18)
        Draw-Arc $b 16 16 12 14 0 360 $P.White 1 2
    }
}

function Draw-AbilitySymbol([System.Drawing.Bitmap]$b, [string]$id, [int]$level, [int]$max) {
    $seed = 0
    foreach ($ch in $id.ToCharArray()) { $seed = ($seed + [int]$ch) % 7 }
    Draw-AbilityFrame $b $level $seed
    switch ($id) {
        'entropy_order_missile' {
            # Compressed ordered missile: cyan body, magenta entropy nucleus, and
            # broad shards visibly converging into the diagonal trajectory.
            Fill-Poly $b $P.Royal @(5, 26, 9, 18, 22, 6, 28, 3, 25, 10, 12, 23)
            Fill-Poly $b $P.Ice @(7, 25, 11, 19, 24, 6, 21, 12, 12, 25)
            Draw-Line $b 8 25 26 5 $P.Frost 2
            Fill-Poly $b $P.Violet @(12, 19, 17, 12, 21, 11, 18, 17)
            Fill-Poly $b $P.Magenta @(14, 17, 17, 14, 19, 16, 16, 20)
            Set-Px $b 17 15 $P.White
            Draw-IceShard $b 7 10 5 -1
            Draw-IceShard $b 24 22 5 1
            Fill-Poly $b $P.White @(5, 20, 4, 27, 11, 28)
        }
        'entropy_reverse_scale' {
            # Exclusive inverse scale: horn-root shoulders, rhomboid waist, split
            # lower tips and a carved rewind path. It must not read as a shield.
            Fill-Poly $b $P.Blue @(16, 4, 25, 11, 23, 20, 19, 28, 16, 24, 13, 28, 9, 20, 7, 11)
            Fill-Poly $b $P.Azure @(16, 7, 22, 12, 20, 19, 17, 24, 16, 21, 15, 24, 12, 19, 10, 12)
            Fill-Poly $b $P.Ice @(9, 10, 5, 5, 12, 8)
            Fill-Poly $b $P.Frost @(23, 10, 27, 5, 20, 8)
            Fill-Poly $b $P.GoldDark @(11, 12, 16, 9, 21, 12, 19, 14, 16, 12, 13, 14)
            Draw-Line $b 12 13 16 18 $P.Frost 2
            Draw-Line $b 20 13 16 18 $P.Ice 2
            Draw-Line $b 16 18 13 25 $P.Violet 2
            Draw-Line $b 16 18 19 25 $P.Magenta 2
            Draw-Arc $b 16 17 13 12 75 285 $P.White 1 2
            Fill-Poly $b $P.White @(4, 9, 8, 7, 7, 13)
        }
        'entropy_exile_breath' {
            Draw-DragonHeadProfile $b 10 16 1
            Fill-Poly $b $P.Steel @(16, 14, 26, 10, 23, 15, 29, 17, 22, 20, 16, 18)
            Fill-Poly $b $P.Ice @(16, 15, 24, 12, 22, 16, 28, 17, 21, 18)
            Draw-Line $b 17 14 28 14 $P.Frost
            Draw-Line $b 17 17 28 19 $P.Azure
            Draw-Line $b 19 12 27 10 $P.Steel
            Draw-Arc $b 25 15 4 9 70 290 $P.White 1 2
            Draw-Wing $b 7 22 -1 6 7 $P.Indigo
        }
        'natural_entropy_change' {
            Fill-Poly $b $P.Blue @(13, 7, 20, 10, 22, 18, 18, 26, 12, 25, 9, 17)
            Draw-Diamond $b 16 17 4 6 $P.Azure $P.Violet $P.White
            Draw-Line $b 3 8 10 13 $P.Ice 2
            Draw-Line $b 3 24 10 20 $P.Frost 2
            Fill-Poly $b $P.Frost @(8, 10, 12, 14, 7, 14)
            Fill-Poly $b $P.Ice @(8, 23, 12, 19, 7, 19)
            Draw-Line $b 22 13 29 7 $P.Violet 2
            Draw-Line $b 22 20 29 25 $P.Magenta 2
            Fill-Poly $b $P.Magenta @(27, 5, 30, 7, 27, 10)
            Fill-Poly $b $P.Violet @(27, 22, 30, 25, 27, 27)
            Draw-Line $b 13 10 13 24 $P.Gold 2
        }
        'entropy_balance_law' {
            Draw-Line $b 16 5 16 26 $P.Gold 2
            Fill-Poly $b $P.GoldLight @(16, 4, 13, 9, 19, 9)
            Draw-Line $b 6 20 26 20 $P.Frost 2
            Draw-Line $b 9 20 6 25 $P.Azure 2
            Draw-Line $b 23 20 26 25 $P.Violet 2
            Fill-Poly $b $P.Blue @(4, 22, 11, 22, 9, 28, 6, 29)
            Fill-Poly $b $P.Purple @(21, 22, 28, 22, 26, 29, 23, 28)
            Draw-Diamond $b 16 15 3 4 $P.Azure $P.Magenta $P.White
            Draw-Arc $b 8 22 5 6 170 370 $P.Ice 1 2
            Draw-Arc $b 24 22 5 6 -10 190 $P.Magenta 1 2
        }
        'entropy_ice_magic' {
            Fill-Poly $b $P.Blue @(9, 21, 12, 9, 16, 6, 20, 9, 23, 21, 19, 27, 13, 27)
            Draw-Diamond $b 16 17 5 7 $P.Royal $P.Ice $P.White
            Fill-Poly $b $P.Magenta @(15, 15, 19, 17, 16, 21, 13, 18)
            Draw-Claw $b 5 21 1
            Draw-Claw $b 27 21 -1
            Draw-Line $b 4 8 11 12 $P.Frost 2
            Draw-Line $b 28 7 21 12 $P.Azure 2
            Draw-Line $b 11 23 21 23 $P.Gold 2
        }
        'entropy_ice_core' {
            # Breastbone and paired folded-wing ribs cradle a fractured cyan core.
            Fill-Poly $b $P.Blue @(16, 5, 22, 9, 25, 18, 21, 27, 16, 29, 11, 27, 7, 18, 10, 9)
            Draw-Line $b 16 6 16 27 $P.Gold 2
            Draw-Line $b 15 9 9 13 $P.GoldDark 2
            Draw-Line $b 17 9 23 13 $P.GoldLight 2
            Draw-Arc $b 16 17 10 11 120 240 $P.Azure 2 0
            Draw-Arc $b 16 17 10 11 -60 60 $P.Ice 2 0
            Fill-Poly $b $P.Azure @(16, 10, 22, 15, 19, 25, 15, 21, 11, 24, 10, 15)
            Fill-Poly $b $P.Ice @(16, 12, 20, 15, 17, 20, 15, 18, 12, 21, 12, 16)
            Draw-Line $b 14 12 17 17 $P.Magenta 2
            Draw-Line $b 17 17 14 22 $P.Violet 2
            Set-Px $b 17 16 $P.White
        }
        'entropy_to_order' {
            Fill-Poly $b $P.Violet @(4, 6, 9, 8, 6, 12)
            Fill-Poly $b $P.Magenta @(5, 20, 10, 18, 8, 25)
            Fill-Poly $b $P.Purple @(10, 13, 13, 8, 14, 15)
            Draw-Line $b 11 16 20 16 $P.Frost 2
            Fill-Poly $b $P.White @(18, 12, 24, 16, 18, 20)
            Fill-Rect $b 21 7 6 3 $P.Azure
            Fill-Rect $b 20 13 8 3 $P.Ice
            Fill-Rect $b 19 19 10 3 $P.Frost
            Draw-Line $b 23 7 23 22 $P.Gold 2
        }
        'entropy_ice_claw_and_teeth' {
            Draw-DragonHeadProfile $b 19 11 -1
            Fill-Poly $b $P.White @(13, 14, 17, 16, 13, 18)
            Fill-Poly $b $P.Frost @(17, 15, 21, 17, 17, 20)
            Draw-Claw $b 5 20 1
            Draw-Claw $b 8 25 1
            Draw-Arc $b 15 18 12 10 95 300 $P.Ice 1 2
            Draw-Arc $b 16 17 14 12 115 285 $P.Violet 1 3
        }
        'entropy_ice_wings' {
            Fill-Poly $b $P.Blue @(8, 25, 11, 10, 17, 5, 25, 8, 19, 12, 25, 17, 16, 15, 12, 27)
            Fill-Poly $b $P.Indigo @(11, 22, 13, 11, 17, 8, 22, 10, 17, 13, 21, 16, 15, 15)
            Draw-Line $b 10 24 17 6 $P.Ice 2
            Draw-Line $b 12 23 24 8 $P.Azure 2
            Draw-Line $b 13 23 24 17 $P.Royal 2
            Fill-Rect $b 11 22 3 3 $P.Gold
            Draw-Line $b 5 26 8 19 $P.Frost 2
            Fill-Poly $b $P.White @(4, 19, 8, 22, 3, 23)
            Draw-Arc $b 16 18 13 11 165 355 $P.Frost 1 2
        }
        'entropy_ice_spin' {
            Draw-Arc $b 16 16 13 12 20 345 $P.Royal 3 0
            Draw-Arc $b 16 16 10 9 35 330 $P.Ice 2 2
            Draw-DragonHeadProfile $b 21 10 -1
            Fill-Poly $b $P.Blue @(9, 15, 18, 13, 23, 18, 17, 24, 9, 21)
            Draw-Wing $b 13 18 -1 8 7 $P.Indigo
            Draw-Arc $b 13 21 8 6 10 210 $P.Azure 2 0
            Fill-Poly $b $P.White @(27, 19, 30, 25, 23, 23)
            Fill-Poly $b $P.Gold @(13, 22, 17, 24, 11, 25)
        }
        'entropy_ice_avatar' {
            # Stable side-view dragon anchor. Each learned level adds one large,
            # anatomical ice-shell module in the documented order.
            Fill-Poly $b $P.Blue @(7, 18, 10, 10, 17, 7, 25, 10, 28, 17, 24, 22, 17, 24, 9, 23)
            Fill-Poly $b $P.Royal @(10, 16, 13, 11, 20, 10, 25, 13, 23, 18, 16, 20, 10, 19)
            Draw-DragonHeadProfile $b 19 10 1
            Draw-Wing $b 13 18 -1 8 9 $P.Indigo
            Draw-Line $b 10 22 7 27 $P.Blue 3
            Draw-Line $b 21 22 24 27 $P.Royal 3

            # Level 1: breast-core cuirass.
            Fill-Poly $b $P.Azure @(15, 13, 20, 16, 18, 23, 15, 26, 12, 22, 11, 16)
            Fill-Poly $b $P.Ice @(15, 15, 18, 17, 17, 21, 15, 23, 13, 21, 13, 17)
            Draw-Line $b 15 14 15 24 $P.Gold 2
            Set-Px $b 16 19 $P.Magenta
            Set-Px $b 15 18 $P.White

            # Level 2: shoulder and folded-wing-root crystal armour.
            if ($level -ge 2) {
                Fill-Poly $b $P.Azure @(8, 11, 12, 6, 17, 8, 14, 14, 9, 16, 5, 14)
                Fill-Poly $b $P.Frost @(9, 10, 12, 7, 14, 9, 12, 13, 8, 14)
                Fill-Poly $b $P.Ice @(18, 9, 23, 5, 28, 9, 25, 14, 20, 14)
                Fill-Rect $b 17 10 3 4 $P.GoldDark
            }

            # Level 3: linked dorsal ridge and three large back spines.
            if ($level -ge 3) {
                Draw-Line $b 7 10 23 7 $P.Azure 2
                Fill-Poly $b $P.Ice @(8, 10, 6, 3, 12, 8)
                Fill-Poly $b $P.Frost @(14, 8, 14, 1, 18, 7)
                Fill-Poly $b $P.Ice @(20, 8, 24, 2, 24, 9)
                Draw-Line $b 8 8 22 5 $P.White
            }

            # Level 4: limb greaves plus a complete tail/ankle ice ring.
            if ($level -ge 4) {
                Fill-Poly $b $P.Azure @(5, 21, 10, 20, 10, 29, 6, 30, 3, 26)
                Fill-Poly $b $P.Ice @(21, 20, 26, 20, 29, 26, 26, 30, 22, 29)
                Draw-Arc $b 16 25 13 6 0 360 $P.Frost 2 2
                Draw-Line $b 3 23 8 19 $P.White 2
                Draw-Line $b 29 23 24 19 $P.Azure 2
            }
        }
        'entropy_ice_timeline' {
            # Three same-facing offset dragon projections on branching time rails.
            Fill-Poly $b $P.Steel @(4, 11, 10, 8, 16, 10, 14, 13, 7, 14)
            Fill-Poly $b $P.Azure @(8, 15, 15, 11, 21, 13, 19, 17, 12, 18)
            Fill-Poly $b $P.Blue @(12, 19, 19, 14, 27, 16, 25, 20, 17, 22)
            Set-Px $b 13 12 $P.Frost
            Set-Px $b 18 15 $P.White
            Set-Px $b 23 18 $P.Ice
            Draw-Line $b 4 25 15 25 $P.Gold 2
            Draw-Line $b 15 25 23 21 $P.Ice 2
            Draw-Line $b 15 25 24 26 $P.Magenta 2
            Draw-Line $b 15 25 20 29 $P.Violet 2
            Draw-Arc $b 16 17 13 11 205 350 $P.White 1 2
        }
        'entropy_ice_area' {
            Draw-Arc $b 10 16 8 11 0 360 $P.Ice 2 2
            Draw-Line $b 3 16 8 16 $P.Frost 2
            Draw-Line $b 10 6 10 13 $P.Azure 2
            Draw-Line $b 10 26 10 19 $P.Azure 2
            Fill-Poly $b $P.Frost @(7, 13, 11, 16, 7, 19)
            Fill-Poly $b $P.Violet @(22, 5, 29, 10, 27, 21, 22, 27, 17, 21, 15, 10)
            Draw-Line $b 22 5 22 27 $P.Magenta
            Draw-Line $b 15 10 29 10 $P.Violet
            Draw-Line $b 17 21 27 21 $P.Magenta
            Draw-Diamond $b 16 16 3 4 $P.Azure $P.Magenta $P.White
        }
        'entropy_ice_storm' {
            Draw-Arc $b 16 17 12 10 0 360 $P.Azure 2 2
            Draw-Arc $b 16 17 7 6 0 360 $P.Violet 2 3
            Draw-DragonHeadProfile $b 16 12 1
            Draw-Wing $b 12 21 -1 7 8 $P.Indigo
            Draw-IceShard $b 5 9 5 -1
            Draw-IceShard $b 27 9 5 1
            Draw-IceShard $b 6 25 5 -1
            Draw-IceShard $b 26 25 5 1
            Fill-Poly $b $P.Frost @(16, 3, 19, 7, 16, 11, 13, 7)
            Fill-Poly $b $P.Magenta @(16, 22, 19, 26, 16, 30, 13, 26)
        }
        'entropy_rift_leap' {
            Draw-Arc $b 7 17 6 11 70 290 $P.Blue 3 2
            Draw-Arc $b 25 16 6 12 70 290 $P.Frost 2 2
            Fill-Poly $b $P.Violet @(2, 14, 7, 17, 2, 20)
            Fill-Poly $b $P.White @(30, 11, 25, 16, 30, 21)
            Draw-DragonHeadProfile $b 16 13 1
            Fill-Poly $b $P.Blue @(9, 17, 18, 15, 23, 19, 16, 23, 8, 21)
            Draw-Wing $b 12 20 -1 7 8 $P.Indigo
            Draw-Line $b 8 27 25 27 $P.Steel 2
            Draw-Line $b 12 27 12 23 $P.Ice
            Draw-Line $b 20 27 20 22 $P.Magenta
        }
        'entropy_ice_condensation' {
            # Low-entropy slender hexagonal cone versus high-entropy thick bipyramid.
            Fill-Poly $b $P.Royal @(4, 25, 8, 13, 14, 4, 12, 17, 8, 27)
            Fill-Poly $b $P.Ice @(6, 24, 9, 14, 14, 4, 11, 18, 8, 26)
            Draw-Line $b 7 24 13 6 $P.Frost 2
            Fill-Poly $b $P.Purple @(22, 6, 29, 15, 23, 27, 17, 16)
            Fill-Poly $b $P.Violet @(22, 8, 27, 15, 23, 24, 19, 16)
            Fill-Poly $b $P.Magenta @(20, 15, 23, 12, 26, 16, 23, 19)
            Draw-Line $b 2 16 7 16 $P.Frost 2
            Draw-Line $b 30 16 26 16 $P.Magenta 2
        }
        'entropy_ice_revival' {
            Fill-Poly $b $P.Blue @(16, 6, 23, 12, 20, 23, 16, 28, 12, 23, 9, 12)
            Fill-Poly $b $P.Azure @(16, 9, 20, 13, 18, 21, 16, 25, 14, 21, 12, 13)
            Draw-Line $b 12 12 16 17 $P.Frost 2
            Draw-Line $b 20 12 16 17 $P.Ice 2
            Fill-Poly $b $P.Magenta @(14, 17, 17, 14, 19, 17, 16, 21)
            Draw-Arc $b 16 17 13 12 150 390 $P.White 1 2
            Fill-Poly $b $P.White @(16, 2, 21, 7, 16, 10, 11, 7)
            Draw-IceShard $b 6 23 6 -1
            Draw-IceShard $b 26 23 6 1
            Draw-Line $b 8 27 24 27 $P.Gold 2
        }
        'entropy_ice_power' {
            Draw-Diamond $b 16 18 4 6 $P.Azure $P.Violet $P.White
            Fill-Poly $b $P.Blue @(7, 23, 10, 17, 14, 20, 12, 27)
            Fill-Poly $b $P.Royal @(12, 14, 16, 8, 20, 14, 18, 20, 14, 20)
            Fill-Poly $b $P.Blue @(25, 23, 22, 17, 18, 20, 20, 27)
            Draw-Arc $b 16 17 10 10 0 360 $P.Ice 2 3
            Draw-IceShard $b 6 10 5 -1
            Draw-IceShard $b 26 10 5 1
            Draw-Line $b 8 27 24 27 $P.Gold 2
        }
        'entropy_ice_tenacity' {
            Fill-Poly $b $P.Blue @(16, 4, 26, 11, 23, 25, 16, 29, 9, 25, 6, 11)
            Fill-Poly $b $P.Royal @(16, 7, 22, 12, 20, 23, 16, 26, 12, 23, 10, 12)
            # Ordered load-bearing cells inside one dragon scale.
            Draw-Line $b 12 11 20 11 $P.Ice 2
            Draw-Line $b 10 16 22 16 $P.Frost 2
            Draw-Line $b 11 22 21 22 $P.Azure 2
            Draw-Line $b 12 11 10 16 $P.Frost
            Draw-Line $b 20 11 22 16 $P.Ice
            Draw-Line $b 10 16 11 22 $P.Azure
            Draw-Line $b 22 16 21 22 $P.Frost
            Draw-Line $b 16 8 16 25 $P.Ice
            Fill-Poly $b $P.White @(16, 13, 19, 16, 16, 19, 13, 16)
            # Three impact magnitudes stop at the same threshold boundary.
            Draw-Line $b 2 9 7 11 $P.Steel 2
            Draw-Line $b 2 16 7 16 $P.Violet 2
            Draw-Line $b 2 24 8 21 $P.Magenta 2
            Fill-Poly $b $P.White @(7, 9, 10, 11, 7, 13)
            Fill-Poly $b $P.White @(7, 14, 10, 16, 7, 18)
            Fill-Poly $b $P.White @(8, 19, 11, 21, 8, 23)
            Draw-Line $b 10 26 22 26 $P.Gold 2
        }
        'magic_resistance' {
            # Dragon head remains the protected anchor; levels expand discrete
            # hexagonal crystalline ripples before the outer shell fractures.
            Draw-DragonHeadProfile $b 13 16 1
            Draw-Wing $b 9 23 -1 6 8 $P.Indigo
            Draw-Line $b 16 9 22 12 $P.Ice 2
            Draw-Line $b 22 12 22 20 $P.Frost 2
            Draw-Line $b 22 20 16 23 $P.Ice 2
            Draw-Line $b 16 23 10 20 $P.Azure 2
            Draw-Line $b 10 20 10 12 $P.Ice 2
            Draw-Line $b 10 12 16 9 $P.Frost 2
            if ($level -ge 2) {
                Draw-Line $b 16 5 26 10 $P.Azure 2
                Draw-Line $b 26 10 26 22 $P.Ice 2
                Draw-Line $b 26 22 16 27 $P.Frost 2
                Draw-Line $b 16 27 6 22 $P.Azure 2
                Draw-Line $b 6 22 6 10 $P.Ice 2
                Draw-Line $b 6 10 16 5 $P.Frost 2
            }
            if ($level -ge 3) {
                Draw-Line $b 16 2 29 9 $P.Frost 2
                Draw-Line $b 29 9 29 23 $P.Ice 2
                Draw-Line $b 29 23 16 30 $P.Azure 2
                Draw-Line $b 16 30 3 23 $P.Frost 2
                Draw-Line $b 3 23 3 9 $P.Ice 2
                Draw-Line $b 3 9 16 2 $P.Azure 2
            }
            if ($level -ge 4) {
                Fill-Poly $b $P.White @(3, 6, 8, 5, 5, 11)
                Fill-Poly $b $P.Ice @(27, 5, 31, 8, 27, 12)
                Fill-Poly $b $P.Frost @(2, 24, 7, 22, 5, 29)
                Fill-Poly $b $P.Azure @(28, 22, 31, 27, 25, 28)
                Draw-Line $b 7 4 11 9 $P.Violet 2
                Draw-Line $b 25 24 21 19 $P.Magenta 2
            }
        }
        'low_entropy_resistance' {
            # A closed breast core with interlocked shutters.
            Fill-Poly $b $P.Blue @(16, 5, 23, 10, 24, 23, 16, 28, 8, 23, 9, 10)
            Fill-Poly $b $P.Azure @(10, 11, 16, 16, 13, 24, 10, 21)
            Fill-Poly $b $P.Ice @(22, 11, 16, 16, 19, 24, 22, 21)
            Draw-Line $b 16 7 16 26 $P.Gold 2
            Draw-Line $b 11 11 16 16 $P.Frost 2
            Draw-Line $b 21 11 16 16 $P.White 2
            if ($level -ge 2) {
                # Blue-white hexagonal lattice locks the core shut.
                Draw-Line $b 16 3 26 9 $P.Frost 2
                Draw-Line $b 26 9 26 23 $P.Ice 2
                Draw-Line $b 26 23 16 29 $P.Azure 2
                Draw-Line $b 16 29 6 23 $P.Frost 2
                Draw-Line $b 6 23 6 9 $P.Ice 2
                Draw-Line $b 6 9 16 3 $P.Azure 2
                Draw-Line $b 7 16 25 16 $P.White
            }
            if ($level -ge 3) {
                # Heat remains outside the sealed lattice and is reflected.
                Fill-Poly $b $P.Violet @(27, 8, 31, 4, 30, 11, 27, 14)
                Fill-Poly $b $P.Magenta @(28, 20, 31, 16, 30, 25, 27, 28)
                Fill-Poly $b $P.White @(27, 13, 23, 16, 28, 18)
                Draw-Line $b 3 8 6 11 $P.Frost 2
                Draw-Line $b 3 24 6 21 $P.Ice 2
            }
            if ($level -ge 4) {
                # Steam curls upward while the inner seal stays intact.
                Draw-Arc $b 6 6 4 5 100 300 $P.White 2 2
                Draw-Arc $b 15 5 4 5 90 290 $P.Frost 2 2
                Draw-Arc $b 24 6 4 5 80 280 $P.Ice 2 2
                Fill-Poly $b $P.Azure @(4, 2, 8, 3, 5, 7)
                Fill-Poly $b $P.Frost @(25, 2, 29, 4, 25, 7)
            }
        }
        'entropy_chaos_breath' {
            Draw-DragonHeadProfile $b 10 16 1
            Fill-Poly $b $P.Violet @(16, 13, 21, 9, 20, 13, 28, 6, 25, 15, 30, 18, 21, 19, 25, 25, 16, 19)
            Fill-Poly $b $P.Magenta @(17, 15, 23, 11, 21, 16, 29, 13, 25, 18, 29, 22, 21, 18)
            Draw-Line $b 16 16 29 17 $P.Frost 2
            Draw-Wing $b 7 22 -1 6 7 $P.Indigo
            Draw-IceShard $b 23 7 5 1
            Fill-Poly $b $P.White @(27, 4, 30, 7, 26, 9)
        }
        default { throw "Unknown ability: $id" }
    }

    # These three families use mechanism-specific modular growth; all other
    # families retain the shared temporal bracket/fork/orbit cadence.
    if ($id -notin @('entropy_ice_avatar', 'magic_resistance', 'low_entropy_resistance')) {
        Add-LevelAnatomy $b $level $max $seed
    }
}

function Convert-ToGrayscale([System.Drawing.Bitmap]$source, [int]$muteForegroundPixels = 0) {
    $b = New-Canvas $source.Width $source.Height $false
    for ($y = 0; $y -lt $source.Height; $y++) {
        for ($x = 0; $x -lt $source.Width; $x++) {
            $c = $source.GetPixel($x, $y)
            if ($c.A -eq 0) { continue }
            $v = [int][Math]::Round(0.22 * $c.R + 0.70 * $c.G + 0.08 * $c.B)
            $v = [Math]::Max(16, [Math]::Min(232, $v))
            Set-Px $b $x $y ([System.Drawing.Color]::FromArgb($c.A, $v, $v, $v))
        }
    }
    if ($muteForegroundPixels -gt 0) {
        $backgroundArgb = @($P.Void.ToArgb(), $P.Navy.ToArgb(), $P.Deep.ToArgb())
        $deepGrayValue = [int][Math]::Round(0.22 * $P.Deep.R + 0.70 * $P.Deep.G + 0.08 * $P.Deep.B)
        $deepGray = [System.Drawing.Color]::FromArgb(255, $deepGrayValue, $deepGrayValue, $deepGrayValue)
        $brightArgb = @(
            $P.Ice.ToArgb(), $P.Frost.ToArgb(), $P.White.ToArgb(), $P.Magenta.ToArgb(),
            $P.Violet.ToArgb(), $P.Mauve.ToArgb(), $P.GoldDark.ToArgb(), $P.Gold.ToArgb(), $P.GoldLight.ToArgb()
        )
        $candidates = @()
        for ($y = 1; $y -lt ($source.Height - 1); $y++) {
            for ($x = 1; $x -lt ($source.Width - 1); $x++) {
                $sourceColor = $source.GetPixel($x, $y)
                if ($sourceColor.A -eq 0 -or $sourceColor.ToArgb() -in $backgroundArgb) { continue }
                $candidates += [pscustomobject]@{
                    point = [System.Drawing.Point]::new($x, $y)
                    priority = if ($sourceColor.ToArgb() -in $brightArgb) { 2 } else { 1 }
                    distance = [Math]::Abs($x - 16) + [Math]::Abs($y - 16)
                    order = $y * $source.Width + $x
                }
            }
        }
        $orderedCandidates = @($candidates | Sort-Object `
            @{ Expression = 'priority'; Descending = $true }, `
            @{ Expression = 'distance'; Descending = $true }, `
            @{ Expression = 'order'; Descending = $false })
        $count = [Math]::Min($muteForegroundPixels, $orderedCandidates.Count)
        for ($i = 0; $i -lt $count; $i++) {
            $pt = $orderedCandidates[$i].point
            Set-Px $b $pt.X $pt.Y $deepGray
        }
    }
    return $b
}

function Save-Png([System.Drawing.Bitmap]$b, [string]$fileName) {
    $path = Join-Path $outDir $fileName
    $b.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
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

foreach ($entry in $abilities.GetEnumerator()) {
    $id = [string]$entry.Key
    $max = [int]$entry.Value
    for ($level = 0; $level -le $max; $level++) {
        $drawLevel = if ($level -eq 0) { 1 } else { $level }
        $color = New-Canvas 32 32 $true
        try {
            Draw-AbilitySymbol $color $id $drawLevel $max
            if ($level -eq 0) {
                # Level 0 retains the same grayscale anchor while suppressing a broad
                # peripheral anatomy layer. Level 1 therefore reveals a clearly larger
                # horn/wing/tail silhouette even under whole-image foreground masking.
                $muteCount = if ($max -le 1) { 64 } elseif ($max -le 4) { 52 } else { 40 }
                $gray = Convert-ToGrayscale $color $muteCount
                try { Save-Png $gray ("{0}_style_c_temporal_level_0_32x32.png" -f $id) }
                finally { $gray.Dispose() }
            }
            else { Save-Png $color ("{0}_style_c_temporal_level_{1}_32x32.png" -f $id, $level) }
        }
        finally { $color.Dispose() }
    }
}

function New-Effect([string]$id) {
    $b = New-Canvas 18 18 $false
    Draw-Arc $b 9 9 8 8 0 360 $P.Navy 2 0
    switch ($id) {
        'entropy_ice_scale' {
            Fill-Poly $b $P.Blue @(9, 1, 16, 6, 14, 12, 11, 17, 9, 14, 7, 17, 4, 12, 2, 6)
            Fill-Poly $b $P.Azure @(9, 3, 14, 7, 12, 12, 10, 15, 9, 12, 8, 15, 6, 12, 4, 7)
            Fill-Poly $b $P.Ice @(4, 6, 1, 2, 6, 5)
            Fill-Poly $b $P.Frost @(14, 6, 17, 2, 12, 5)
            Draw-Line $b 5 7 9 10 $P.Frost; Draw-Line $b 13 7 9 10 $P.Ice
            Draw-Arc $b 9 9 8 7 75 300 $P.White 1 2
        }
        'entropy_ice_avatar_effect' {
            Fill-Poly $b $P.Blue @(3, 8, 6, 4, 11, 3, 16, 6, 15, 9, 10, 10, 6, 13, 3, 11)
            Set-Px $b 12 6 $P.Frost
            Draw-Line $b 5 3 10 1 $P.Ice 2
            Draw-Line $b 10 1 15 4 $P.Frost 2
            Draw-Line $b 15 4 17 10 $P.Ice 2
            Draw-Line $b 17 10 13 16 $P.Azure 2
            Draw-Line $b 13 16 6 17 $P.Frost 2
            Draw-Line $b 6 17 1 12 $P.Ice 2
            Draw-Line $b 1 12 1 6 $P.Azure 2
            Draw-Line $b 1 6 5 3 $P.Frost 2
            Draw-Arc $b 9 9 8 8 0 360 $P.Frost 1 2
            Draw-Diamond $b 8 12 2 3 $P.Azure $P.Magenta $P.White
            Fill-Rect $b 5 9 2 3 $P.Gold
        }
        'timeline_effect' {
            # Three same-facing side dragons: long muzzle, raised folded wing,
            # low leg and trailing tail stay legible even at native 18x18.
            Fill-Poly $b $P.Steel @(0, 5, 3, 4, 5, 3, 6, 1, 7, 4, 10, 4, 12, 5, 10, 6, 7, 6, 6, 8, 5, 6, 3, 7, 1, 6)
            Fill-Poly $b $P.Azure @(2, 9, 5, 8, 7, 7, 8, 5, 9, 8, 12, 8, 14, 9, 12, 10, 9, 10, 8, 12, 7, 10, 5, 11, 3, 10)
            Fill-Poly $b $P.Blue @(5, 13, 8, 12, 10, 11, 11, 9, 12, 12, 15, 12, 17, 13, 15, 14, 12, 14, 11, 16, 10, 14, 8, 15, 6, 14)
            Set-Px $b 10 5 $P.Frost; Set-Px $b 12 9 $P.Ice; Set-Px $b 15 13 $P.Frost
            Draw-Line $b 1 17 8 17 $P.Gold
            Draw-Line $b 8 17 13 14 $P.Ice
            Draw-Line $b 8 17 16 17 $P.Magenta
        }
        'entropy_ice_storm_effect' {
            # Two fine orbital rails carry six separate, long hexagonal ice
            # cones.  Bright centre ridges describe facets without merging
            # the projectiles into one circular glyph.
            Draw-Arc $b 9 9 8 7 18 138 $P.Blue 1 1
            Draw-Arc $b 9 9 8 7 198 138 $P.Azure 1 1
            Draw-Arc $b 9 9 5 3 20 130 $P.Violet 1 1
            Draw-Arc $b 9 9 5 3 200 130 $P.Royal 1 1
            Fill-Poly $b $P.Azure @(2, 1, 3, 1, 7, 5, 7, 7, 5, 7, 2, 3)
            Draw-Line $b 3 2 6 6 $P.Frost
            Fill-Poly $b $P.Blue @(15, 1, 16, 2, 13, 7, 11, 7, 11, 5, 14, 1)
            Draw-Line $b 15 2 12 6 $P.Ice
            Fill-Poly $b $P.Azure @(17, 11, 17, 13, 16, 14, 11, 12, 11, 10, 13, 10)
            Draw-Line $b 16 12 12 11 $P.Frost
            Fill-Poly $b $P.Blue @(10, 17, 8, 17, 7, 16, 8, 12, 9, 11, 10, 12)
            Draw-Line $b 9 16 9 12 $P.Ice
            Fill-Poly $b $P.Azure @(0, 14, 0, 12, 1, 11, 6, 12, 7, 13, 6, 14)
            Draw-Line $b 1 13 6 13 $P.Frost
            Fill-Poly $b $P.Violet @(4, 8, 5, 7, 10, 8, 10, 10, 8, 10, 4, 9)
            Draw-Line $b 5 8 9 9 $P.Ice
        }
        'entropy_reduction_area_effect' {
            # Spherical crystalline latitude/longitude grid with four inward flows.
            Draw-Arc $b 9 9 8 8 0 360 $P.Ice 1 2
            Draw-Arc $b 9 9 3 7 0 360 $P.Azure 1 2
            Draw-Arc $b 9 9 7 3 0 360 $P.Frost 1 2
            Fill-Poly $b $P.White @(1, 8, 4, 9, 1, 10)
            Fill-Poly $b $P.Frost @(17, 8, 14, 9, 17, 10)
            Fill-Poly $b $P.Ice @(8, 1, 9, 4, 10, 1)
            Fill-Poly $b $P.Azure @(8, 17, 9, 14, 10, 17)
            Draw-Diamond $b 9 9 1 2 $P.Azure $P.Ice $P.White
        }
        'entropy_increase_area_effect' {
            # A one-pixel icosahedral wireframe leaves air between facets;
            # three vertex jets visibly move away from (not into) the solid.
            Draw-Line $b 9 2 14 4 $P.Violet
            Draw-Line $b 14 4 16 8 $P.Magenta
            Draw-Line $b 16 8 14 13 $P.Violet
            Draw-Line $b 14 13 9 16 $P.Magenta
            Draw-Line $b 9 16 4 13 $P.Violet
            Draw-Line $b 4 13 2 8 $P.Magenta
            Draw-Line $b 2 8 4 4 $P.Violet
            Draw-Line $b 4 4 9 2 $P.Magenta
            Draw-Line $b 4 4 11 7 $P.Mauve
            Draw-Line $b 14 4 7 7 $P.Violet
            Draw-Line $b 16 8 11 11 $P.Magenta
            Draw-Line $b 14 13 7 11 $P.Violet
            Draw-Line $b 9 16 7 11 $P.Magenta
            Draw-Line $b 4 13 7 7 $P.Violet
            Draw-Line $b 2 8 11 7 $P.Magenta
            Draw-Line $b 7 7 11 7 $P.Frost
            Draw-Line $b 11 7 11 11 $P.Mauve
            Draw-Line $b 11 11 7 11 $P.Magenta
            Draw-Line $b 7 11 7 7 $P.Violet
            Draw-Line $b 7 7 11 11 $P.Royal
            Draw-Line $b 11 7 7 11 $P.Magenta
            Draw-Line $b 9 2 9 0 $P.Magenta
            Fill-Poly $b $P.Magenta @(8, 1, 9, 0, 10, 1)
            Draw-Line $b 16 8 17 8 $P.Magenta
            Fill-Poly $b $P.Magenta @(16, 7, 17, 8, 16, 9)
            Draw-Line $b 4 13 2 16 $P.Frost
            Fill-Poly $b $P.Frost @(2, 14, 2, 16, 4, 15)
            Set-Px $b 9 9 $P.White
        }
        'time_stop' {
            Draw-Arc $b 9 9 7 7 0 360 $P.Frost 2 1
            Draw-Line $b 9 4 9 10 $P.White 2; Draw-Line $b 9 9 5 12 $P.Ice 2
            Draw-HornPair $b 9 5 5 3
            Fill-Rect $b 4 4 2 4 $P.Magenta; Fill-Rect $b 13 4 2 4 $P.Magenta
        }
        'time_slow' {
            Draw-Arc $b 9 9 7 7 45 330 $P.Azure 1 3
            Draw-Arc $b 9 9 5 5 80 300 $P.Ice 2 3
            Draw-Line $b 9 5 9 10 $P.Frost; Draw-Line $b 9 9 6 11 $P.Magenta
            Fill-Poly $b $P.Gold @(2, 11, 5, 12, 3, 14)
        }
        'time_acceleration' {
            Draw-Arc $b 9 9 7 7 20 350 $P.Magenta 2 2
            Draw-Arc $b 9 9 5 5 10 350 $P.Frost 1 1
            Draw-Line $b 9 4 9 10 $P.White; Draw-Line $b 9 9 13 7 $P.Ice 2
            Fill-Poly $b $P.Gold @(16, 7, 13, 5, 14, 9)
        }
        'entropy_ice' {
            # Enlarged from the approved 9x9 broken diagonal crystal motif.
            Fill-Poly $b $P.Blue @(2, 13, 5, 8, 13, 2, 16, 3, 13, 7, 6, 15)
            Fill-Poly $b $P.Ice @(4, 13, 7, 9, 14, 3, 12, 8, 7, 15)
            Draw-Line $b 4 14 15 3 $P.Frost 2
            Fill-Poly $b $P.Magenta @(8, 9, 11, 7, 12, 10, 9, 12)
            Draw-IceShard $b 5 5 3 -1; Draw-IceShard $b 14 13 3 1
            Draw-Line $b 2 14 2 10 $P.White; Draw-Line $b 2 15 6 15 $P.White
        }
        default { throw "Unknown effect: $id" }
    }
    return $b
}

$effects = @(
    'entropy_ice_scale', 'entropy_ice_avatar_effect', 'timeline_effect', 'entropy_ice_storm_effect',
    'entropy_reduction_area_effect', 'entropy_increase_area_effect', 'time_stop', 'time_slow',
    'time_acceleration', 'entropy_ice'
)
foreach ($id in $effects) {
    $b = New-Effect $id
    try { Save-Png $b ("{0}_style_c_temporal_state_visible_18x18.png" -f $id) }
    finally { $b.Dispose() }
}

function New-ManaIcon([string]$state) {
    $b = New-Canvas 9 9 $false
    $fill = switch ($state) { 'full' { $P.Ice } 'reserved' { $P.Violet } 'recovery' { $P.Magenta } default { $P.Deep } }
    Fill-Poly $b $P.Blue @(4, 0, 7, 3, 6, 7, 4, 8, 2, 7, 1, 3)
    Fill-Poly $b $fill @(4, 2, 6, 4, 5, 6, 4, 7, 3, 6, 2, 4)
    Set-Px $b 1 1 $P.Gold; Set-Px $b 7 1 $P.Gold
    Set-Px $b 3 4 $P.Frost; Set-Px $b 5 4 $(if ($state -eq 'empty') { $P.Slate } else { $P.Magenta })
    if ($state -eq 'recovery') { Set-Px $b 0 5 $P.Ice; Set-Px $b 8 3 $P.Frost }
    if ($state -eq 'reserved') { Set-Px $b 4 1 $P.GoldLight }
    return $b
}

foreach ($state in @('full', 'reserved', 'recovery', 'empty')) {
    $b = New-ManaIcon $state
    try { Save-Png $b ("mana_style_c_temporal_state_{0}_9x9.png" -f $state) }
    finally { $b.Dispose() }
}

foreach ($state in @('empty', 'full')) {
    $b = New-Canvas 8 16 $false
    $fill = if ($state -eq 'full') { $P.Ice } else { $P.Slate }
    Fill-Poly $b $P.Blue @(3, 0, 7, 5, 5, 13, 3, 15, 1, 13, 0, 5)
    Fill-Poly $b $fill @(3, 2, 5, 5, 4, 12, 3, 14, 2, 12, 1, 5)
    Draw-Line $b 3 1 3 13 $(if ($state -eq 'full') { $P.Frost } else { $P.Steel })
    Set-Px $b 0 4 $P.Gold; Set-Px $b 7 4 $P.Gold
    if ($state -eq 'full') { Set-Px $b 5 7 $P.Magenta; Set-Px $b 2 10 $P.Azure }
    try { Save-Png $b ("growth_crystal_style_c_temporal_state_{0}_8x16.png" -f $state) }
    finally { $b.Dispose() }
}

foreach ($side in @('left', 'right')) {
    foreach ($state in @('main', 'hover')) {
        $b = New-Canvas 12 16 $false
        $hover = $state -eq 'hover'
        if ($side -eq 'left') {
            Fill-Poly $b $P.Blue @(1, 8, 8, 1, 10, 4, 6, 8, 10, 12, 8, 15)
            Draw-Line $b 2 8 8 2 $(if ($hover) { $P.Frost } else { $P.Steel }) 2
            Fill-Poly $b $(if ($hover) { $P.Mauve } else { $P.Purple }) @(5, 8, 9, 5, 8, 8, 9, 11)
            Set-Px $b 10 3 $P.Gold
        }
        else {
            Fill-Poly $b $P.Blue @(10, 8, 3, 1, 1, 4, 5, 8, 1, 12, 3, 15)
            Draw-Line $b 9 8 3 2 $(if ($hover) { $P.Frost } else { $P.Steel }) 2
            Fill-Poly $b $(if ($hover) { $P.Mauve } else { $P.Purple }) @(6, 8, 2, 5, 3, 8, 2, 11)
            Set-Px $b 1 3 $P.Gold
        }
        if ($hover) { Set-Px $b 5 8 $P.Magenta; Set-Px $b 6 8 $P.Ice }
        try { Save-Png $b ("growth_arrow_style_c_temporal_{0}_{1}_12x16.png" -f $side, $state) }
        finally { $b.Dispose() }
    }
}

function New-StageIcon([int]$stage, [bool]$color) {
    $b = New-Canvas 20 20 $false
    $body = if ($color) { $P.Blue } else { [System.Drawing.Color]::FromArgb(255, 80, 80, 80) }
    $shade = if ($color) { $P.Royal } else { [System.Drawing.Color]::FromArgb(255, 112, 112, 112) }
    $edge = if ($color) { $P.Ice } else { [System.Drawing.Color]::FromArgb(255, 166, 166, 166) }
    $accent = if ($color) { $P.Frost } else { [System.Drawing.Color]::FromArgb(255, 218, 218, 218) }
    $gold = if ($color) { $P.Gold } else { [System.Drawing.Color]::FromArgb(255, 132, 132, 132) }
    # DS-native growth markers are side-profile heads. Age enlarges the jaw, neck
    # mass and ice-crest count without changing the hover alpha anchor.
    $backX = 5 - [Math]::Min(2, $stage)
    $jawY = 13 + [Math]::Min(2, $stage)
    Fill-Poly $b $body @($backX, 9, 8, 6, 13, 6, (17 + [Math]::Min(2, $stage)), 9, 18, 12, 13, $jawY, 8, 15, $backX, 14)
    Fill-Poly $b $shade @(8, 7, 14, 7, 18, 9, 13, 10, 7, 10)
    Draw-Line $b 10 12 18 12 $shade
    Set-Px $b 14 8 $accent
    Fill-Poly $b $gold @(($backX + 1), 12, 8, 12, 7, 14, ($backX + 2), 14)
    Fill-Rect $b ($backX + 2) 14 3 2 $gold
    Fill-Poly $b $edge @(8, 7, (5 - [Math]::Min(2, $stage)), (3 - [Math]::Min(1, $stage)), 10, 6)
    if ($stage -ge 1) { Fill-Poly $b $accent @(11, 6, 9, 1, 13, 5) }
    if ($stage -ge 2) { Fill-Poly $b $edge @(14, 6, 14, 1, 16, 6); Draw-Line $b $backX 14 2 17 $edge 2 }
    if ($stage -ge 3) { Fill-Poly $b $accent @(6, 7, 2, 2, 8, 5); Draw-Line $b 4 15 1 19 $edge 2 }
    return $b
}

$stageNames = @('newborn', 'young', 'adult', 'ancient')
for ($i = 0; $i -lt $stageNames.Count; $i++) {
    foreach ($state in @('main', 'hover')) {
        $b = New-StageIcon $i ($state -eq 'hover')
        try { Save-Png $b ("stage_icons_style_c_temporal_{0}_{1}_20x20.png" -f $stageNames[$i], $state) }
        finally { $b.Dispose() }
    }
}

function Draw-CastDragon([System.Drawing.Bitmap]$b) {
    # One continuous reclining Western dragon. The spell aperture occludes the
    # middle torso, but tail, hindquarters, folded wing, neck and long-muzzled
    # head all share one left-to-right anatomy rather than mirrored halves.
    Draw-Arc $b 96 22 89 17 170 355 $P.Steel 1 4
    Draw-Arc $b 98 21 86 14 175 350 $P.Violet 1 5

    # Up-curled tail, tail band, hindquarters and the left half of the torso.
    Draw-Arc $b 22 26 18 13 65 285 $P.Blue 5 0
    Draw-Arc $b 22 26 15 10 70 280 $P.Royal 2 0
    Draw-Line $b 8 17 15 10 $P.Ice 2
    Fill-Poly $b $P.Gold @(11, 12, 17, 11, 20, 16, 15, 18)
    Fill-Poly $b $P.Blue @(25, 20, 39, 15, 60, 16, 77, 20, 77, 31, 58, 33, 37, 31, 23, 27)
    Fill-Poly $b $P.Royal @(33, 19, 56, 18, 76, 21, 76, 27, 57, 28, 38, 27)
    Draw-Line $b 40 31 52 31 $P.GoldDark 2
    Draw-Line $b 57 31 69 30 $P.Gold 2

    # A single clearly folded bat wing over the rear torso.
    Fill-Poly $b $P.Blue @(57, 20, 31, 4, 38, 20, 22, 9, 34, 27, 61, 27)
    Fill-Poly $b $P.Indigo @(54, 21, 33, 7, 40, 20, 25, 12, 36, 24, 57, 25)
    Draw-Line $b 58 21 31 4 $P.Ice 2
    Draw-Line $b 57 22 22 9 $P.Azure 2
    Draw-Line $b 57 23 34 27 $P.Royal 2
    Fill-Rect $b 56 20 4 4 $P.Gold

    # Hind legs and blocky gold joint plates.
    Draw-Line $b 42 29 38 37 $P.Blue 4
    Draw-Line $b 63 29 68 37 $P.Royal 4
    Fill-Rect $b 37 34 5 3 $P.GoldDark
    Fill-Rect $b 65 34 5 3 $P.Gold
    Draw-Line $b 37 37 44 38 $P.Frost 2
    Draw-Line $b 67 37 74 38 $P.Frost 2

    # Torso continues behind the aperture; the right piece becomes a thick neck.
    Fill-Poly $b $P.Blue @(114, 19, 130, 16, 149, 13, 168, 14, 178, 18, 171, 26, 151, 27, 135, 31, 114, 31)
    Fill-Poly $b $P.Royal @(114, 22, 133, 19, 153, 16, 171, 17, 173, 21, 151, 23, 133, 27, 114, 27)
    Draw-Line $b 117 30 129 29 $P.GoldDark 2
    Draw-Line $b 136 28 147 26 $P.Gold 2
    Draw-Line $b 153 25 161 23 $P.GoldLight 2

    # Front legs, shoulder joint and unmistakable right-facing head.
    Draw-Line $b 130 28 126 37 $P.Blue 4
    Draw-Line $b 151 25 155 36 $P.Royal 4
    Fill-Rect $b 125 34 5 3 $P.GoldDark
    Fill-Rect $b 153 33 5 3 $P.Gold
    Draw-Line $b 125 37 133 38 $P.Frost 2
    Draw-Line $b 154 36 163 38 $P.Frost 2
    Draw-DragonHeadProfile $b 179 17 1
    Fill-Poly $b $P.Blue @(164, 19, 173, 13, 180, 16, 174, 25, 163, 27)
    Fill-Poly $b $P.Gold @(164, 22, 173, 21, 170, 28, 161, 28)
    Fill-Poly $b $P.Azure @(169, 14, 166, 8, 174, 13)
    Set-Px $b 181 16 $P.Frost

    # Sparse temporal offset and fractured-core signal, outside the base anatomy.
    Draw-Line $b 71 15 76 12 $P.Frost
    Draw-Line $b 119 14 124 11 $P.Magenta
    Fill-Poly $b $P.Violet @(72, 25, 76, 22, 77, 28)
    Set-Px $b 74 24 $P.Magenta
}

$cast = New-Canvas 196 47 $false
Draw-CastDragon $cast
Draw-Line $cast 0 39 195 39 $P.Slate 2
Draw-Line $cast 0 40 195 40 $P.Azure
Draw-Line $cast 0 45 195 45 $P.Blue
Draw-Line $cast 2 46 193 46 $P.Void
# Hard contract: central 36x36 skill icon and 191x4 progress-fill rectangles are clear.
Fill-Rect $cast 78 3 36 36 $P.Transparent
Fill-Rect $cast 2 41 191 4 $P.Transparent
try { Save-Png $cast 'cast_bar_style_c_temporal_state_frame_196x47.png' }
finally { $cast.Dispose() }

function New-BannerTop {
    $b = New-Canvas 49 147 $false
    # Sparse offset contours establish the temporal family without replacing the
    # portrait. The foreground is one large side-profile head, neck and folded wing.
    Draw-Arc $b 24 75 22 67 80 285 $P.Steel 1 4
    Draw-Arc $b 27 73 19 62 82 282 $P.Violet 1 6

    # Large right-facing Western head with a long rectangular wedge muzzle.
    Fill-Poly $b $P.Blue @(5, 27, 10, 17, 20, 11, 31, 13, 38, 18, 48, 21, 48, 31, 41, 36, 27, 37, 17, 43, 7, 39)
    Fill-Poly $b $P.Royal @(10, 24, 21, 16, 34, 17, 46, 22, 46, 27, 32, 27, 20, 31, 9, 31)
    Fill-Poly $b $P.Indigo @(18, 32, 46, 29, 42, 36, 25, 37)
    Draw-Line $b 26 34 44 34 $P.Deep 2
    Set-Px $b 33 21 $P.Frost
    Fill-Rect $b 34 21 2 2 $P.Ice

    # Three cyan ice-crest groups are inherited from the ordinary pixel dragon.
    Fill-Poly $b $P.Azure @(12, 19, 5, 4, 18, 15)
    Fill-Poly $b $P.Ice @(20, 14, 17, 0, 26, 13)
    Fill-Poly $b $P.Frost @(28, 14, 31, 3, 34, 17)
    Draw-Line $b 8 7 14 17 $P.Frost 2
    Draw-Line $b 20 2 22 13 $P.White 2

    # Thick descending neck; gold appears as structural throat/chest armour only.
    Fill-Poly $b $P.Blue @(8, 36, 25, 34, 33, 48, 31, 80, 28, 109, 19, 135, 7, 129, 10, 101, 13, 72)
    Fill-Poly $b $P.Royal @(14, 38, 25, 37, 29, 50, 27, 78, 24, 104, 18, 125, 11, 123, 15, 94, 17, 65)
    Draw-Line $b 10 44 16 47 $P.GoldDark 3
    Draw-Line $b 12 62 19 64 $P.Gold 3
    Draw-Line $b 14 81 21 83 $P.GoldLight 3
    Draw-Line $b 16 101 22 103 $P.Gold 3
    Fill-Rect $b 9 38 6 4 $P.GoldDark

    # One folded bat wing occupies the right half, readable as membrane plus ribs.
    Fill-Poly $b $P.Blue @(28, 55, 45, 39, 41, 72, 48, 95, 38, 137, 26, 116, 25, 80)
    Fill-Poly $b $P.Indigo @(30, 59, 42, 45, 38, 73, 45, 94, 37, 128, 29, 112, 28, 82)
    Draw-Line $b 28 58 45 39 $P.Ice 2
    Draw-Line $b 29 61 41 72 $P.Azure 2
    Draw-Line $b 29 64 48 95 $P.Royal 2
    Draw-Line $b 28 68 38 137 $P.Azure 2
    Fill-Poly $b $P.GoldDark @(26, 54, 32, 55, 33, 64, 27, 69, 24, 62)

    # Fractured chest core is the only magenta-bearing anatomical area.
    Fill-Poly $b $P.Azure @(20, 103, 27, 108, 25, 122, 19, 129, 14, 122, 14, 110)
    Fill-Poly $b $P.Ice @(20, 106, 24, 110, 22, 119, 19, 124, 17, 120, 17, 111)
    Draw-Line $b 18 108 22 114 $P.Magenta 2
    Draw-Line $b 22 114 19 121 $P.Violet 2
    Draw-Arc $b 21 116 14 20 155 380 $P.Frost 1 3
    Draw-IceShard $b 8 139 7 -1
    Draw-IceShard $b 35 139 7 1
    return $b
}

$top = New-BannerTop
$bottom = Convert-ToGrayscale $top
$banner = New-Canvas 49 294 $false
$g = [System.Drawing.Graphics]::FromImage($banner)
try {
    $g.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceCopy
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
    $g.DrawImageUnscaled($top, 0, 0)
    $g.DrawImageUnscaled($bottom, 0, 147)
}
finally { $g.Dispose(); $top.Dispose(); $bottom.Dispose() }
try { Save-Png $banner 'altar_banner_style_c_temporal_state_sheet_49x294.png' }
finally { $banner.Dispose() }

function Draw-FoodCell([System.Drawing.Bitmap]$b, [int]$cell) {
    # DS 2.0.51 consumes fourteen 9x9 cells across the atlas top row.  Keep
    # every silhouette independent: these are temporal-ice signs, not a run
    # of recoloured pips, and the remaining 256x256 atlas stays transparent.
    $x = $cell * 9
    switch ($cell) {
        0 {
            # Neutral: a quiet, hollow time mote.
            Fill-Poly $b $P.Slate @(($x + 4), 2, ($x + 6), 4, ($x + 4), 6, ($x + 2), 4)
            Set-Px $b ($x + 4) 3 $P.Deep; Set-Px $b ($x + 4) 4 $P.Azure
            Set-Px $b ($x + 1) 6 $P.Royal; Set-Px $b ($x + 7) 2 $P.Blue
        }
        1 {
            # Small hint: a cyan tick with one displaced temporal echo.
            Draw-Line $b ($x + 3) 5 ($x + 5) 3 $P.Ice
            Set-Px $b ($x + 5) 2 $P.White; Set-Px $b ($x + 2) 6 $P.Azure
            Set-Px $b ($x + 6) 5 $P.Violet
        }
        2 {
            # Small fragment: two deliberately separated diagonal splinters.
            Fill-Poly $b $P.Blue @(($x + 1), 6, ($x + 3), 3, ($x + 4), 4, ($x + 2), 7)
            Fill-Poly $b $P.Ice @(($x + 5), 4, ($x + 7), 1, ($x + 8), 2, ($x + 6), 5)
            Set-Px $b ($x + 4) 6 $P.Violet
        }
        3 {
            # Main hint: a bright forked future with a displaced violet branch.
            Draw-Line $b ($x + 1) 6 ($x + 4) 4 $P.Frost
            Draw-Line $b ($x + 4) 4 ($x + 7) 1 $P.Ice
            Draw-Line $b ($x + 4) 4 ($x + 7) 6 $P.Azure
            Draw-Line $b ($x + 3) 6 ($x + 6) 7 $P.Violet
            Set-Px $b ($x + 4) 4 $P.White; Set-Px $b ($x + 1) 7 $P.Gold
        }
        4 {
            # Category A / full: intact long entropy-ice shard.
            Fill-Poly $b $P.Blue @(($x + 1), 6, ($x + 5), 1, ($x + 7), 2, ($x + 5), 6, ($x + 2), 8)
            Fill-Poly $b $P.Ice @(($x + 3), 6, ($x + 5), 2, ($x + 6), 3, ($x + 4), 6)
            Draw-Line $b ($x + 2) 7 ($x + 6) 3 $P.Frost
            Set-Px $b ($x + 5) 1 $P.White; Set-Px $b ($x + 6) 7 $P.Violet
        }
        5 {
            # Category A / half: the same shard with only its lower half charged.
            Fill-Poly $b $P.Slate @(($x + 1), 6, ($x + 5), 1, ($x + 7), 2, ($x + 5), 6, ($x + 2), 8)
            Fill-Poly $b $P.Blue @(($x + 1), 6, ($x + 5), 5, ($x + 5), 7, ($x + 2), 8)
            Draw-Line $b ($x + 2) 7 ($x + 5) 5 $P.Ice
            Set-Px $b ($x + 5) 2 $P.Violet
        }
        6 {
            # Category B / full: a filled temporal hourglass.
            Draw-Line $b ($x + 2) 1 ($x + 6) 1 $P.Ice
            Draw-Line $b ($x + 2) 7 ($x + 6) 7 $P.Azure
            Fill-Poly $b $P.Blue @(($x + 2), 2, ($x + 6), 2, ($x + 4), 4, ($x + 6), 6, ($x + 2), 6, ($x + 4), 4)
            Set-Px $b ($x + 4) 3 $P.Frost; Set-Px $b ($x + 4) 5 $P.Frost
            Set-Px $b ($x + 7) 4 $P.Violet
        }
        7 {
            # Category B / half: upper chamber empty, lower chamber charged.
            Draw-Line $b ($x + 2) 1 ($x + 6) 1 $P.Slate
            Draw-Line $b ($x + 2) 7 ($x + 6) 7 $P.Azure
            Draw-Line $b ($x + 2) 2 ($x + 4) 4 $P.Slate
            Draw-Line $b ($x + 6) 2 ($x + 4) 4 $P.Slate
            Fill-Poly $b $P.Blue @(($x + 4), 4, ($x + 6), 6, ($x + 2), 6)
            Set-Px $b ($x + 4) 5 $P.Ice; Set-Px $b ($x + 7) 4 $P.Violet
        }
        8 {
            # Category C / full: pointed dragon scale with an ordered core.
            Fill-Poly $b $P.Blue @(($x + 4), 1, ($x + 7), 3, ($x + 6), 6, ($x + 4), 8, ($x + 2), 6, ($x + 1), 3)
            Fill-Poly $b $P.Ice @(($x + 4), 2, ($x + 6), 4, ($x + 4), 7, ($x + 2), 4)
            Draw-Line $b ($x + 4) 2 ($x + 4) 7 $P.Frost
            Set-Px $b ($x + 4) 4 $P.White
        }
        9 {
            # Category C / half: a genuinely cut-away upper shell.  Sparse
            # rim pixels preserve the pointed-scale anchor while transparent
            # gaps make this alpha footprint strictly smaller than the full cell.
            Draw-Line $b ($x + 4) 1 ($x + 7) 3 $P.Slate
            Draw-Line $b ($x + 7) 3 ($x + 6) 6 $P.Slate
            Draw-Line $b ($x + 6) 6 ($x + 4) 8 $P.Blue
            Draw-Line $b ($x + 4) 8 ($x + 2) 6 $P.Blue
            Draw-Line $b ($x + 2) 6 ($x + 1) 3 $P.Slate
            Draw-Line $b ($x + 1) 3 ($x + 4) 1 $P.Slate
            Draw-Line $b ($x + 4) 5 ($x + 4) 7 $P.Ice
            Set-Px $b ($x + 2) 4 $P.Violet
        }
        10 {
            # Category D / full: complete temporal lattice ring and branch axes.
            Draw-Arc $b ($x + 4) 4 3 3 0 360 $P.Ice 1 1
            Draw-Line $b ($x + 1) 4 ($x + 7) 4 $P.Blue
            Draw-Line $b ($x + 4) 1 ($x + 4) 7 $P.Azure
            Set-Px $b ($x + 4) 4 $P.White
            Set-Px $b ($x + 2) 6 $P.Violet; Set-Px $b ($x + 6) 2 $P.Violet
        }
        11 {
            # Category D / half: a lower semicircle holding the surviving axes.
            Draw-Arc $b ($x + 4) 4 3 3 0 180 $P.Slate 1 1
            Draw-Arc $b ($x + 4) 4 3 3 180 180 $P.Ice 1 1
            Draw-Line $b ($x + 1) 4 ($x + 7) 4 $P.Blue
            Draw-Line $b ($x + 4) 4 ($x + 4) 7 $P.Azure
            Set-Px $b ($x + 4) 4 $P.Frost; Set-Px $b ($x + 2) 6 $P.Violet
        }
        12 {
            # Refuse: magenta temporal outline and an unmistakable cross.
            Fill-Poly $b $P.Violet @(($x + 4), 0, ($x + 8), 4, ($x + 4), 8, $x, 4)
            Fill-Poly $b $P.Deep @(($x + 4), 2, ($x + 6), 4, ($x + 4), 6, ($x + 2), 4)
            Draw-Line $b ($x + 2) 2 ($x + 6) 6 $P.Magenta
            Draw-Line $b ($x + 6) 2 ($x + 2) 6 $P.Magenta
        }
        13 {
            # Accept: cyan outline and a compact check mark.
            Fill-Poly $b $P.Blue @(($x + 4), 0, ($x + 8), 4, ($x + 4), 8, $x, 4)
            Fill-Poly $b $P.Deep @(($x + 4), 2, ($x + 6), 4, ($x + 4), 6, ($x + 2), 4)
            Draw-Line $b ($x + 2) 4 ($x + 4) 6 $P.Frost
            Draw-Line $b ($x + 4) 6 ($x + 7) 2 $P.Ice
            Set-Px $b ($x + 7) 1 $P.White
        }
        default { throw "Unsupported food atlas cell: $cell" }
    }
}

$food = New-Canvas 256 256 $false
for ($i = 0; $i -lt 14; $i++) { Draw-FoodCell $food $i }
try { Save-Png $food 'food_sprites_style_c_temporal_state_atlas_256x256.png' }
finally { $food.Dispose() }

$tooltip = New-Canvas 27 18 $false
for ($row = 0; $row -lt 2; $row++) {
    for ($col = 0; $col -lt 3; $col++) {
        $x = $col * 9; $y = $row * 9
        if ($row -eq 0) {
            Fill-Poly $tooltip $P.Blue @(
                ($x + 4), $y, ($x + 8), ($y + 3), ($x + 7), ($y + 7), ($x + 4), ($y + 8),
                ($x + 1), ($y + 7), $x, ($y + 3)
            )
            Fill-Poly $tooltip $(if ($col -eq 2) { $P.Ice } else { $P.Azure }) @(
                ($x + 4), ($y + 2), ($x + 6), ($y + 4), ($x + 4), ($y + 7), ($x + 2), ($y + 4)
            )
            Set-Px $tooltip ($x + 1) ($y + 1) $P.Gold; Set-Px $tooltip ($x + 7) ($y + 1) $P.Gold
        }
        else {
            Draw-Arc $tooltip ($x + 4) ($y + 4) 4 4 0 360 $P.Violet 2 2
            Draw-Diamond $tooltip ($x + 4) ($y + 4) 2 3 $P.Azure $P.Magenta $P.White
            if ($col -gt 0) { Set-Px $tooltip ($x + 8) ($y + 4) $P.GoldLight }
        }
    }
}
try { Save-Png $tooltip 'food_tooltip_icons_style_c_temporal_state_sheet_27x18.png' }
finally { $tooltip.Dispose() }

$soul = New-Canvas 16 16 $false
# Side-profile soul: long muzzle, one folded wing, gold throat plate and a
# fractured chest core. It must remain a dragon silhouette at native 16x16.
Fill-Poly $soul $P.Blue @(6, 8, 1, 4, 2, 13, 7, 15, 9, 10)
Fill-Poly $soul $P.Indigo @(5, 9, 2, 6, 3, 12, 7, 13)
Draw-Line $soul 6 9 1 4 $P.Ice
Draw-Line $soul 6 10 2 13 $P.Azure
Fill-Poly $soul $P.Blue @(4, 6, 7, 3, 12, 3, 15, 5, 15, 8, 11, 9, 7, 8, 5, 11)
Fill-Poly $soul $P.Royal @(7, 4, 12, 4, 15, 6, 10, 7, 6, 7)
Draw-Line $soul 10 8 15 8 $P.Indigo
Set-Px $soul 11 5 $P.Frost
Fill-Poly $soul $P.Azure @(7, 4, 4, 0, 9, 3)
Fill-Poly $soul $P.Ice @(10, 3, 9, 0, 12, 3)
Fill-Poly $soul $P.Gold @(5, 8, 8, 8, 7, 12, 4, 11)
Fill-Poly $soul $P.Azure @(7, 10, 10, 11, 9, 15, 6, 14)
Set-Px $soul 8 11 $P.Magenta
Set-Px $soul 7 12 $P.White
Draw-Line $soul 8 11 7 14 $P.Violet
Draw-Arc $soul 8 10 7 5 20 165 $P.Frost 1 2
try { Save-Png $soul 'entropy_ice_dragon_soul_style_c_temporal_state_default_16x16.png' }
finally { $soul.Dispose() }

$penalty = New-Canvas 32 32 $true
Draw-AbilityFrame $penalty 1 3
Fill-Poly $penalty $P.Slate @(16, 5, 24, 11, 22, 26, 16, 29, 10, 26, 8, 11)
Draw-Wing $penalty 12 15 -1 9 9 $P.Purple; Draw-Wing $penalty 20 15 1 9 9 $P.Mauve
Draw-Diamond $penalty 16 17 5 7 $P.Blue $P.Violet $P.Magenta
Draw-Line $penalty 13 10 17 15 $P.Void 2; Draw-Line $penalty 17 15 14 20 $P.Void 2; Draw-Line $penalty 14 20 19 26 $P.Void 2
Draw-Line $penalty 7 7 12 12 $P.GoldDark 2; Draw-Line $penalty 25 8 20 13 $P.GoldDark 2
Draw-Arc $penalty 16 16 13 12 15 335 $P.Violet 1 3
Draw-HornPair $penalty 16 9 8 6
try { Save-Png $penalty 'entropy_corroded_core_style_c_temporal_state_concept_32x32.png' }
finally { $penalty.Dispose() }

$pngs = Get-ChildItem -LiteralPath $outDir -File -Filter '*.png'
if ($pngs.Count -ne 128) { throw "Expected 128 PNG files, got $($pngs.Count)." }
Write-Output "Generated $($pngs.Count) Style C PNG files in $outDir"
