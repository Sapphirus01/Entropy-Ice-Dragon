param(
    [string]$OutputDir = "art/ui-review/style_a_official"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

function Color([string]$hex) {
    $h = $hex.TrimStart('#')
    [Drawing.Color]::FromArgb(255,
        [Convert]::ToInt32($h.Substring(0,2),16),
        [Convert]::ToInt32($h.Substring(2,2),16),
        [Convert]::ToInt32($h.Substring(4,2),16))
}

$C = @{
    clear=[Drawing.Color]::FromArgb(0,0,0,0); void=Color '#050A1D'; midnight=Color '#061241'
    navy=Color '#091B40'; deep=Color '#13235D'; border=Color '#1D3255'; armor=Color '#22397C'
    cobalt=Color '#1E50D2'; blue=Color '#1181EE'; steel=Color '#3A6291'; mist=Color '#5587AE'
    pale=Color '#86B6CB'; cyan=Color '#43D8F4'; ice=Color '#ADF7FF'; white=Color '#E8FBFF'
    purple=Color '#3F2970'; violet=Color '#7331D3'; membrane=Color '#806697'; magenta=Color '#D746E7'
    gold=Color '#B78B43'; rust=Color '#806239'
}
$StyleId = 'style_a_official'
$Out = [IO.Path]::GetFullPath((Join-Path (Get-Location) $OutputDir))
[string]$ExpectedOut = [IO.Path]::GetFullPath((Join-Path (Get-Location) "art/ui-review/$StyleId"))
if (-not $Out.Equals($ExpectedOut,[StringComparison]::OrdinalIgnoreCase)) {
    throw "Style A generator may only replace $ExpectedOut (resolved output was $Out)"
}
[IO.Directory]::CreateDirectory($Out) | Out-Null
Get-ChildItem -LiteralPath $Out -File -Filter '*.png' -ErrorAction SilentlyContinue |
    ForEach-Object { Remove-Item -LiteralPath $_.FullName -Force }

function Canvas([int]$w,[int]$h) {
    $b=[Drawing.Bitmap]::new($w,$h,[Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g=[Drawing.Graphics]::FromImage($b)
    try {$null=($g.CompositingMode=[Drawing.Drawing2D.CompositingMode]::SourceCopy);$g.Clear($C.clear)} finally {$g.Dispose()}
    return ,$b
}
function Px($b,[int]$x,[int]$y,[Drawing.Color]$c) {if($x-ge 0-and$y-ge 0-and$x-lt$b.Width-and$y-lt$b.Height){$b.SetPixel($x,$y,$c)}}
function Rect($b,[Drawing.Color]$c,[int]$x,[int]$y,[int]$w,[int]$h) {for($j=$y;$j-lt$y+$h;$j++){for($i=$x;$i-lt$x+$w;$i++){Px $b $i $j $c}}}
function Line($b,[Drawing.Color]$c,[int]$x0,[int]$y0,[int]$x1,[int]$y1,[int]$t=1) {
    $dx=[Math]::Abs($x1-$x0);$sx=if($x0-lt$x1){1}else{-1};$dy=-[Math]::Abs($y1-$y0);$sy=if($y0-lt$y1){1}else{-1};$e=$dx+$dy
    while($true){$r=[Math]::Floor(($t-1)/2);for($oy=-$r;$oy-le$r;$oy++){for($ox=-$r;$ox-le$r;$ox++){Px $b ($x0+$ox) ($y0+$oy) $c}}
        if($x0-eq$x1-and$y0-eq$y1){break};$e2=2*$e;if($e2-ge$dy){$e+=$dy;$x0+=$sx};if($e2-le$dx){$e+=$dx;$y0+=$sy}}
}
function Polyline($b,[Drawing.Color]$c,[array]$p,[int]$t=1){for($i=0;$i-lt$p.Count-1;$i++){Line $b $c $p[$i][0] $p[$i][1] $p[$i+1][0] $p[$i+1][1] $t}}
function Polygon($b,[Drawing.Color]$c,[array]$p) {
    $pts=[Drawing.Point[]]@($p|ForEach-Object{[Drawing.Point]::new([int]$_[0],[int]$_[1])})
    $g=[Drawing.Graphics]::FromImage($b);$br=[Drawing.SolidBrush]::new($c)
    try{$null=($g.SmoothingMode=[Drawing.Drawing2D.SmoothingMode]::None);$null=($g.PixelOffsetMode=[Drawing.Drawing2D.PixelOffsetMode]::Half);$null=($g.CompositingMode=[Drawing.Drawing2D.CompositingMode]::SourceCopy);$g.FillPolygon($br,$pts)}finally{$br.Dispose();$g.Dispose()}
}
function Ring($b,[Drawing.Color]$c,[int]$cx,[int]$cy,[int]$r,[int]$t=1) {
    $o=$r*$r;$ir=[Math]::Max(0,$r-$t);$inn=$ir*$ir
    for($y=$cy-$r;$y-le$cy+$r;$y++){for($x=$cx-$r;$x-le$cx+$r;$x++){$d=($x-$cx)*($x-$cx)+($y-$cy)*($y-$cy);if($d-le$o-and$d-ge$inn){Px $b $x $y $c}}}
}
function Gray($b){for($y=0;$y-lt$b.Height;$y++){for($x=0;$x-lt$b.Width;$x++){$p=$b.GetPixel($x,$y);if($p.A-eq0){continue};$v=[int][Math]::Round(.2126*$p.R+.7152*$p.G+.0722*$p.B);$b.SetPixel($x,$y,[Drawing.Color]::FromArgb(255,$v,$v,$v))}}}
function Save($b,[string]$name){$b.Save((Join-Path $Out $name),[Drawing.Imaging.ImageFormat]::Png);$b.Dispose()}

function Frame($b){
    Rect $b $C.void 0 0 32 32; Rect $b $C.deep 0 0 32 2; Rect $b $C.deep 0 30 32 2; Rect $b $C.deep 0 0 2 32; Rect $b $C.deep 30 0 2 32
    Rect $b $C.midnight 2 2 28 28
    Polygon $b $C.navy @(@(3,3),@(13,3),@(3,13));Polygon $b $C.navy @(@(29,19),@(29,29),@(19,29))
    Line $b $C.border 4 28 11 28;Line $b $C.border 28 4 28 11
}
function Core($b,[int]$cx=16,[int]$cy=16,[int]$r=5) {
    Polygon $b $C.purple @(@($cx,($cy-$r-1)),@(($cx+$r+1),$cy),@($cx,($cy+$r+1)),@(($cx-$r-1),$cy))
    Polygon $b $C.cobalt @(@($cx,($cy-$r)),@(($cx+$r),$cy),@($cx,($cy+$r)),@(($cx-$r),$cy))
    Polygon $b $C.cyan @(@($cx,($cy-$r+1)),@(($cx+$r-1),$cy),@($cx,$cy))
    Polygon $b $C.blue @(@(($cx-$r+1),$cy),@($cx,$cy),@($cx,($cy+$r-1)))
    Polygon $b $C.magenta @(@($cx,($cy-2)),@(($cx+2),$cy),@($cx,($cy+3)),@(($cx-2),$cy));Px $b $cx ($cy-2) $C.white
}
function Shard($b,[int]$x,[int]$y,[int]$len,[int]$side=1,[Drawing.Color]$tone=$null){
    if($null-eq$tone){$tone=$C.cyan};Polygon $b $C.deep @(@($x,($y+1)),@(($x+$side*$len),($y-$len)),@(($x+$side*($len-1)),($y+1)),@($x,($y+3)));Line $b $tone $x $y ($x+$side*($len-1)) ($y-$len+1);Px $b ($x+$side*$len) ($y-$len) $C.ice
}
function Wing($b,[int]$cx,[int]$cy,[int]$side,[int]$size=1){
    $p={param($d)$cx+$side*$d};$lift=if($size-gt1){2}else{0}
    Polygon $b $C.deep @(@((&$p 1),($cy+3)),@((&$p 4),($cy-4-$lift)),@((&$p 12),($cy-9-$lift)),@((&$p 10),($cy-1)),@((&$p 14),($cy+4)),@((&$p 8),($cy+2)),@((&$p 5),($cy+8)),@((&$p 2),($cy+5)))
    Polygon $b $C.navy @(@((&$p 3),($cy+1)),@((&$p 5),($cy-3-$lift)),@((&$p 10),($cy-6-$lift)),@((&$p 8),$cy),@((&$p 11),($cy+3)),@((&$p 6),($cy+2)),@((&$p 5),($cy+5)))
    Polyline $b $C.cobalt @(@((&$p 2),($cy+2)),@((&$p 5),($cy-4-$lift)),@((&$p 12),($cy-9-$lift))) 2
    Polyline $b $C.cyan @(@((&$p 3),($cy+1)),@((&$p 8),$cy),@((&$p 11),($cy+3)))
    Polygon $b $C.gold @(@((&$p 1),($cy+1)),@((&$p 4),($cy-1)),@((&$p 5),($cy+2)),@((&$p 2),($cy+4)))
}
function Head($b,[int]$x,[int]$y,[int]$face=1){
    $p={param($d)$x+$face*$d}
    # DS-native side-view Western dragon: blocky long muzzle, one eye, short thick neck.
    Polygon $b $C.deep @(@((&$p 0),($y+4)),@((&$p 2),($y-4)),@((&$p 8),($y-5)),@((&$p 11),($y-2)),@((&$p 16),($y-2)),@((&$p 16),($y+3)),@((&$p 11),($y+4)),@((&$p 7),($y+7)),@((&$p 2),($y+7)))
    Polygon $b $C.armor @(@((&$p 3),($y+2)),@((&$p 4),($y-3)),@((&$p 8),($y-3)),@((&$p 11),($y-1)),@((&$p 15),($y-1)),@((&$p 15),($y+2)),@((&$p 10),($y+2)),@((&$p 7),($y+5)),@((&$p 3),($y+5)))
    Rect $b $C.cobalt (&$p 6) ($y-2) 5 3
    Line $b $C.cyan (&$p 7) ($y-2) (&$p 11) ($y-1) 2;Px $b (&$p 10) ($y-1) $C.ice
    Line $b $C.midnight (&$p 11) ($y+2) (&$p 15) ($y+2);Px $b (&$p 14) $y $C.cyan
    # Two-to-three cyan ice crest clusters; never a jeweled horn crown.
    Polygon $b $C.cyan @(@((&$p 3),($y-4)),@((&$p 1),($y-9)),@((&$p 5),($y-6)))
    Polygon $b $C.ice @(@((&$p 6),($y-5)),@((&$p 6),($y-10)),@((&$p 9),($y-5)))
    Polygon $b $C.cobalt @(@((&$p 0),($y-3)),@((&$p -3),($y-7)),@((&$p 2),($y-5)))
    # Gold is blocky throat/chest armor, not trim or jewelry.
    Polygon $b $C.gold @(@((&$p 2),($y+4)),@((&$p 7),($y+4)),@((&$p 5),($y+8)),@((&$p 1),($y+8)))
}
function Tail($b,[Drawing.Color]$tone=$null,[int]$y=25){
    if($null-eq$tone){$tone=$C.cobalt};Polyline $b $C.deep @(@(4,($y-2)),@(6,($y+2)),@(14,($y+4)),@(23,($y+2)),@(28,($y-4))) 4;Polyline $b $tone @(@(4,($y-2)),@(7,($y+1)),@(15,($y+2)),@(23,($y+1)),@(28,($y-4))) 2;Px $b 28 ($y-5) $C.ice
}
function Crown($b,[int]$cx=16,[int]$y=7){
    Polygon $b $C.cobalt @(@(($cx-8),($y+4)),@(($cx-10),($y-2)),@(($cx-5),($y+2)))
    Polygon $b $C.cyan @(@(($cx-2),($y+4)),@(($cx-2),($y-3)),@(($cx+1),($y+3)))
    Polygon $b $C.ice @(@(($cx+4),($y+4)),@(($cx+7),($y-1)),@(($cx+7),($y+5)))
}
function Claw($b,[int]$cx,[int]$cy,[int]$side){
    Polygon $b $C.armor @(@(($cx-3),($cy-3)),@(($cx+3),($cy-2)),@(($cx+4),($cy+3)),@($cx,($cy+5)),@(($cx-4),($cy+2)))
    Polyline $b $C.cyan @(@(($cx+$side*2),$cy),@(($cx+$side*6),($cy-3)),@(($cx+$side*7),($cy-6)));Polyline $b $C.ice @(@(($cx+$side*2),($cy+2)),@(($cx+$side*7),$cy),@(($cx+$side*8),($cy-2)))
}
function Scale($b,[int]$cx=16,[int]$cy=16){
    # A dragon-specific reverse scale: pointed rhomboid shoulders, horn-root ridges,
    # a central keel and two visibly split lower tips.  It must never read as a shield.
    Polygon $b $C.deep @(
        @($cx,($cy-13)),@(($cx+5),($cy-9)),@(($cx+9),($cy-4)),
        @(($cx+7),($cy+5)),@(($cx+4),($cy+9)),@(($cx+3),($cy+13)),
        @($cx,($cy+9)),@(($cx-3),($cy+13)),@(($cx-4),($cy+9)),
        @(($cx-7),($cy+5)),@(($cx-9),($cy-4)),@(($cx-5),($cy-9))
    )
    Polygon $b $C.cobalt @(
        @($cx,($cy-10)),@(($cx+6),($cy-4)),@(($cx+5),($cy+4)),
        @($cx,($cy+8)),@(($cx-5),($cy+4)),@(($cx-6),($cy-4))
    )
    Polygon $b $C.cyan @(@($cx,($cy-9)),@(($cx+5),($cy-3)),@($cx,($cy+1)))
    Polygon $b $C.blue @(@(($cx-5),($cy-3)),@($cx,($cy+1)),@($cx,($cy+7)),@(($cx-4),($cy+4)))
    Line $b $C.ice $cx ($cy-9) $cx ($cy+8)
    Polyline $b $C.midnight @(@(($cx-5),($cy+1)),@($cx,($cy+6)),@(($cx+5),($cy+1))) 2
    Polyline $b $C.cyan @(@(($cx-7),($cy-4)),@(($cx-4),($cy-10)),@(($cx-1),($cy-12))) 2
    Polyline $b $C.cobalt @(@(($cx+7),($cy-4)),@(($cx+4),($cy-10)),@(($cx+1),($cy-12))) 2
    Polygon $b $C.magenta @(@($cx,($cy-2)),@(($cx+2),$cy),@($cx,($cy+3)),@(($cx-2),$cy))
}

function HexRing($b,[Drawing.Color]$tone,[int]$cx,[int]$cy,[int]$rx,[int]$ry,[int]$t=1){
    $hx=[int][Math]::Max(1,[Math]::Floor($rx/2))
    Polyline $b $tone @(
        @(($cx-$hx),($cy-$ry)),@(($cx+$hx),($cy-$ry)),
        @(($cx+$rx),$cy),@(($cx+$hx),($cy+$ry)),
        @(($cx-$hx),($cy+$ry)),@(($cx-$rx),$cy),
        @(($cx-$hx),($cy-$ry))
    ) $t
}

function SideDragonBase($b){
    # Compact ordinary entropy-ice dragon torso: right-facing long muzzle,
    # short neck, cobalt body, cyan ice crest and blocky gold throat armor.
    Polygon $b $C.deep @(@(4,21),@(6,15),@(12,12),@(18,12),@(21,9),@(25,7),@(28,9),@(31,10),@(31,15),@(27,16),@(24,19),@(21,24),@(13,26),@(7,25))
    Polygon $b $C.armor @(@(6,21),@(8,16),@(13,14),@(19,14),@(22,11),@(25,9),@(27,11),@(30,11),@(30,14),@(26,14),@(23,17),@(20,22),@(13,24),@(8,23))
    Polygon $b $C.cobalt @(@(8,19),@(11,15),@(19,15),@(22,12),@(25,10),@(25,15),@(21,19),@(18,23),@(10,22))
    Line $b $C.cyan 22 11 28 11 2;Px $b 25 10 $C.ice
    Line $b $C.midnight 27 14 30 14;Px $b 29 12 $C.cyan
    Polygon $b $C.cyan @(@(21,10),@(19,4),@(24,8))
    Polygon $b $C.ice @(@(24,8),@(25,3),@(27,9))
    Polygon $b $C.gold @(@(21,16),@(25,15),@(23,21),@(19,22))
}

function DrawAvatar($b,[int]$level){
    SideDragonBase $b
    if($level-ge1){
        # Chest core armor and breastbone cup.
        Polygon $b $C.deep @(@(8,22),@(13,18),@(18,21),@(21,27),@(15,30),@(9,27))
        Polyline $b $C.cyan @(@(9,23),@(13,20),@(16,27),@(19,23)) 2
        Core $b 14 23 3
        Rect $b $C.gold 13 27 4 2
    }
    if($level-ge2){
        # Shoulder and folded wing-root crystal armor.
        Polygon $b $C.deep @(@(9,17),@(6,8),@(13,3),@(18,9),@(20,16),@(15,14))
        Polygon $b $C.membrane @(@(10,14),@(9,9),@(13,6),@(16,10),@(17,14))
        Polyline $b $C.cobalt @(@(9,16),@(7,8),@(13,3),@(18,9)) 2
        Polygon $b $C.cyan @(@(17,14),@(19,7),@(22,12),@(20,17))
        Rect $b $C.gold 9 15 5 2
    }
    if($level-ge3){
        # Dorsal entropy-ice plates grow as three large readable spines.
        Polygon $b $C.cyan @(@(7,15),@(4,7),@(10,13))
        Polygon $b $C.ice @(@(12,13),@(11,5),@(16,12))
        Polygon $b $C.cobalt @(@(17,13),@(18,5),@(21,14))
        Polyline $b $C.blue @(@(6,17),@(11,14),@(17,14),@(21,16)) 2
    }
    if($level-ge4){
        # Four-limb read plus an upward-curled, banded tail ring.
        Polyline $b $C.deep @(@(7,21),@(2,23),@(3,28),@(10,30),@(17,28)) 4
        Polyline $b $C.cobalt @(@(7,21),@(3,24),@(5,27),@(11,28),@(17,27)) 2
        Rect $b $C.gold 4 24 3 2
        foreach($leg in @(@(9,23,-1),@(13,24,-1),@(19,21,1),@(22,19,1))){
            $x=$leg[0];$y=$leg[1];$s=$leg[2]
            Line $b $C.cobalt $x $y ($x+$s*2) 28 3
            Line $b $C.ice ($x+$s*2) 28 ($x+$s*5) 29
        }
    }
}

function DrawTenacity($b,[int]$level){
    # A single dragon scale is the stable anchor; learned state reveals an
    # ordered lattice and three distinct load-bearing thresholds.
    Polygon $b $C.deep @(@(16,3),@(25,9),@(25,21),@(20,29),@(12,29),@(7,21),@(7,9))
    Polygon $b $C.armor @(@(16,6),@(22,10),@(22,20),@(18,26),@(14,26),@(10,20),@(10,10))
    Line $b $C.cobalt 16 7 16 26 2
    if($level-ge1){
        foreach($x in 12,16,20){Line $b $C.cyan $x 10 $x 23}
        foreach($y in 12,17,22){Line $b $C.ice 11 $y 21 $y 2}
        Polygon $b $C.cobalt @(@(8,9),@(4,12),@(8,14));Polygon $b $C.cyan @(@(8,15),@(3,18),@(8,20));Polygon $b $C.ice @(@(9,21),@(5,25),@(11,25))
        Rect $b $C.gold 14 26 5 2
    }
}

function DrawRevival($b,[int]$level){
    if($level-ge1){
        Ring $b $C.deep 15 17 13 3;Ring $b $C.cyan 15 17 12 1
        Line $b $C.ice 15 3 15 7 2;Line $b $C.ice 2 17 6 17 2;Line $b $C.ice 24 17 29 17 2
    }
    SideDragonBase $b
    Core $b 13 22 3
    if($level-ge1){
        # Recorded scale ejects upward from the breast core as time freezes.
        Polygon $b $C.deep @(@(15,18),@(14,8),@(19,4),@(23,8),@(21,15))
        Polygon $b $C.cyan @(@(17,16),@(16,9),@(19,6),@(21,9),@(20,14))
        Line $b $C.ice 18 14 19 7 2
        foreach($q in @(@(5,7),@(8,4),@(25,6),@(27,11),@(6,27),@(25,26))){
            Polygon $b $C.cyan @(@($q[0],($q[1]-2)),@(($q[0]+2),$q[1]),@($q[0],($q[1]+2)),@(($q[0]-2),$q[1]))
        }
        Px $b 13 22 $C.white
    }
}

function DrawPower($b,[int]$level){
    SideDragonBase $b
    # Even locked, Power has a distinct dormant belly scale so its reduced
    # grayscale silhouette cannot duplicate Avatar's unarmored anchor.
    Polygon $b $C.deep @(@(10,21),@(14,19),@(17,22),@(14,25),@(10,24))
    Line $b $C.armor 11 22 15 22 2
    if($level-ge1){
        # Overlapping scale plates and paired ribs reinforce the same body/core.
        foreach($q in @(@(8,15),@(13,13),@(18,14))){
            Polygon $b $C.cobalt @(@($q[0],($q[1]-3)),@(($q[0]+4),($q[1]-1)),@(($q[0]+2),($q[1]+3)),@(($q[0]-2),($q[1]+1)))
            Line $b $C.cyan $q[0] ($q[1]-2) ($q[0]+2) ($q[1]+1)
        }
        Polygon $b $C.deep @(@(8,23),@(12,18),@(15,23),@(18,18),@(22,24),@(17,29),@(12,29))
        Polyline $b $C.ice @(@(9,24),@(12,20),@(15,26),@(18,20),@(21,24)) 2
        Core $b 15 24 4
        Polygon $b $C.armor @(@(19,18),@(24,17),@(26,23),@(22,27),@(18,24))
        Line $b $C.cyan 22 20 26 24 2
        Rect $b $C.gold 18 25 5 2
    }
}

function DrawMagicResistance($b,[int]$level){
    # Small side-view head braces against a flat-topped hexagonal ice ripple.
    Polygon $b $C.deep @(@(3,20),@(4,13),@(9,10),@(13,11),@(16,13),@(18,13),@(18,17),@(14,18),@(11,21),@(6,22))
    Polygon $b $C.cobalt @(@(5,19),@(6,14),@(10,12),@(13,13),@(16,14),@(17,14),@(17,16),@(13,16),@(10,19),@(6,20))
    Polygon $b $C.cyan @(@(8,12),@(7,7),@(11,11));Px $b 12 13 $C.ice
    Polygon $b $C.gold @(@(10,18),@(14,17),@(12,21),@(9,21))
    HexRing $b $C.steel 20 17 3 4 1
    if($level-ge1){HexRing $b $C.cyan 20 17 5 6 3;Polygon $b $C.ice @(@(20,13),@(23,17),@(20,21),@(17,17))}
    if($level-ge2){HexRing $b $C.cobalt 20 17 7 9 3;Line $b $C.cyan 14 17 18 17 2;Line $b $C.ice 22 17 27 17 2}
    if($level-ge3){HexRing $b $C.ice 20 17 10 12 1;Polygon $b $C.cyan @(@(10,17),@(7,14),@(10,12));Polygon $b $C.cyan @(@(30,17),@(32,14),@(32,20))}
    if($level-ge4){
        # The outer wave fractures at alternating vertices while remaining hexagonal.
        Rect $b $C.midnight 15 5 4 2;Rect $b $C.midnight 27 10 3 3;Rect $b $C.midnight 13 26 4 2
        Polygon $b $C.ice @(@(15,4),@(12,1),@(18,2));Polygon $b $C.cyan @(@(29,9),@(31,5),@(32,11));Polygon $b $C.cobalt @(@(14,28),@(10,30),@(17,30))
        Polygon $b $C.cyan @(@(10,12),@(5,9),@(9,7));Polygon $b $C.ice @(@(28,23),@(32,27),@(26,26))
        Line $b $C.midnight 11 7 16 11 2;Line $b $C.midnight 23 24 27 28 2
    }
}

function DrawLowEntropyResistance($b,[int]$level){
    # Closed blue-white core; lattice expands outward and arrests purple heat.
    Polygon $b $C.deep @(@(16,11),@(22,17),@(16,24),@(10,17))
    Polygon $b $C.cobalt @(@(16,13),@(20,17),@(16,22),@(12,17))
    Polygon $b $C.ice @(@(16,14),@(19,17),@(16,20),@(13,17));Px $b 16 17 $C.cyan
    if($level-ge1){HexRing $b $C.cyan 16 17 6 7 3;Polyline $b $C.armor @(@(10,17),@(13,12),@(16,10),@(19,12),@(22,17)) 2}
    if($level-ge2){
        HexRing $b $C.ice 16 17 9 11 1
        foreach($x in 12,16,20){Line $b $C.cobalt $x 10 $x 24}
        foreach($y in 13,17,21){Line $b $C.cyan 10 $y 22 $y}
    }
    if($level-ge3){
        Polygon $b $C.deep @(@(7,10),@(3,13),@(3,21),@(8,24),@(10,20),@(10,14));Polygon $b $C.armor @(@(25,10),@(29,13),@(29,21),@(24,24),@(22,20),@(22,14))
        Line $b $C.ice 8 12 8 22 2;Line $b $C.cyan 24 12 24 22 2
        Polygon $b $C.purple @(@(2,15),@(5,17),@(2,19));Polygon $b $C.violet @(@(30,15),@(27,17),@(30,19))
    }
    if($level-ge4){
        # Steam curls outside the sealed lattice; heat never enters the core.
        Polyline $b $C.pale @(@(7,10),@(5,7),@(7,4),@(5,2)) 2
        Polyline $b $C.ice @(@(23,10),@(26,7),@(24,4),@(27,2)) 2
        HexRing $b $C.cobalt 16 17 12 13 1
    }
}

function Evolve($b,[int]$level,[int]$max,[int]$seed){
    if($level-le0){return}
    # Long trees get their own readable construction sequence.  Every step adds a
    # complete rib/plate/arc rather than a few particles, so 32px adjacent levels
    # remain distinguishable even when viewed at native UI scale.
    if($max-eq10){
        foreach($s in 1..$level){switch($s){
            1 {Polygon $b $C.deep @(@(14,18),@(10,8),@(3,5),@(5,15),@(2,22),@(11,21));Polyline $b $C.cobalt @(@(13,18),@(9,9),@(3,5)) 2}
            2 {Polygon $b $C.deep @(@(18,18),@(22,8),@(29,5),@(27,15),@(30,22),@(21,21));Polyline $b $C.cyan @(@(19,18),@(23,9),@(29,5)) 2}
            3 {Polygon $b $C.deep @(@(13,20),@(4,21),@(3,29),@(14,28));Polygon $b $C.armor @(@(12,22),@(6,23),@(6,27),@(14,26));Rect $b $C.gold 10 25 4 2}
            4 {Polygon $b $C.deep @(@(19,20),@(28,21),@(29,29),@(18,28));Polygon $b $C.cobalt @(@(20,22),@(26,23),@(26,27),@(18,26));Rect $b $C.gold 18 25 4 2}
            5 {Polygon $b $C.deep @(@(3,15),@(2,7),@(7,2),@(12,5),@(8,10),@(8,16));Polyline $b $C.cyan @(@(3,14),@(4,8),@(8,4)) 2}
            6 {Polygon $b $C.deep @(@(29,15),@(30,7),@(25,2),@(20,5),@(24,10),@(24,16));Polyline $b $C.cobalt @(@(29,14),@(28,8),@(24,4)) 2}
            7 {Polyline $b $C.deep @(@(8,27),@(3,23),@(2,16),@(4,10)) 4;Polyline $b $C.cyan @(@(7,27),@(4,22),@(4,15),@(6,10)) 2}
            8 {Polyline $b $C.deep @(@(24,27),@(29,23),@(30,16),@(28,10)) 4;Polyline $b $C.cobalt @(@(25,27),@(28,22),@(28,15),@(26,10)) 2}
            9 {Ring $b $C.cyan 16 16 13 2}
            10 {Polyline $b $C.magenta @(@(3,25),@(7,29),@(14,27),@(20,30),@(28,25)) 3}
        }}
        return
    }
    if($max-eq7){
        foreach($s in 1..$level){switch($s){
            1 {Polygon $b $C.deep @(@(14,17),@(8,8),@(3,8),@(6,16),@(3,23),@(12,21));Polyline $b $C.cobalt @(@(13,18),@(8,10),@(3,8)) 2}
            2 {Polygon $b $C.deep @(@(18,17),@(24,8),@(29,8),@(26,16),@(29,23),@(20,21));Polyline $b $C.cyan @(@(19,18),@(24,10),@(29,8)) 2}
            3 {Polygon $b $C.deep @(@(10,21),@(16,29),@(22,21),@(20,28),@(16,31),@(12,28));Polyline $b $C.cobalt @(@(11,22),@(16,28),@(21,22)) 2;Rect $b $C.gold 14 27 4 2}
            4 {Polygon $b $C.deep @(@(11,9),@(10,3),@(15,7),@(16,1),@(18,8),@(23,3),@(21,10));Polyline $b $C.cyan @(@(11,8),@(15,5),@(16,2),@(18,7),@(22,4)) 2}
            5 {Polyline $b $C.deep @(@(8,27),@(3,23),@(2,16),@(5,8)) 4;Polyline $b $C.cyan @(@(7,27),@(4,22),@(4,15),@(6,9)) 2}
            6 {Polyline $b $C.deep @(@(24,27),@(29,23),@(30,16),@(27,8)) 4;Polyline $b $C.cobalt @(@(25,27),@(28,22),@(28,15),@(26,9)) 2}
            7 {Ring $b $C.cyan 16 16 13 2;Shard $b 6 7 4 -1 $C.ice;Shard $b 26 7 4 1 $C.cyan}
        }}
        return
    }
    $steps=if($max-eq1){1..4}else{1..$level}
    $variant=$seed%4
    foreach($s in $steps){switch($s){
        1 {
            switch($variant){
                0 {Polyline $b $C.deep @(@(3,25),@(4,17),@(9,11)) 4;Polyline $b $C.cyan @(@(4,24),@(6,17),@(10,12)) 2}
                1 {Polygon $b $C.deep @(@(3,20),@(8,14),@(12,17),@(9,25),@(4,27));Polygon $b $C.cobalt @(@(5,20),@(8,17),@(10,18),@(8,23),@(5,24))}
                2 {Polyline $b $C.deep @(@(4,14),@(4,7),@(11,3)) 4;Polyline $b $C.cyan @(@(5,13),@(6,8),@(12,4)) 2}
                3 {Polygon $b $C.deep @(@(3,7),@(10,4),@(14,9),@(10,14),@(3,12));Polygon $b $C.armor @(@(5,8),@(9,6),@(12,9),@(9,12),@(5,11))}
            }
        }
        2 {
            switch($variant){
                0 {Polygon $b $C.deep @(@(20,5),@(28,4),@(29,12),@(24,16),@(20,12));Polygon $b $C.cobalt @(@(22,7),@(26,6),@(27,11),@(24,14),@(22,11))}
                1 {Polyline $b $C.deep @(@(20,4),@(27,7),@(29,15)) 4;Polyline $b $C.cyan @(@(21,5),@(26,8),@(27,15)) 2}
                2 {Polygon $b $C.deep @(@(22,13),@(29,15),@(28,24),@(23,27),@(20,21));Polygon $b $C.armor @(@(23,15),@(27,17),@(26,22),@(23,24),@(22,20))}
                3 {Polyline $b $C.deep @(@(29,8),@(28,17),@(23,24)) 4;Polyline $b $C.cyan @(@(27,9),@(26,17),@(22,23)) 2}
            }
        }
        3 {
            switch($variant){
                0 {Polyline $b $C.deep @(@(4,27),@(11,29),@(20,28),@(28,23)) 4;Polyline $b $C.cobalt @(@(5,26),@(12,27),@(20,26),@(27,22)) 2}
                1 {Polyline $b $C.deep @(@(4,7),@(11,3),@(20,4),@(28,9)) 4;Polyline $b $C.cyan @(@(5,8),@(12,5),@(20,6),@(27,10)) 2}
                2 {Polyline $b $C.deep @(@(4,26),@(9,21),@(22,9),@(28,5)) 4;Polyline $b $C.cobalt @(@(5,27),@(10,23),@(23,11),@(28,7)) 2}
                3 {Polyline $b $C.deep @(@(4,5),@(9,10),@(22,23),@(28,27)) 4;Polyline $b $C.cyan @(@(5,4),@(10,8),@(23,21),@(28,25)) 2}
            }
        }
        4 {
            if($variant%2-eq0){
                Shard $b 7 8 5 -1 $C.ice;Shard $b 25 23 5 1 $C.cyan
                Rect $b $C.gold 8 25 4 2
            }else{
                Shard $b 25 8 5 1 $C.ice;Shard $b 7 23 5 -1 $C.cobalt
                Rect $b $C.gold 20 25 4 2
            }
        }
    }}
}

function Semantic($b,[string]$id,[int]$level){
    $tone=if($level%2-eq0){$C.cobalt}else{$C.blue}
    switch($id){
        'entropy_order_missile'{Polygon $b $C.deep @(@(4,27),@(8,20),@(22,6),@(28,3),@(24,11),@(10,26));Line $b $tone 7 24 24 7 4;Line $b $C.cyan 8 23 24 7 2;Line $b $C.ice 11 22 25 8;Core $b 15 16 4;Ring $b $C.cyan 15 16 7 1;Line $b $C.ice 15 8 15 11;Line $b $C.ice 20 16 23 16;Shard $b 6 17 4 -1 $C.cyan;Shard $b 24 20 4 1 $C.cyan}
        'entropy_reverse_scale'{Scale $b;Polyline $b $C.ice @(@(7,24),@(4,19),@(5,11),@(10,5),@(19,3),@(27,8)) 2;Polygon $b $C.cyan @(@(25,5),@(29,8),@(25,10));Polyline $b $C.steel @(@(8,26),@(5,26),@(5,20),@(9,20));Polyline $b $C.cobalt @(@(23,5),@(28,5),@(28,11),@(25,11))}
        'entropy_exile_breath'{Head $b 2 16 1;Polygon $b $C.pale @(@(18,14),@(23,10),@(29,12),@(24,16),@(30,19),@(22,19));Polyline $b $C.white @(@(17,14),@(22,10),@(29,11)) 2;Polyline $b $C.cyan @(@(17,17),@(23,14),@(30,16)) 2;Polyline $b $C.steel @(@(17,20),@(23,18),@(29,21)) 2}
        'natural_entropy_change'{Core $b 16 16 4;Polyline $b $C.cyan @(@(4,17),@(7,9),@(13,6),@(20,8),@(26,4)) 2;Polyline $b $C.magenta @(@(28,17),@(25,24),@(19,27),@(12,24),@(5,28)) 2;Head $b 4 11 1}
        'entropy_balance_law'{Scale $b 16 17;Polygon $b $C.cyan @(@(3,9),@(9,9),@(7,16));Polygon $b $C.magenta @(@(23,9),@(29,9),@(25,16));Polyline $b $C.ice @(@(5,8),@(10,13),@(16,10),@(22,13),@(27,8)) 2}
        'entropy_ice_magic'{Core $b 16 17 5;Polygon $b $C.deep @(@(10,25),@(12,9),@(16,5),@(20,9),@(22,25),@(16,28));Polyline $b $C.cyan @(@(11,24),@(13,10),@(16,7),@(19,10),@(21,24));Crown $b 16 9}
        'entropy_ice_core'{
            # Paired wing ribs and breastbone cradle a fractured entropy core.
            Polygon $b $C.deep @(@(5,25),@(8,12),@(14,5),@(16,11),@(12,24))
            Polygon $b $C.deep @(@(27,25),@(24,12),@(18,5),@(16,11),@(20,24))
            Polygon $b $C.armor @(@(8,23),@(10,13),@(15,7),@(14,18),@(12,25))
            Polygon $b $C.cobalt @(@(24,23),@(22,13),@(17,7),@(18,18),@(20,25))
            Polyline $b $C.cyan @(@(7,24),@(11,19),@(16,27),@(21,19),@(25,24)) 2
            Polygon $b $C.gold @(@(15,8),@(17,8),@(18,21),@(16,27),@(14,21))
            Core $b 16 17 5
            Polyline $b $C.void @(@(17,12),@(14,16),@(18,19),@(15,23)) 2
            Polyline $b $C.magenta @(@(17,12),@(15,16),@(18,19),@(16,22))
            Crown $b 16 8
        }
        'entropy_to_order'{Core $b 16 16 4;Ring $b $tone 16 16 9 2;foreach($q in @(@(16,4),@(28,16),@(16,28),@(4,16))){Polygon $b $C.cyan @(@($q[0],($q[1]-3)),@(($q[0]+3),$q[1]),@($q[0],($q[1]+3)),@(($q[0]-3),$q[1]))}}
        'entropy_ice_claw_and_teeth'{Claw $b 10 18 1;Claw $b 19 22 -1;Polygon $b $C.deep @(@(19,5),@(27,7),@(23,22),@(19,18));Polygon $b $C.ice @(@(21,8),@(25,8),@(22,19),@(20,17));Head $b 5 11 1}
        'entropy_ice_wings'{Wing $b 16 18 -1 2;Wing $b 16 18 1 2;Head $b 9 14 1;Core $b 16 22 3}
        'entropy_ice_spin'{Ring $b $C.deep 16 16 12 4;Polyline $b $tone @(@(4,17),@(7,9),@(14,5),@(22,8),@(28,15),@(24,24),@(16,28),@(8,24)) 3;Head $b 15 9 1;Px $b 5 18 $C.cyan}
        'entropy_ice_avatar'{DrawAvatar $b $level}
        'entropy_ice_timeline'{Core $b 7 24 3;Polyline $b $C.steel @(@(3,20),@(6,15),@(12,13),@(17,14),@(21,12)) 3;Polyline $b $C.cobalt @(@(5,17),@(9,11),@(15,9),@(21,11),@(26,7)) 3;Polyline $b $C.cyan @(@(8,14),@(13,7),@(20,5),@(25,7),@(29,4)) 2;foreach($q in @(@(13,13),@(20,9),@(26,6))){Rect $b $C.ice $q[0] $q[1] 4 2};Tail $b $C.cobalt 26}
        'entropy_ice_area'{Core $b 16 16 3;Ring $b $tone 16 16 10 2;Ring $b $C.cyan 9 16 5 1;Polygon $b $C.cyan @(@(3,16),@(8,12),@(8,20));Polygon $b $C.magenta @(@(23,11),@(29,16),@(23,21),@(25,16));Polyline $b $C.violet @(@(23,11),@(23,21),@(29,16),@(23,11)) 2;Tail $b $C.cyan 26}
        'entropy_ice_storm'{Head $b 3 15 1;Ring $b $C.cobalt 18 16 10 2;Ring $b $C.cyan 18 16 6 1;Shard $b 7 8 5 -1 $C.cyan;Shard $b 23 9 5 1 $C.cyan;Shard $b 12 23 4 -1 $C.ice;Shard $b 26 24 4 1 $C.violet;Core $b 18 16 3}
        'entropy_rift_leap'{Polygon $b $C.purple @(@(5,4),@(11,3),@(9,13),@(12,18),@(8,29),@(3,26),@(6,17));Polygon $b $C.cyan @(@(23,3),@(29,7),@(25,15),@(29,23),@(23,29),@(20,18));Ring $b $C.violet 8 16 6 2;Ring $b $C.ice 25 16 6 2;Head $b 7 17 1;Polyline $b $C.cyan @(@(11,22),@(16,18),@(22,13),@(28,10)) 2}
        'entropy_ice_condensation'{Polygon $b $C.cyan @(@(10,3),@(14,8),@(12,25),@(9,30),@(6,24),@(7,8));Line $b $C.ice 10 5 10 27;Polygon $b $C.purple @(@(23,8),@(29,15),@(25,24),@(20,27),@(16,21),@(17,13));Polygon $b $C.magenta @(@(22,12),@(26,16),@(23,22),@(19,20));Head $b 2 17 1}
        'entropy_ice_revival'{DrawRevival $b $level}
        'entropy_ice_power'{DrawPower $b $level}
        'entropy_ice_tenacity'{DrawTenacity $b $level}
        'magic_resistance'{DrawMagicResistance $b $level}
        'low_entropy_resistance'{DrawLowEntropyResistance $b $level}
        'entropy_chaos_breath'{Head $b 3 16 1;Polygon $b $C.purple @(@(17,13),@(22,7),@(21,13),@(29,10),@(25,17),@(30,22),@(21,20));Line $b $C.magenta 17 16 28 17 4;Shard $b 24 25 5 1 $C.cyan;Shard $b 22 10 4 -1 $C.violet}
        default{throw "Unknown ability $id"}
    }
}

function Ability([string]$id,[int]$level,[int]$max,[int]$seed){
    $b=Canvas 32 32;Frame $b;Semantic $b $id $level
    $customProgression=@('entropy_ice_avatar','entropy_ice_revival','entropy_ice_power','entropy_ice_tenacity','magic_resistance','low_entropy_resistance')
    if($customProgression -notcontains $id){
        Evolve $b $level $max $seed
        # Each learned transition changes a broad armor band as well as adding a structural unit.
        if($level-gt0){$tone=if($level%2){$C.cobalt}else{$C.blue};Line $b $tone 6 (26-($seed%3)) 25 (26-($seed%3)) 2;for($i=0;$i-lt(1+$level%4);$i++){Px $b (7+$i*5) (25-($seed%2)) $C.cyan}}
    }
    if($level-eq0){Gray $b};$b
}

function MiniCore($b,[int]$x=9,[int]$y=9){Polygon $b $C.deep @(@($x,($y-5)),@(($x+5),$y),@($x,($y+5)),@(($x-5),$y));Polygon $b $C.cyan @(@($x,($y-4)),@(($x+4),$y),@($x,($y+4)),@(($x-4),$y));Polygon $b $C.magenta @(@($x,($y-2)),@(($x+2),$y),@($x,($y+2)),@(($x-2),$y));Px $b $x ($y-2) $C.white}
function MiniIceCone($b,[int]$x,[int]$y,[int]$dx,[int]$dy,[Drawing.Color]$tone){
    # Six-corner silhouette with a bright longitudinal facet.  Unit direction
    # vectors keep the cone legible on the native 18px effect canvas.
    $px=-$dy;$py=$dx
    Polygon $b $C.deep @(
        @(($x+2*$dx),($y+2*$dy)),@(($x+$px),($y+$py)),
        @(($x-$dx+$px),($y-$dy+$py)),@(($x-2*$dx),($y-2*$dy)),
        @(($x-$dx-$px),($y-$dy-$py)),@(($x-$px),($y-$py))
    )
    Line $b $tone ($x-2*$dx) ($y-2*$dy) ($x+2*$dx) ($y+2*$dy)
    Px $b ($x+2*$dx) ($y+2*$dy) $C.ice
}
function MiniTimeProfile($b,[int]$x,[int]$y,[Drawing.Color]$tone){
    # Five-pixel-high long-muzzled Western dragon echo.
    Polygon $b $C.deep @(
        @($x,($y+4)),@(($x+1),($y+1)),@(($x+4),$y),@(($x+6),($y+1)),
        @(($x+11),($y+1)),@(($x+11),($y+4)),@(($x+7),($y+4)),
        @(($x+5),($y+5)),@(($x+1),($y+5))
    )
    Polygon $b $tone @(
        @(($x+2),($y+3)),@(($x+2),($y+2)),@(($x+4),($y+1)),
        @(($x+6),($y+2)),@(($x+10),($y+2)),@(($x+10),($y+3)),
        @(($x+6),($y+3)),@(($x+4),($y+4)),@(($x+2),($y+4))
    )
    Px $b ($x+6) ($y+2) $C.ice;Px $b ($x+9) ($y+3) $C.midnight
}
function Effect([string]$id){
    $b=Canvas 18 18
    switch($id){
        'entropy_ice_scale'{Polygon $b $C.deep @(@(9,1),@(15,6),@(13,14),@(9,17),@(5,14),@(3,6));Polygon $b $C.cobalt @(@(9,3),@(13,7),@(11,13),@(9,15),@(7,13),@(5,7));Polyline $b $C.cyan @(@(5,8),@(9,12),@(13,8)) 2;Px $b 9 8 $C.magenta}
        'entropy_ice_avatar_effect'{MiniCore $b 9 10;Polygon $b $C.armor @(@(1,15),@(3,4),@(9,1),@(15,4),@(17,15),@(13,13),@(9,17),@(5,13));Line $b $C.cyan 3 5 9 2;Line $b $C.cyan 15 5 9 2}
        'timeline_effect'{
            # Three separated side-profile echoes occupy mismatched time slices.
            # A visible left-hand trunk forks before it reaches those futures.
            Polyline $b $C.ice @(@(1,17),@(3,12),@(3,7),@(6,3)) 2
            Polyline $b $C.cyan @(@(3,7),@(6,8),@(8,8))
            Polyline $b $C.violet @(@(3,12),@(6,10),@(8,10)) 2
            Px $b 4 10 $C.magenta;Px $b 5 9 $C.magenta
            MiniTimeProfile $b 6 0 $C.cyan
            MiniTimeProfile $b 6 6 $C.cobalt
            MiniTimeProfile $b 6 12 $C.steel
        }
        'entropy_ice_storm_effect'{
            # Outer and inner orbital rails carry a readable array of slender,
            # faceted ice cones rather than one amorphous storm blob.
            Polyline $b $C.cobalt @(@(1,9),@(3,4),@(9,2),@(15,4),@(17,9),@(15,14),@(9,16),@(3,14),@(1,9)) 2
            Polyline $b $C.cyan @(@(4,9),@(6,6),@(9,5),@(12,6),@(14,9),@(12,12),@(9,13),@(6,12),@(4,9))
            MiniIceCone $b 9 3 1 0 $C.ice
            MiniIceCone $b 15 7 0 1 $C.cyan
            MiniIceCone $b 10 15 -1 0 $C.ice
            MiniIceCone $b 3 11 0 -1 $C.cyan
            MiniIceCone $b 7 7 1 1 $C.ice
            MiniIceCone $b 11 11 -1 -1 $C.cyan
            Px $b 9 9 $C.magenta
        }
        'entropy_reduction_area_effect'{
            # Closed spherical lattice: every cardinal arrow points inward.
            Ring $b $C.cyan 9 9 7 1;Ring $b $C.cobalt 9 9 5 1
            Polyline $b $C.ice @(@(9,2),@(6,5),@(5,9),@(6,13),@(9,16));Polyline $b $C.steel @(@(9,2),@(12,5),@(13,9),@(12,13),@(9,16))
            Line $b $C.cobalt 2 9 16 9;Line $b $C.cyan 9 2 9 16
            Polygon $b $C.ice @(@(4,9),@(7,7),@(7,11));Polygon $b $C.ice @(@(14,9),@(11,7),@(11,11))
            Polygon $b $C.cyan @(@(9,4),@(7,7),@(11,7));Polygon $b $C.cyan @(@(9,14),@(7,11),@(11,11))
            MiniCore $b 9 9
        }
        'entropy_increase_area_effect'{
            # Projected regular-icosahedron cage with energy escaping at the
            # four principal vertices; deliberately angular, open and outward.
            Polyline $b $C.purple @(@(9,1),@(15,4),@(17,10),@(13,16),@(5,16),@(1,10),@(3,4),@(9,1)) 2
            Polyline $b $C.violet @(@(3,4),@(13,16),@(15,4),@(5,16),@(3,4))
            Polyline $b $C.magenta @(@(1,10),@(9,6),@(17,10),@(9,13),@(1,10))
            Line $b $C.cyan 9 1 9 16;Px $b 9 9 $C.white
            Polygon $b $C.magenta @(@(9,3),@(7,0),@(11,0));Polygon $b $C.magenta @(@(9,14),@(7,18),@(11,18))
            Polygon $b $C.violet @(@(3,10),@(0,8),@(0,12));Polygon $b $C.violet @(@(15,10),@(18,8),@(18,12))
        }
        'time_stop'{Ring $b $C.cobalt 9 9 7 2;Line $b $C.ice 9 2 9 16 2;Line $b $C.cyan 2 9 16 9 2;Px $b 9 9 $C.magenta;Line $b $C.armor 4 4 2 1;Line $b $C.armor 14 4 16 1}
        'time_slow'{MiniCore $b 11 9;Polyline $b $C.cobalt @(@(15,3),@(9,2),@(3,6),@(2,12),@(6,16)) 2;Polyline $b $C.cyan @(@(8,4),@(4,7),@(3,11));Polygon $b $C.armor @(@(2,13),@(5,16),@(1,16))}
        'time_acceleration'{MiniCore $b 7 9;Polygon $b $C.cyan @(@(10,4),@(16,9),@(10,14));Polygon $b $C.magenta @(@(13,3),@(18,9),@(13,15));Px $b 16 9 $C.white;Line $b $C.armor 3 3 1 1}
        'entropy_ice'{Polygon $b $C.deep @(@(2,14),@(5,8),@(12,2),@(16,3),@(12,9),@(6,16));Polygon $b $C.cobalt @(@(4,14),@(6,8),@(12,3),@(14,4),@(10,10),@(6,15));Line $b $C.cyan 5 13 12 6 2;Line $b $C.ice 7 13 14 6;Polygon $b $C.magenta @(@(8,9),@(10,7),@(12,9),@(9,12),@(7,11));Polygon $b $C.cyan @(@(1,6),@(5,3),@(4,8));Polygon $b $C.cobalt @(@(13,13),@(18,10),@(16,15));Px $b 2 15 $C.white;Polyline $b $C.armor @(@(1,4),@(2,1),@(5,0))}
        default{throw "Unknown effect $id"}
    };$b
}

function Mana([string]$state){
    $b=Canvas 9 9;Polygon $b $C.deep @(@(4,0),@(7,2),@(8,6),@(4,8),@(0,6),@(1,2));Polygon $b $(if($state-eq'empty'){$C.steel}elseif($state-eq'reserved'){$C.violet}elseif($state-eq'recovery'){$C.blue}else{$C.cyan}) @(@(4,1),@(7,4),@(4,7),@(1,4));Px $b 4 4 $(if($state-eq'empty'){$C.border}else{$C.magenta});Line $b $C.armor 2 2 1 0;Line $b $C.armor 6 2 7 0;if($state-eq'full'){Px $b 4 2 $C.white};if($state-eq'recovery'){Px $b 7 2 $C.ice};$b
}
function GrowthCrystal([string]$state){$b=Canvas 8 16;Polygon $b $C.deep @(@(4,0),@(7,5),@(6,13),@(4,15),@(2,13),@(1,5));Polygon $b $(if($state-eq'full'){$C.cyan}else{$C.steel}) @(@(4,2),@(6,6),@(5,12),@(4,14),@(3,12),@(2,6));Line $b $(if($state-eq'full'){$C.ice}else{$C.mist}) 4 2 5 11;Px $b 3 8 $(if($state-eq'full'){$C.magenta}else{$C.border});$b}
function GrowthArrow([string]$dir,[string]$state){
    $b=Canvas 12 16;$s=if($dir-eq'right'){1}else{-1};$cx=if($dir-eq'right'){5}else{6};$p={param($d)$cx+$s*$d};Polygon $b $C.deep @(@((&$p -4),5),@((&$p 1),5),@((&$p 1),1),@((&$p 6),8),@((&$p 1),15),@((&$p 1),11),@((&$p -4),11));Polygon $b $(if($state-eq'hover'){$C.cobalt}else{$C.armor}) @(@((&$p -3),7),@((&$p 2),7),@((&$p 2),4),@((&$p 5),8),@((&$p 2),12),@((&$p 2),9),@((&$p -3),9));Line $b $(if($state-eq'hover'){$C.cyan}else{$C.steel}) (&$p -2) 7 (&$p 4) 8;Px $b (&$p 5) 8 $(if($state-eq'hover'){$C.white}else{$C.pale});$b
}
function Stage([string]$stage,[string]$state){
    $b=Canvas 20 20;$rank=@{newborn=1;young=2;adult=3;ancient=4}[$stage]
    # All stages are the same side-facing Western dragon lineage.  Age increases
    # crest, neck and folded-wing mass without turning the head into an emblem.
    if($rank-ge2){
        Polygon $b $C.deep @(@(7,12),@(3,13),@(0,19),@(7,17),@(10,14))
        Polygon $b $C.membrane @(@(6,13),@(3,14),@(2,17),@(7,16),@(9,14))
        Line $b $C.cobalt 8 13 2 18 2
    }
    Polygon $b $C.deep @(@(2,10),@(5,5),@(11,5),@(14,7),@(19,8),@(19,12),@(15,13),@(12,16),@(6,16),@(3,13))
    Polygon $b $C.armor @(@(4,10),@(6,7),@(11,7),@(14,9),@(18,9),@(18,11),@(14,11),@(11,14),@(7,14),@(5,12))
    Rect $b $C.cobalt 7 7 6 3;Line $b $C.cyan 8 7 13 8 2;Px $b 12 8 $C.ice
    Line $b $C.midnight 14 11 18 11;Px $b 17 9 $C.cyan
    Polygon $b $C.gold @(@(5,12),@(10,13),@(9,17),@(6,16))
    Polygon $b $C.cyan @(@(6,6),@(4,(5-$rank)),@(8,6))
    if($rank-ge2){Polygon $b $C.ice @(@(9,6),@(9,(3-$rank)),@(12,6))}
    if($rank-ge3){Polygon $b $C.cobalt @(@(4,7),@(1,3),@(6,5));Rect $b $C.gold 9 15 4 2}
    if($rank-ge4){Polygon $b $C.cyan @(@(12,6),@(15,1),@(15,7));Line $b $C.ice 1 14 1 18;Px $b 18 12 $C.cyan}
    if($state-eq'main'){Gray $b};$b
}

function BannerHalf(){
    $b=Canvas 49 147
    # Folded bat wing behind the portrait; one wing is enough to establish species.
    Polygon $b $C.deep @(@(17,42),@(7,47),@(0,74),@(11,66),@(3,103),@(16,91),@(12,132),@(29,105),@(31,58))
    Polygon $b $C.membrane @(@(16,48),@(9,51),@(3,69),@(13,62),@(7,92),@(17,82),@(15,116),@(25,101),@(27,60))
    Polyline $b $C.cobalt @(@(17,47),@(8,50),@(1,74)) 3
    Polyline $b $C.cyan @(@(18,53),@(13,64),@(7,92)) 2

    # One large right-facing dragon bust: long muzzle, one cyan eye, short neck.
    Polygon $b $C.deep @(@(10,50),@(13,28),@(20,16),@(30,11),@(37,16),@(40,22),@(48,25),@(48,39),@(41,42),@(36,51),@(33,77),@(29,113),@(20,139),@(8,131),@(11,91))
    Polygon $b $C.armor @(@(14,50),@(16,31),@(22,20),@(30,15),@(35,19),@(37,25),@(47,27),@(47,36),@(39,38),@(33,48),@(29,78),@(26,109),@(19,132),@(12,127),@(15,88))
    Polygon $b $C.cobalt @(@(16,35),@(22,21),@(31,17),@(36,24),@(34,32),@(25,37))
    Polygon $b $C.blue @(@(14,53),@(20,42),@(31,42),@(29,76),@(22,105),@(16,122),@(12,119),@(16,83))
    Line $b $C.cyan 23 25 34 23 3;Px $b 32 23 $C.ice
    Line $b $C.midnight 36 35 47 35 2;Px $b 45 29 $C.cyan

    # Two cyan ice crest clusters and one rear cobalt horn, not a jeweled crown.
    Polygon $b $C.cyan @(@(20,18),@(15,4),@(25,15))
    Polygon $b $C.ice @(@(27,13),@(29,0),@(33,15))
    Polygon $b $C.cobalt @(@(15,28),@(5,17),@(17,21))

    # Gold is anatomy: broad throat/belly plates and wing root, with dark breaks.
    Polygon $b $C.gold @(@(31,42),@(38,40),@(32,62),@(27,78),@(23,73),@(26,55))
    Polygon $b $C.cobalt @(@(22,79),@(28,82),@(24,101),@(18,116),@(14,111),@(18,94))
    Polygon $b $C.rust @(@(14,48),@(20,43),@(21,53),@(16,61))
    Rect $b $C.deep 24 64 5 3;Rect $b $C.deep 19 98 5 3

    # The entropy core is a mechanic accent, the only magenta on the base portrait.
    Core $b 20 87 4
    Polyline $b $C.ice @(@(11,128),@(18,136),@(24,126)) 2
    $b
}
function Banner(){
    $top=BannerHalf;$b=Canvas 49 294
    for($y=0;$y-lt147;$y++){for($x=0;$x-lt49;$x++){$p=$top.GetPixel($x,$y);$b.SetPixel($x,$y,$p);if($p.A-eq0){$b.SetPixel($x,$y+147,$p)}else{$g=[int][Math]::Round(.2126*$p.R+.7152*$p.G+.0722*$p.B);$b.SetPixel($x,$y+147,[Drawing.Color]::FromArgb(255,$g,$g,$g))}}};$top.Dispose();$b
}
function CastBar(){
    $b=Canvas 196 47
    # One reclining right-facing dragon.  The central spell aperture overlays its
    # torso: tail/hindquarters/folded wing remain left, neck/head/front claws right.
    Polyline $b $C.deep @(@(2,30),@(10,22),@(20,20),@(15,29),@(27,35),@(42,34)) 5
    Polyline $b $C.cobalt @(@(3,29),@(11,24),@(18,22),@(17,28),@(28,33),@(44,32)) 2
    Rect $b $C.gold 18 27 6 3

    Polygon $b $C.deep @(@(27,35),@(29,18),@(40,11),@(62,10),@(77,19),@(77,39),@(43,40))
    Polygon $b $C.armor @(@(32,34),@(33,21),@(42,15),@(61,14),@(75,21),@(75,37),@(45,38))
    Polygon $b $C.deep @(@(36,24),@(39,7),@(61,2),@(74,7),@(64,14),@(76,18),@(57,24))
    Polygon $b $C.membrane @(@(40,21),@(43,10),@(59,5),@(69,8),@(60,14),@(70,17),@(55,21))
    Polyline $b $C.cobalt @(@(37,24),@(41,8),@(61,3),@(74,8)) 3
    Polyline $b $C.cyan @(@(43,20),@(55,14),@(69,17)) 2
    Polygon $b $C.gold @(@(31,23),@(39,19),@(45,23),@(40,29),@(32,29))
    Line $b $C.cobalt 39 32 35 39 3;Line $b $C.ice 35 39 30 40;Px $b 34 38 $C.gold

    # Neck emerges on the far edge of the masked torso and sweeps into a long muzzle.
    Polygon $b $C.deep @(@(114,27),@(124,18),@(141,12),@(154,14),@(164,10),@(177,12),@(183,16),@(195,17),@(195,29),@(186,30),@(179,34),@(157,35),@(136,39),@(114,39))
    Polygon $b $C.armor @(@(115,29),@(126,21),@(141,16),@(153,18),@(165,13),@(176,15),@(181,19),@(194,19),@(194,26),@(184,27),@(177,31),@(156,32),@(136,37),@(115,37))
    Rect $b $C.cobalt 145 16 28 7
    Line $b $C.cyan 149 17 160 18 2;Line $b $C.cyan 166 16 177 18 2;Px $b 173 18 $C.ice
    Line $b $C.midnight 179 25 194 24 2;Px $b 190 21 $C.cyan
    Polygon $b $C.cyan @(@(147,15),@(143,5),@(152,13))
    Polygon $b $C.ice @(@(157,13),@(159,2),@(163,14))
    Polygon $b $C.cobalt @(@(137,17),@(129,8),@(143,13))
    Polygon $b $C.gold @(@(128,25),@(145,22),@(154,30),@(147,38),@(126,38),@(119,34))
    Rect $b $C.deep 134 29 7 2;Rect $b $C.rust 147 30 5 4
    Line $b $C.cobalt 145 33 141 39 3;Line $b $C.ice 141 39 136 40;Px $b 140 38 $C.gold
    Line $b $C.cobalt 158 32 162 39 3;Line $b $C.ice 162 39 167 40;Px $b 161 38 $C.gold

    # A two-pixel belly bridge makes this one dragon despite the overlaid aperture.
    Rect $b $C.deep 40 39 118 2;Line $b $C.cobalt 44 39 153 39
    Line $b $C.border 0 45 195 45 2
    # Required center aperture and cast-progress fill strip remain fully clear.
    for($y=3;$y-lt39;$y++){for($x=78;$x-lt114;$x++){Px $b $x $y $C.clear}};for($y=41;$y-lt45;$y++){for($x=2;$x-lt193;$x++){Px $b $x $y $C.clear}};$b
}
function Soul(){
    $b=Canvas 16 16
    # Side-profile soul: folded wing behind, long muzzle to the right, broken core below.
    Polygon $b $C.deep @(@(6,7),@(2,5),@(0,8),@(1,14),@(5,11),@(5,15),@(8,12))
    Polygon $b $C.membrane @(@(5,8),@(2,7),@(2,12),@(5,10))
    Line $b $C.cobalt 5 8 1 13 2
    Polygon $b $C.deep @(@(4,8),@(5,4),@(8,2),@(11,3),@(13,5),@(16,5),@(16,9),@(12,9),@(10,11),@(9,15),@(5,13))
    Polygon $b $C.cobalt @(@(6,8),@(6,5),@(9,3),@(11,4),@(12,6),@(15,6),@(15,8),@(11,8),@(9,10),@(8,13),@(6,12))
    Polygon $b $C.cyan @(@(7,3),@(6,0),@(9,2));Polygon $b $C.ice @(@(10,3),@(11,0),@(12,4))
    Line $b $C.cyan 8 4 12 4 2;Px $b 11 4 $C.ice
    Line $b $C.midnight 12 8 15 8;Px $b 14 6 $C.cyan
    Polygon $b $C.gold @(@(9,8),@(12,8),@(10,12),@(8,11));Px $b 9 12 $C.gold;Px $b 7 10 $C.rust
    Polygon $b $C.cyan @(@(6,10),@(9,12),@(7,15),@(4,13));Px $b 7 12 $C.magenta;Px $b 6 14 $C.white
    $b
}
function FoodGlyph($b,[int]$ox,[int]$idx){
    switch($idx){
        0 {
            # Neutral marker: quiet scale lozenge with no positive/negative cue.
            Polygon $b $C.deep @(@(($ox+4),1),@(($ox+7),4),@(($ox+4),7),@(($ox+1),4))
            Polygon $b $C.steel @(@(($ox+4),2),@(($ox+6),4),@(($ox+4),6),@(($ox+2),4));Px $b ($ox+4) 3 $C.pale
        }
        1 {
            # Minor hint: deliberately smaller than the main prompt in slot 3.
            Rect $b $C.deep ($ox+3) 1 3 5;Rect $b $C.cyan ($ox+4) 2 1 3;Px $b ($ox+4) 7 $C.ice
        }
        2 {
            # Small fragment: three separated pieces, not another meter pip.
            Polygon $b $C.cobalt @(@(($ox+2),2),@(($ox+5),1),@(($ox+4),4));Polygon $b $C.cyan @(@(($ox+5),4),@(($ox+8),3),@(($ox+6),6));Px $b ($ox+3) 7 $C.ice
        }
        3 {
            # Main hint: large four-point crystal flare.
            Polygon $b $C.deep @(@(($ox+4),0),@(($ox+8),4),@(($ox+4),8),@($ox,4))
            Polygon $b $C.cyan @(@(($ox+4),1),@(($ox+7),4),@(($ox+4),7),@(($ox+1),4));Rect $b $C.ice ($ox+3) 3 3 3
        }
        4 {
            # Category I full: angular haunch / protein cut.
            Polygon $b $C.deep @(@(($ox+1),3),@(($ox+3),1),@(($ox+7),2),@(($ox+8),5),@(($ox+6),8),@(($ox+2),7))
            Polygon $b $C.cobalt @(@(($ox+2),3),@(($ox+4),2),@(($ox+6),3),@(($ox+7),5),@(($ox+5),7),@(($ox+3),6));Line $b $C.cyan ($ox+3) 3 ($ox+6) 6;Px $b ($ox+5) 3 $C.ice
        }
        5 {
            # Category I half: the same left-hand cut anchor, physically truncated
            # at its serving edge rather than retaining a full invisible shell.
            Polygon $b $C.deep @(@(($ox+1),3),@(($ox+3),1),@(($ox+5),2),@(($ox+5),6),@(($ox+3),8),@(($ox+1),6))
            Polygon $b $C.cobalt @(@(($ox+2),3),@(($ox+3),2),@(($ox+4),3),@(($ox+4),6),@(($ox+2),6));Line $b $C.cyan ($ox+2) 3 ($ox+4) 5
        }
        6 {
            # Category II full: ice-fish profile.
            Polygon $b $C.deep @(@(($ox+1),4),@(($ox+4),1),@(($ox+7),3),@(($ox+8),1),@(($ox+8),7),@(($ox+7),5),@(($ox+4),7))
            Polygon $b $C.cyan @(@(($ox+2),4),@(($ox+4),2),@(($ox+7),4),@(($ox+4),6));Px $b ($ox+3) 3 $C.ice
        }
        7 {
            # Category II half: head and forward body remain; tail is absent.
            Polygon $b $C.deep @(@(($ox+1),4),@(($ox+4),1),@(($ox+5),3),@(($ox+5),5),@(($ox+4),7))
            Polygon $b $C.cyan @(@(($ox+2),4),@(($ox+4),2),@(($ox+4),6));Px $b ($ox+3) 3 $C.ice
        }
        8 {
            # Category III full: clustered frost berries with leaf crest.
            Rect $b $C.deep ($ox+1) 3 7 4;Rect $b $C.cobalt ($ox+2) 3 3 3;Rect $b $C.blue ($ox+5) 4 2 3
            Polygon $b $C.cyan @(@(($ox+4),3),@(($ox+5),0),@(($ox+7),1));Px $b ($ox+3) 4 $C.ice;Px $b ($ox+6) 5 $C.ice
        }
        9 {
            # Category III half: one berry and the common leaf anchor remain.
            Rect $b $C.deep ($ox+1) 3 4 4;Rect $b $C.cobalt ($ox+2) 3 3 3
            Polygon $b $C.cyan @(@(($ox+4),3),@(($ox+5),0),@(($ox+6),1));Px $b ($ox+3) 4 $C.ice
        }
        10 {
            # Category IV full: mineral/bone shard with a complete cyan core.
            Polygon $b $C.deep @(@(($ox+1),6),@(($ox+3),2),@(($ox+7),1),@(($ox+8),4),@(($ox+5),7),@(($ox+2),8))
            Polygon $b $C.armor @(@(($ox+2),6),@(($ox+4),3),@(($ox+6),2),@(($ox+7),4),@(($ox+4),7));Line $b $C.cyan ($ox+3) 6 ($ox+6) 3 2;Px $b ($ox+6) 2 $C.ice
        }
        11 {
            # Category IV half: lower mineral segment, visibly broken at mid-shaft.
            Polygon $b $C.deep @(@(($ox+1),6),@(($ox+3),3),@(($ox+5),4),@(($ox+5),7),@(($ox+2),8))
            Polygon $b $C.armor @(@(($ox+2),6),@(($ox+3),4),@(($ox+4),5),@(($ox+4),7));Line $b $C.cyan ($ox+2) 7 ($ox+4) 5
        }
        12 {
            # Rejected / incompatible: magenta prohibition cross in an open shell.
            Polyline $b $C.purple @(@(($ox+4),0),@(($ox+8),4),@(($ox+4),8),@($ox,4),@(($ox+4),0))
            Line $b $C.magenta ($ox+2) 2 ($ox+6) 6 2;Line $b $C.magenta ($ox+6) 2 ($ox+2) 6 2
        }
        13 {
            # Accepted / compatible: cyan check in the same open shell.
            Polyline $b $C.cobalt @(@(($ox+4),0),@(($ox+8),4),@(($ox+4),8),@($ox,4),@(($ox+4),0))
            Polyline $b $C.cyan @(@(($ox+1),4),@(($ox+3),7),@(($ox+7),2)) 2;Px $b ($ox+7) 1 $C.ice
        }
        default {throw "Unknown food atlas slot $idx"}
    }
}
function FoodAtlas(){$b=Canvas 256 256;for($i=0;$i-lt14;$i++){FoodGlyph $b ($i*9) $i};$b}
function FoodTooltip(){
    $b=Canvas 27 18;for($row=0;$row-lt2;$row++){for($col=0;$col-lt3;$col++){$x=$col*9;$y=$row*9;if($row-eq0){Polygon $b $C.deep @(@(($x+4),$y),@(($x+8),($y+3)),@(($x+7),($y+7)),@(($x+4),($y+8)),@(($x+1),($y+7)),@($x,($y+3)));Polygon $b $C.cobalt @(@(($x+4),($y+1)),@(($x+7),($y+4)),@(($x+4),($y+7)),@(($x+1),($y+4)));Px $b ($x+4) ($y+4) $C.magenta}else{Polyline $b $C.deep @(@(($x+1),($y+6)),@(($x+3),($y+2)),@(($x+7),($y+1)),@(($x+8),($y+5)),@(($x+5),($y+8))) 2;Polyline $b $C.cyan @(@(($x+2),($y+6)),@(($x+4),($y+3)),@(($x+7),($y+2)));Px $b ($x+6) ($y+6) $C.magenta}}};$b
}
function Corroded(){
    $b=Canvas 32 32;Frame $b;Wing $b 16 18 -1;Wing $b 16 18 1;Core $b 16 17 6;Crown $b 16 8;Polygon $b $C.void @(@(14,7),@(18,11),@(14,15),@(20,18),@(15,25),@(12,20),@(14,16),@(10,13));Polyline $b $C.magenta @(@(14,7),@(18,11),@(14,15),@(20,18),@(15,25)) 2;foreach($q in @(@(24,9),@(27,13),@(25,19),@(28,23))){Polygon $b $C.purple @(@($q[0],($q[1]-2)),@(($q[0]+2),$q[1]),@($q[0],($q[1]+2)),@(($q[0]-2),$q[1]))};$b
}

$abilities=[ordered]@{
    entropy_order_missile=4;entropy_reverse_scale=4;entropy_exile_breath=1;natural_entropy_change=1;entropy_balance_law=1
    entropy_ice_magic=10;entropy_ice_core=7;entropy_to_order=4;entropy_ice_claw_and_teeth=4;entropy_ice_wings=1
    entropy_ice_spin=1;entropy_ice_avatar=4;entropy_ice_timeline=1;entropy_ice_area=4;entropy_ice_storm=1
    entropy_rift_leap=4;entropy_ice_condensation=4;entropy_ice_revival=1;entropy_ice_power=1;entropy_ice_tenacity=1
    magic_resistance=4;low_entropy_resistance=4;entropy_chaos_breath=4
}
$seed=0
foreach($entry in $abilities.GetEnumerator()){for($level=0;$level-le[int]$entry.Value;$level++){Save (Ability $entry.Key $level ([int]$entry.Value) $seed) ("{0}_{1}_level_{2}_32x32.png"-f$entry.Key,$StyleId,$level)};$seed++}
$effects=@('entropy_ice_scale','entropy_ice_avatar_effect','timeline_effect','entropy_ice_storm_effect','entropy_reduction_area_effect','entropy_increase_area_effect','time_stop','time_slow','time_acceleration','entropy_ice')
foreach($id in $effects){Save (Effect $id) ("{0}_{1}_state_visible_18x18.png"-f$id,$StyleId)}
Save (CastBar) ("cast_bar_{0}_state_frame_196x47.png"-f$StyleId)
foreach($s in 'full','reserved','recovery','empty'){Save (Mana $s) ("mana_{0}_state_{1}_9x9.png"-f$StyleId,$s)}
foreach($s in 'empty','full'){Save (GrowthCrystal $s) ("growth_crystal_{0}_state_{1}_8x16.png"-f$StyleId,$s)}
foreach($d in 'left','right'){foreach($s in 'main','hover'){Save (GrowthArrow $d $s) ("growth_arrow_{0}_{1}_{2}_12x16.png"-f$StyleId,$d,$s)}}
foreach($stage in 'newborn','young','adult','ancient'){foreach($s in 'main','hover'){Save (Stage $stage $s) ("stage_icons_{0}_{1}_{2}_20x20.png"-f$StyleId,$stage,$s)}}
Save (Banner) ("altar_banner_{0}_state_sheet_49x294.png"-f$StyleId)
Save (FoodAtlas) ("food_sprites_{0}_state_atlas_256x256.png"-f$StyleId)
Save (FoodTooltip) ("food_tooltip_icons_{0}_state_sheet_27x18.png"-f$StyleId)
Save (Soul) ("entropy_ice_dragon_soul_{0}_state_default_16x16.png"-f$StyleId)
Save (Corroded) ("entropy_corroded_core_{0}_state_concept_32x32.png"-f$StyleId)

$files=@(Get-ChildItem -LiteralPath $Out -File -Filter '*.png')
if($files.Count-ne128){throw "Style A expected 128 PNG, found $($files.Count)"}
$files.Count
