param(
    [string]$OutputDir = "art/ui-review/style_d_heraldic"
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
    gold=Color '#C99A48'; goldLight=Color '#F0C56A'; rust=Color '#806239'
}
$StyleId = 'style_d_heraldic'
$Out = [IO.Path]::GetFullPath((Join-Path (Get-Location) $OutputDir))
[IO.Directory]::CreateDirectory($Out) | Out-Null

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
function RotatePoint([int]$x,[int]$y,[int]$rotation){
    switch($rotation%4){
        0 {return ,@($x,$y)}
        1 {return ,@((31-$y),$x)}
        2 {return ,@((31-$x),(31-$y))}
        3 {return ,@($y,(31-$x))}
    }
}
function RotatedPolygon($b,[Drawing.Color]$c,[array]$p,[int]$rotation){
    $points=@();foreach($q in $p){$points+=,(RotatePoint $q[0] $q[1] $rotation)};Polygon $b $c $points
}
function RotatedPolyline($b,[Drawing.Color]$c,[array]$p,[int]$rotation,[int]$t=1){
    $points=@();foreach($q in $p){$points+=,(RotatePoint $q[0] $q[1] $rotation)};Polyline $b $c $points $t
}
function Ring($b,[Drawing.Color]$c,[int]$cx,[int]$cy,[int]$r,[int]$t=1) {
    $o=$r*$r;$ir=[Math]::Max(0,$r-$t);$inn=$ir*$ir
    for($y=$cy-$r;$y-le$cy+$r;$y++){for($x=$cx-$r;$x-le$cx+$r;$x++){$d=($x-$cx)*($x-$cx)+($y-$cy)*($y-$cy);if($d-le$o-and$d-ge$inn){Px $b $x $y $c}}}
}
function Gray($b){for($y=0;$y-lt$b.Height;$y++){for($x=0;$x-lt$b.Width;$x++){$p=$b.GetPixel($x,$y);if($p.A-eq0){continue};$v=[int][Math]::Round(.2126*$p.R+.7152*$p.G+.0722*$p.B);$b.SetPixel($x,$y,[Drawing.Color]::FromArgb(255,$v,$v,$v))}}}
function Save($b,[string]$name){$b.Save((Join-Path $Out $name),[Drawing.Imaging.ImageFormat]::Png);$b.Dispose()}

function Frame($b){
    Rect $b $C.void 0 0 32 32;Rect $b $C.deep 0 0 32 2;Rect $b $C.deep 0 30 32 2;Rect $b $C.deep 0 0 2 32;Rect $b $C.deep 30 0 2 32;Rect $b $C.midnight 2 2 28 28
    # A pointed architectural field, not a gem-cut frame.
    Polygon $b $C.navy @(@(2,2),@(16,2),@(12,5),@(5,5),@(5,13),@(2,16))
    Polygon $b $C.navy @(@(30,30),@(16,30),@(20,27),@(27,27),@(27,19),@(30,16))
    Polyline $b $C.border @(@(4,26),@(4,28),@(13,28),@(16,30),@(19,28),@(28,28),@(28,25))
    Px $b 16 2 $C.cyan;Px $b 16 29 $C.violet
}
function Core($b,[int]$cx=16,[int]$cy=16,[int]$r=5) {
    # Blocky throat/sternum plates and paired wing ribs hold one fractured core.
    Polygon $b $C.deep @(@($cx,($cy-$r-3)),@(($cx+3),($cy-$r)),@(($cx+4),($cy+$r)),@($cx,($cy+$r+3)),@(($cx-4),($cy+$r)),@(($cx-3),($cy-$r)))
    Polygon $b $C.armor @(@(($cx-2),($cy-$r)),@(($cx-6),($cy-2)),@(($cx-4),($cy+3)),@(($cx-1),$cy))
    Polygon $b $C.cobalt @(@(($cx+2),($cy-$r)),@(($cx+6),($cy-2)),@(($cx+4),($cy+3)),@(($cx+1),$cy))
    Polyline $b $C.steel @(@(($cx-6),($cy-2)),@(($cx-8),($cy+2)),@(($cx-4),($cy+5)))
    Polyline $b $C.cyan @(@(($cx+6),($cy-2)),@(($cx+8),($cy+2)),@(($cx+4),($cy+5)))
    Rect $b $C.rust ($cx-2) ($cy-$r-1) 4 2;Rect $b $C.gold ($cx-1) ($cy-$r) 3 2
    Px $b ($cx-7) ($cy+2) $C.gold;Px $b ($cx+7) ($cy+2) $C.gold
    Polygon $b $C.purple @(@(($cx-$r),($cy+$r)),@(($cx-3),($cy+1)),@(($cx+$r),($cy-$r)),@(($cx+3),($cy-1)),@(($cx-$r+2),($cy+$r+2)))
    Polygon $b $C.cobalt @(@(($cx-$r+1),($cy+$r)),@(($cx-2),($cy+1)),@(($cx+$r-1),($cy-$r+1)),@(($cx+2),($cy-1)))
    Line $b $C.cyan ($cx-$r+2) ($cy+$r-1) ($cx+$r-2) ($cy-$r+2) 2
    Line $b $C.ice ($cx-1) ($cy+1) ($cx+$r-2) ($cy-$r+2)
    Polygon $b $C.magenta @(@(($cx-2),$cy),@($cx,($cy-2)),@(($cx+3),$cy),@($cx,($cy+3)));Px $b $cx ($cy-2) $C.white
}
function Shard($b,[int]$x,[int]$y,[int]$len,[int]$side=1,[Drawing.Color]$tone=$null){
    if($null-eq$tone){$tone=$C.cyan};Polygon $b $C.deep @(@($x,($y+1)),@(($x+$side*$len),($y-$len)),@(($x+$side*($len-1)),($y+1)),@($x,($y+3)));Line $b $tone $x $y ($x+$side*($len-1)) ($y-$len+1);Px $b ($x+$side*$len) ($y-$len) $C.ice
}
function Wing($b,[int]$cx,[int]$cy,[int]$side,[int]$size=1){
    $p={param($d)$cx+$side*$d};$lift=if($size-gt1){2}else{0}
    # One DS-like folded bat wing: square root, two membrane blocks and real gold wing bones.
    Polygon $b $C.deep @(@((&$p 0),($cy+5)),@((&$p 3),($cy-6-$lift)),@((&$p 12),($cy-10-$lift)),@((&$p 9),($cy-2)),@((&$p 14),($cy+5)),@((&$p 8),($cy+3)),@((&$p 6),($cy+9)),@((&$p 2),($cy+7)))
    Polygon $b $C.armor @(@((&$p 2),($cy+4)),@((&$p 4),($cy-4-$lift)),@((&$p 10),($cy-7-$lift)),@((&$p 7),($cy+1)),@((&$p 12),($cy+4)),@((&$p 6),($cy+3)),@((&$p 5),($cy+7)))
    Polygon $b $C.membrane @(@((&$p 5),($cy-3-$lift)),@((&$p 9),($cy-6-$lift)),@((&$p 7),$cy),@((&$p 11),($cy+3)),@((&$p 6),($cy+2)))
    Rect $b $C.rust (&$p 1) ($cy+2) 2 4;Rect $b $C.gold (&$p 2) ($cy+1) 2 4
    Polyline $b $C.gold @(@((&$p 3),($cy+1)),@((&$p 5),($cy-3-$lift)),@((&$p 9),($cy-6-$lift))) 2
    Polyline $b $C.cobalt @(@((&$p 5),($cy-2-$lift)),@((&$p 7),$cy),@((&$p 11),($cy+3)))
    Px $b (&$p 10) ($cy-7-$lift) $C.cyan
}
function Head($b,[int]$x,[int]$y,[int]$face=1){
    $p={param($d)$x+$face*$d}
    # The one shared species head: long square muzzle, one cyan eye and 2-3 ice-horn clusters.
    Polygon $b $C.deep @(@((&$p 0),($y+4)),@((&$p 2),($y-4)),@((&$p 8),($y-5)),@((&$p 10),($y-2)),@((&$p 17),($y-1)),@((&$p 18),($y+3)),@((&$p 14),($y+5)),@((&$p 7),($y+5)),@((&$p 5),($y+8)),@((&$p 1),($y+7)))
    Polygon $b $C.armor @(@((&$p 3),($y+3)),@((&$p 4),($y-2)),@((&$p 8),($y-3)),@((&$p 10),$y),@((&$p 17),$y),@((&$p 16),($y+3)),@((&$p 8),($y+3)),@((&$p 6),($y+5)),@((&$p 3),($y+5)))
    Rect $b $C.cobalt (&$p 10) ($y+1) 7 2;Line $b $C.ice (&$p 12) ($y+3) (&$p 17) ($y+3)
    Px $b (&$p 8) ($y-1) $C.cyan;Px $b (&$p 9) ($y-1) $C.ice
    # Cyan ice crown, deliberately not a dense ornamental horn fan.
    Polygon $b $C.cyan @(@((&$p 3),($y-3)),@((&$p 1),($y-8)),@((&$p 5),($y-5)))
    Polygon $b $C.ice @(@((&$p 7),($y-4)),@((&$p 7),($y-9)),@((&$p 10),($y-5)))
    Polygon $b $C.blue @(@((&$p 1),($y-2)),@((&$p -2),($y-6)),@((&$p 2),($y-4)))
    # Block throat/chest armor is anatomical gold, never jewellery trim.
    Polygon $b $C.rust @(@((&$p 3),($y+5)),@((&$p 7),($y+4)),@((&$p 7),($y+8)),@((&$p 4),($y+10)),@((&$p 1),($y+7)))
    Rect $b $C.gold (&$p 4) ($y+5) 3 3;Px $b (&$p 5) ($y+8) $C.goldLight
}
function Tail($b,[Drawing.Color]$tone=$null,[int]$y=25){
    if($null-eq$tone){$tone=$C.cobalt}
    # Thick tail grows from the body and curls upward at the left edge.
    Polyline $b $C.deep @(@(27,($y-4)),@(21,($y+1)),@(13,($y+2)),@(6,$y),@(3,($y-5)),@(5,($y-10)),@(9,($y-12))) 5
    Polyline $b $tone @(@(27,($y-4)),@(21,$y),@(13,($y+1)),@(7,($y-1)),@(5,($y-5)),@(6,($y-9)),@(9,($y-11))) 2
    Rect $b $C.rust 18 ($y-1) 3 3;Rect $b $C.gold 19 ($y-1) 2 3
    Polygon $b $C.cyan @(@(8,($y-11)),@(11,($y-14)),@(10,($y-9)))
}
function Crown($b,[int]$cx=16,[int]$y=7){
    Polygon $b $C.deep @(@(($cx-7),($y+5)),@(($cx-5),$y),@(($cx-2),($y+4)),@($cx,($y-4)),@(($cx+2),($y+4)),@(($cx+5),($y-1)),@(($cx+7),($y+5)),@($cx,($y+8)))
    Polygon $b $C.cyan @(@(($cx-6),($y+4)),@(($cx-5),($y-3)),@(($cx-2),($y+3)))
    Polygon $b $C.ice @(@(($cx-1),($y+3)),@($cx,($y-6)),@(($cx+2),($y+3)))
    Polygon $b $C.blue @(@(($cx+3),($y+4)),@(($cx+6),($y-3)),@(($cx+6),($y+5)))
    Rect $b $C.gold ($cx-2) ($y+5) 4 2
}
function Claw($b,[int]$cx,[int]$cy,[int]$side){
    Polygon $b $C.deep @(@(($cx-4),($cy-5)),@(($cx+3),($cy-4)),@(($cx+4),($cy+2)),@(($cx+1),($cy+5)),@(($cx-4),($cy+3)))
    Polygon $b $C.armor @(@(($cx-2),($cy-3)),@(($cx+2),($cy-2)),@(($cx+2),($cy+1)),@($cx,($cy+3)),@(($cx-2),($cy+1)))
    Rect $b $C.rust ($cx-2) ($cy-1) 4 3;Rect $b $C.gold ($cx-1) $cy 3 2
    Polyline $b $C.cyan @(@(($cx+$side),$cy),@(($cx+$side*6),($cy-4)),@(($cx+$side*8),($cy-7)))
    Polyline $b $C.ice @(@(($cx+$side),($cy+2)),@(($cx+$side*7),$cy),@(($cx+$side*9),($cy-2)))
}
function Scale($b,[int]$cx=16,[int]$cy=16){
    # Unique reverse scale: horn-root shoulders, tall rhomboid, inverted-V ridge and forked lower point.
    Polygon $b $C.deep @(@(($cx-12),($cy-8)),@(($cx-6),($cy-9)),@($cx,($cy-14)),@(($cx+6),($cy-9)),@(($cx+12),($cy-8)),@(($cx+8),($cy-2)),@(($cx+7),($cy+5)),@(($cx+3),($cy+10)),@(($cx+2),($cy+14)),@($cx,($cy+10)),@(($cx-2),($cy+14)),@(($cx-3),($cy+10)),@(($cx-7),($cy+5)),@(($cx-8),($cy-2)))
    Polygon $b $C.armor @(@(($cx-9),($cy-7)),@(($cx-5),($cy-7)),@($cx,($cy-11)),@(($cx+5),($cy-7)),@(($cx+9),($cy-7)),@(($cx+6),($cy-1)),@(($cx+5),($cy+4)),@(($cx+1),($cy+9)),@($cx,($cy+7)),@(($cx-1),($cy+9)),@(($cx-5),($cy+4)),@(($cx-6),($cy-1)))
    Polygon $b $C.cobalt @(@($cx,($cy-10)),@(($cx+5),($cy-6)),@(($cx+4),($cy+1)),@($cx,($cy+6)),@(($cx-4),($cy+1)),@(($cx-5),($cy-6)))
    Polygon $b $C.cyan @(@(($cx-8),($cy-7)),@(($cx-5),($cy-12)),@(($cx-1),($cy-11)),@(($cx-5),($cy-6)))
    Polygon $b $C.ice @(@(($cx+8),($cy-7)),@(($cx+5),($cy-12)),@(($cx+1),($cy-11)),@(($cx+5),($cy-6)))
    Polyline $b $C.midnight @(@(($cx-6),($cy-1)),@($cx,($cy+7)),@(($cx+6),($cy-1))) 3
    Line $b $C.cyan ($cx-4) ($cy-6) $cx ($cy-1) 3;Line $b $C.blue $cx ($cy-1) ($cx+4) ($cy-6) 3
    Polygon $b $C.magenta @(@(($cx-2),($cy-3)),@($cx,($cy-5)),@(($cx+2),($cy-3)),@($cx,$cy))
    # Two exposed lower prongs keep the silhouette from reading as a shield or generic gem.
    Polygon $b $C.armor @(@(($cx-4),($cy+3)),@(($cx-1),($cy+5)),@(($cx-2),($cy+13)),@(($cx-6),($cy+10)))
    Polygon $b $C.cobalt @(@(($cx+4),($cy+3)),@(($cx+1),($cy+5)),@(($cx+2),($cy+13)),@(($cx+6),($cy+10)))
    Line $b $C.cyan ($cx-4) ($cy+4) ($cx-2) ($cy+11) 3;Line $b $C.ice ($cx+4) ($cy+4) ($cx+2) ($cy+11) 3
    Px $b $cx ($cy+10) $C.midnight;Px $b $cx ($cy+11) $C.midnight
}

function HexOutline($b,[Drawing.Color]$tone,[int]$cx,[int]$cy,[int]$rx,[int]$ry,[int]$t=1){
    $half=[Math]::Max(1,[int][Math]::Floor($rx/2))
    Polyline $b $tone @(
        @(($cx-$rx),$cy),@(($cx-$half),($cy-$ry)),@(($cx+$half),($cy-$ry)),
        @(($cx+$rx),$cy),@(($cx+$half),($cy+$ry)),@(($cx-$half),($cy+$ry)),@(($cx-$rx),$cy)
    ) $t
}

function ClosedCore($b,[int]$cx=16,[int]$cy=16,[int]$r=4){
    # A sealed six-faced core: blue-white facets meet with no exposed magenta fissure.
    Polygon $b $C.deep @(
        @($cx,($cy-$r-2)),@(($cx+$r+1),($cy-$r)),@(($cx+$r+2),($cy+1)),
        @($cx,($cy+$r+2)),@(($cx-$r-2),($cy+1)),@(($cx-$r-1),($cy-$r))
    )
    Polygon $b $C.cobalt @(
        @($cx,($cy-$r)),@(($cx+$r-1),($cy-$r+1)),@(($cx+$r),$cy),
        @($cx,($cy+$r)),@(($cx-$r),$cy),@(($cx-$r+1),($cy-$r+1))
    )
    Polygon $b $C.blue @(@($cx,($cy-$r)),@(($cx+$r-1),$cy),@($cx,($cy+1)),@(($cx-$r+1),$cy))
    Polyline $b $C.cyan @(@(($cx-$r+1),$cy),@($cx,($cy+1)),@(($cx+$r-1),$cy)) 2
    Line $b $C.ice $cx ($cy-$r+1) $cx ($cy+$r-1) 2
    Px $b $cx ($cy-$r+1) $C.white
}

function AvatarDragonAnchor($b,[bool]$locked=$false){
    # One stable, right-facing Western-dragon profile shared by avatar levels 0-4.
    $outline=if($locked){$C.steel}else{$C.deep}
    $body=if($locked){$C.mist}else{$C.armor}
    $light=if($locked){$C.pale}else{$C.cobalt}
    $glint=if($locked){$C.pale}else{$C.cyan}
    Polyline $b $outline @(@(10,20),@(7,23),@(4,22),@(3,18),@(6,15),@(9,16)) $(if($locked){3}else{5})
    if(-not$locked){Polyline $b $C.cobalt @(@(10,20),@(7,21),@(5,20),@(5,18),@(7,16),@(10,17)) 2}
    Polygon $b $outline @(@(8,18),@(11,14),@(18,13),@(23,15),@(25,20),@(22,24),@(12,25),@(7,22))
    Polygon $b $body @(@(10,18),@(12,16),@(18,15),@(21,16),@(23,20),@(20,22),@(12,23),@(9,21))
    Polygon $b $light @(@(11,18),@(16,16),@(21,17),@(22,20),@(18,21),@(12,21))
    # Short neck and a long square muzzle; eye placement and silhouette never move between ranks.
    Polygon $b $outline @(@(18,17),@(20,10),@(23,7),@(26,9),@(27,11),@(31,11),@(31,15),@(28,17),@(23,16),@(22,20))
    Polygon $b $body @(@(20,17),@(22,11),@(24,9),@(26,11),@(29,12),@(30,13),@(28,15),@(24,14),@(22,18))
    Rect $b $light 26 12 5 2;Line $b $(if($locked){$C.pale}else{$C.ice}) 27 15 30 15
    Px $b 25 11 $glint;if(-not$locked){Px $b 26 11 $C.white}
    Polygon $b $glint @(@(22,10),@(20,5),@(24,9))
    if(-not$locked){Polygon $b $C.ice @(@(25,9),@(26,5),@(27,10))}
    # A dark folded-wing root is part of the anchor; crystalline shoulder armour is a later rank.
    Polygon $b $outline @(@(12,16),@(11,10),@(16,7),@(19,14),@(17,17))
    if($locked){Line $b $C.pale 12 15 16 9}else{Polyline $b $C.armor @(@(13,15),@(13,11),@(16,9),@(17,14)) 2}
}

function LockedSemantic($b,[string]$id){
    # Locked level: preserve one semantic anchor, but with a genuinely smaller structure.
    switch($id){
        'entropy_order_missile'{Polygon $b $C.steel @(@(9,20),@(17,11),@(23,9),@(20,16),@(13,23));Line $b $C.pale 12 20 21 11 2}
        'entropy_reverse_scale'{Polygon $b $C.steel @(@(16,7),@(22,12),@(20,20),@(17,24),@(16,22),@(15,24),@(12,20),@(10,12));Polyline $b $C.pale @(@(11,13),@(16,18),@(21,13)) 2}
        'entropy_exile_breath'{Polygon $b $C.steel @(@(7,18),@(12,14),@(18,16),@(25,14),@(23,18),@(17,19),@(11,21));Line $b $C.pale 18 17 26 17}
        'natural_entropy_change'{Polygon $b $C.steel @(@(16,10),@(21,16),@(16,22),@(11,16));Line $b $C.pale 5 16 12 16;Line $b $C.mist 20 16 27 16}
        'entropy_balance_law'{Ring $b $C.steel 16 16 6 2;Line $b $C.pale 9 16 23 16}
        'entropy_ice_magic'{Polygon $b $C.steel @(@(13,25),@(14,9),@(16,6),@(18,9),@(19,25),@(16,28));Line $b $C.pale 16 8 16 25 2}
        'entropy_ice_core'{Polygon $b $C.steel @(@(16,8),@(21,15),@(18,23),@(16,26),@(14,23),@(11,15));Polyline $b $C.pale @(@(10,12),@(16,17),@(22,12)) 2}
        'entropy_to_order'{Ring $b $C.steel 16 16 6 2;Polygon $b $C.pale @(@(16,7),@(13,12),@(19,12))}
        'entropy_ice_claw_and_teeth'{Polygon $b $C.steel @(@(8,21),@(13,13),@(17,16),@(14,23));Line $b $C.pale 15 21 23 15 2}
        'entropy_ice_wings'{Polygon $b $C.steel @(@(10,24),@(12,9),@(23,5),@(18,15),@(25,20),@(16,19));Line $b $C.pale 13 18 22 7 2}
        'entropy_ice_spin'{Ring $b $C.steel 16 16 8 2;Polygon $b $C.pale @(@(5,16),@(9,12),@(9,19))}
        'entropy_ice_avatar'{AvatarDragonAnchor $b $true}
        'entropy_ice_timeline'{foreach($q in @(@(8,20),@(12,16),@(16,12))){Polygon $b $C.steel @(@($q[0],$q[1]),@(($q[0]+4),($q[1]-2)),@(($q[0]+8),$q[1]),@(($q[0]+3),($q[1]+2)))} }
        'entropy_ice_area'{Ring $b $C.steel 11 16 6 2;Polygon $b $C.mist @(@(22,10),@(27,16),@(22,22),@(18,16))}
        'entropy_ice_storm'{Ring $b $C.steel 16 16 9 2;Shard $b 7 10 4 -1 $C.pale;Shard $b 25 22 4 1 $C.mist}
        'entropy_rift_leap'{Ring $b $C.steel 9 18 5 2;Ring $b $C.mist 23 13 5 2;Line $b $C.pale 12 19 20 14 2}
        'entropy_ice_condensation'{Polygon $b $C.steel @(@(7,8),@(12,6),@(11,22),@(9,27));Polygon $b $C.mist @(@(20,10),@(25,13),@(24,22),@(21,26),@(18,21))}
        'entropy_ice_revival'{ClosedCore $b 16 20 3;Polygon $b $C.steel @(@(16,11),@(20,14),@(18,19),@(16,21),@(14,19),@(12,14));Polyline $b $C.pale @(@(14,14),@(16,12),@(18,14)) 2}
        'entropy_ice_power'{AvatarDragonAnchor $b $true;Polygon $b $C.pale @(@(13,18),@(16,15),@(19,18),@(16,21));Rect $b $C.steel 10 21 4 2}
        'entropy_ice_tenacity'{Polygon $b $C.steel @(@(16,7),@(23,11),@(22,21),@(16,27),@(10,21),@(9,11));Polyline $b $C.pale @(@(11,13),@(16,17),@(21,13),@(16,23),@(11,17),@(21,17)) 2}
        'magic_resistance'{Polygon $b $C.steel @(@(16,11),@(19,14),@(18,19),@(16,22),@(14,19),@(13,14));HexOutline $b $C.pale 16 16 5 4 1;Line $b $C.pale 16 12 16 20}
        'low_entropy_resistance'{ClosedCore $b 16 16 2;HexOutline $b $C.pale 16 16 5 4 1;Polyline $b $C.mist @(@(13,14),@(16,16),@(19,14))}
        'entropy_chaos_breath'{Polygon $b $C.steel @(@(6,19),@(12,14),@(18,16),@(27,11),@(24,18),@(28,23),@(18,20),@(11,22));Line $b $C.mist 18 18 27 16 2}
        default{throw "Unknown locked ability $id"}
    }
}

function Evolve($b,[string]$id,[int]$level,[int]$max,[int]$seed){
    if($level-le0){return}
    if($id-eq'entropy_ice_magic'){
        # Each rank opens one more visible mana channel or capacity plate.
        for($s=1;$s-le$level;$s++){
            $side=if($s%2){-1}else{1};$x=16+$side*(4+[Math]::Floor(($s-1)/2))
            Line $b $(if($s-le4){$C.cobalt}elseif($s-le7){$C.cyan}else{$C.ice}) $x (9+($s%4)) $x 27 3
            Rect $b $C.armor ($x-2) (23-($s%3)) 5 5
            if($s%3-eq0){Rect $b $C.gold ($x-1) (24-($s%3)) 2 2}
            if($s-eq3){Polygon $b $C.deep @(@(3,19),@(8,17),@(12,22),@(10,29),@(3,27));Polygon $b $C.armor @(@(5,20),@(8,19),@(10,22),@(8,27),@(5,26));Line $b $C.cyan 5 20 9 24 3}
            if($s-eq4){Polygon $b $C.armor @(@(22,4),@(29,4),@(29,11),@(26,13),@(22,10));Line $b $C.cyan 23 5 28 10 3}
            if($s-eq7){Polygon $b $C.deep @(@(3,4),@(10,4),@(10,10),@(7,13),@(3,10));Line $b $C.ice 4 5 9 10 3}
            if($s-eq10){Polygon $b $C.deep @(@(10,3),@(16,1),@(22,3),@(21,9),@(16,12),@(11,9));Rect $b $C.armor 12 4 9 5;Rect $b $C.gold 15 5 3 2;Line $b $C.ice 13 4 20 4}
        }
        return
    }
    if($id-eq'entropy_ice_core'){
        # Seven structural tiers: sternum, paired ribs, shell corners and compression crown.
        for($s=1;$s-le$level;$s++){
            switch($s){
                1 {Polyline $b $C.cobalt @(@(7,24),@(11,19),@(13,13)) 3}
                2 {Polyline $b $C.cobalt @(@(25,24),@(21,19),@(19,13)) 3;Polygon $b $C.armor @(@(22,8),@(29,10),@(29,17),@(25,19),@(21,14));Line $b $C.ice 24 10 28 15 3}
                3 {Polygon $b $C.deep @(@(10,22),@(16,18),@(22,22),@(20,28),@(12,28));Rect $b $C.armor 12 22 8 6;Rect $b $C.gold 15 24 3 2;Line $b $C.ice 13 22 19 22}
                4 {Polygon $b $C.cyan @(@(3,14),@(8,6),@(12,15),@(8,19));Polygon $b $C.ice @(@(29,14),@(24,6),@(20,15),@(24,19))}
                5 {Polyline $b $C.armor @(@(5,25),@(4,18),@(7,12)) 3;Polyline $b $C.armor @(@(27,25),@(28,18),@(25,12)) 3}
                6 {Polygon $b $C.deep @(@(10,9),@(13,3),@(19,3),@(22,9),@(19,12),@(13,12));Rect $b $C.armor 12 5 8 6;Rect $b $C.gold 15 6 3 2;Line $b $C.ice 13 5 19 5}
                7 {Ring $b $C.cyan 16 17 12 2;Polygon $b $C.ice @(@(16,3),@(13,8),@(19,8))}
            }
        }
        return
    }
    if($id-eq'entropy_ice_avatar'){
        # The dragon never changes pose: ranks add chest core, wing-root armour, dorsal ridge,
        # then limb braces and tail rings as four unmistakable structural layers.
        for($s=1;$s-le$level;$s++){
            switch($s){
                1 {
                    Polygon $b $C.deep @(@(14,20),@(18,16),@(22,19),@(21,27),@(16,30),@(12,26))
                    Polygon $b $C.armor @(@(15,21),@(18,18),@(20,20),@(19,26),@(16,28),@(14,25))
                    Polygon $b $C.cyan @(@(16,20),@(18,18),@(20,21),@(18,24),@(15,23));Px $b 18 21 $C.magenta
                    Rect $b $C.rust 14 24 7 3;Rect $b $C.gold 16 24 4 3
                }
                2 {
                    Polygon $b $C.deep @(@(13,16),@(8,9),@(10,4),@(17,8),@(20,15),@(17,19))
                    Polygon $b $C.armor @(@(13,15),@(10,9),@(11,6),@(16,9),@(18,15),@(16,17))
                    Polygon $b $C.cobalt @(@(12,13),@(11,8),@(15,10),@(17,15),@(15,16))
                    Polyline $b $C.cyan @(@(10,6),@(13,11),@(17,15)) 2;Line $b $C.ice 12 7 16 10
                    Rect $b $C.rust 12 15 5 3;Rect $b $C.gold 14 15 3 2
                }
                3 {
                    Polyline $b $C.cobalt @(@(8,17),@(11,13),@(16,12),@(21,14),@(24,17)) 3
                    Polygon $b $C.cyan @(@(10,14),@(10,8),@(14,13))
                    Polygon $b $C.ice @(@(14,12),@(16,6),@(18,13))
                    Polygon $b $C.cyan @(@(18,13),@(21,8),@(22,15))
                    Polygon $b $C.blue @(@(21,15),@(25,11),@(24,18))
                }
                4 {
                    foreach($leg in @(@(10,23,-1),@(14,23,1),@(20,22,-1),@(23,21,1))){
                        $x=$leg[0];$y=$leg[1];$side=$leg[2]
                        Line $b $C.deep $x $y ($x+$side) 29 4;Line $b $C.cobalt $x ($y+1) ($x+$side) 28 2
                        Rect $b $C.gold ($x-1) ($y+1) 3 2;Polyline $b $C.ice @(@(($x+$side),29),@(($x+$side*3),28),@(($x+$side*4),29))
                    }
                    Rect $b $C.rust 4 17 3 3;Rect $b $C.gold 5 17 2 3
                    Rect $b $C.rust 6 20 3 3;Rect $b $C.gold 7 20 2 3
                    Polygon $b $C.cyan @(@(3,18),@(1,14),@(5,16));Polygon $b $C.ice @(@(5,22),@(2,25),@(7,24))
                }
            }
        }
        return
    }
    if($id-eq'magic_resistance'){
        # Hexagonal ice-crystal ripples expand one shell per rank, then split into visible fractures.
        for($s=1;$s-le$level;$s++){
            switch($s){
                1 {HexOutline $b $C.cyan 16 16 7 6 2;Polygon $b $C.ice @(@(16,7),@(13,11),@(19,11));Polygon $b $C.cyan @(@(16,25),@(13,21),@(19,21))}
                2 {HexOutline $b $C.cobalt 16 16 11 9 2;Polyline $b $C.ice @(@(5,16),@(9,14),@(9,18),@(5,16)) 2;Polyline $b $C.cyan @(@(27,16),@(23,14),@(23,18),@(27,16)) 2}
                3 {
                    Polyline $b $C.cyan @(@(3,15),@(7,6),@(13,3)) 2;Polyline $b $C.ice @(@(19,3),@(25,6),@(29,15)) 2
                    Shard $b 7 8 4 -1 $C.cyan;Shard $b 25 8 4 1 $C.ice
                    Polyline $b $C.blue @(@(8,23),@(5,27),@(3,25)) 2
                }
                4 {
                    Polyline $b $C.cobalt @(@(29,18),@(25,26),@(19,29)) 3;Polyline $b $C.cyan @(@(13,29),@(7,26),@(3,18)) 3
                    Polyline $b $C.ice @(@(8,6),@(5,3),@(3,7)) 2;Polyline $b $C.cyan @(@(24,25),@(28,29),@(29,24)) 2
                    Shard $b 6 28 4 -1 $C.ice;Shard $b 26 26 4 1 $C.cyan
                }
            }
        }
        return
    }
    if($id-eq'low_entropy_resistance'){
        # A sealed core grows a blue-white crystal lattice before it meets heat and diverts steam.
        for($s=1;$s-le$level;$s++){
            switch($s){
                1 {HexOutline $b $C.cyan 16 16 7 6 2;Line $b $C.ice 9 16 23 16;Line $b $C.cobalt 16 10 16 22 2}
                2 {
                    HexOutline $b $C.ice 16 16 11 10 2
                    Polyline $b $C.cobalt @(@(5,16),@(11,13),@(16,6),@(21,13),@(27,16)) 2
                    Polyline $b $C.cyan @(@(5,16),@(11,19),@(16,26),@(21,19),@(27,16)) 2
                    Line $b $C.blue 11 7 21 25;Line $b $C.cobalt 21 7 11 25
                }
                3 {
                    Polygon $b $C.rust @(@(2,26),@(3,17),@(6,20),@(8,13),@(10,23),@(7,28))
                    Polygon $b $C.gold @(@(4,25),@(4,20),@(6,22),@(8,17),@(8,24),@(6,27))
                    Polyline $b $C.white @(@(9,12),@(7,16),@(10,18),@(7,21),@(10,24)) 2
                    Line $b $C.cyan 11 7 11 26 3
                }
                4 {
                    Polyline $b $C.pale @(@(3,16),@(2,12),@(5,9),@(4,5),@(7,3)) 2
                    Polyline $b $C.white @(@(6,16),@(5,12),@(8,10),@(7,6),@(10,4)) 2
                    Polyline $b $C.cyan @(@(10,4),@(13,2),@(17,3),@(20,2),@(23,5)) 2
                    Polygon $b $C.ice @(@(7,3),@(11,2),@(9,6));Polygon $b $C.cyan @(@(24,5),@(29,7),@(25,10))
                }
            }
        }
        return
    }
    if($id-in @('entropy_ice_revival','entropy_ice_power','entropy_ice_tenacity')){
        # These one-rank passives already encode their complete semantic structure; generic rings obscure it.
        return
    }
    if($max-eq1){
        switch($seed%4){
            0 {Polyline $b $C.cobalt @(@(4,26),@(3,17),@(7,8),@(13,4)) 3;Polygon $b $C.cyan @(@(4,9),@(8,4),@(9,10))}
            1 {Polyline $b $C.cobalt @(@(28,26),@(29,17),@(25,8),@(19,4)) 3;Polygon $b $C.ice @(@(28,9),@(24,4),@(23,10))}
            2 {Wing $b 13 19 -1 1;Rect $b $C.armor 13 23 6 4;Rect $b $C.gold 15 24 3 2}
            3 {Ring $b $C.cobalt 16 16 13 2;Polygon $b $C.cyan @(@(2,16),@(6,12),@(6,20))}
        }
        return
    }
    $rotation=$seed%4
    for($s=1;$s-le$level;$s++){
        switch($s){
            1 {RotatedPolyline $b $C.cobalt @(@(3,14),@(3,7),@(7,3),@(14,3)) $rotation 3;RotatedPolygon $b $C.cyan @(@(4,9),@(8,3),@(10,8)) $rotation}
            2 {RotatedPolyline $b $C.armor @(@(18,3),@(25,3),@(29,7),@(29,14)) $rotation 3;RotatedPolygon $b $C.ice @(@(22,4),@(29,8),@(24,10)) $rotation}
            3 {RotatedPolygon $b $C.deep @(@(3,18),@(9,19),@(14,24),@(11,29),@(4,28)) $rotation;RotatedPolygon $b $C.armor @(@(5,20),@(9,21),@(12,24),@(9,27),@(5,26)) $rotation;RotatedPolygon $b $C.gold @(@(7,22),@(9,22),@(9,24),@(7,24)) $rotation;RotatedPolyline $b $C.cyan @(@(5,20),@(9,21),@(12,24)) $rotation 3}
            4 {RotatedPolygon $b $C.deep @(@(18,27),@(21,20),@(28,18),@(30,23),@(27,29),@(21,30)) $rotation;RotatedPolygon $b $C.armor @(@(21,27),@(23,22),@(27,20),@(28,24),@(26,27),@(23,29)) $rotation;RotatedPolyline $b $C.cyan @(@(22,27),@(24,22),@(28,20)) $rotation 3}
        }
    }
}

function Semantic($b,[string]$id,[int]$level){
    $tone=if($level%2-eq0){$C.cobalt}else{$C.blue}
    switch($id){
        # Active: ordered projectile, inward satellite shards, and a stopped-time cross.
        'entropy_order_missile'{Head $b 1 18 1;Polygon $b $C.deep @(@(17,14),@(23,8),@(29,7),@(27,13),@(21,18));Polygon $b $C.cobalt @(@(18,14),@(23,10),@(27,9),@(25,13),@(21,16));Line $b $C.cyan 19 15 27 9 2;Px $b 24 12 $C.magenta;Polygon $b $C.ice @(@(21,7),@(24,8),@(22,10));Polygon $b $C.cyan @(@(29,15),@(26,15),@(27,12));Line $b $C.white 28 4 28 9;Line $b $C.white 26 6 30 6}
        # The recorded-state scale keeps a unique shoulder-ridged, fork-point silhouette.
        'entropy_reverse_scale'{Scale $b 16 16;Polyline $b $C.ice @(@(7,25),@(4,20),@(5,12),@(11,5),@(20,3),@(28,8)) 3;Polygon $b $C.cyan @(@(25,5),@(30,8),@(25,11));Rect $b $C.rust 4 16 3 4;Rect $b $C.gold 5 17 2 2}
        # Exile is pale and visually split into three displaced time slices.
        'entropy_exile_breath'{Head $b 0 18 1;foreach($q in @(@(18,11),@(20,15),@(18,20))){$x=$q[0];$y=$q[1];Polygon $b $C.pale @(@($x,$y),@(29,($y-3)),@(27,($y+1)),@(30,($y+3)),@($x,($y+2)))};Line $b $C.white 18 16 29 15}
        # Natural entropy change contrasts stable inward blue-white with violet outward escape.
        'natural_entropy_change'{Core $b 16 16 4;Polygon $b $C.cyan @(@(3,8),@(9,10),@(7,13));Polygon $b $C.ice @(@(4,23),@(10,21),@(8,18));Polygon $b $C.violet @(@(24,7),@(30,4),@(28,11));Polygon $b $C.magenta @(@(23,24),@(30,28),@(27,20));Polyline $b $C.cobalt @(@(5,16),@(10,16),@(13,16)) 2;Polyline $b $C.purple @(@(19,16),@(23,16),@(28,15)) 2}
        # A single dragon chest core holds the low/high entropy halves in balance.
        'entropy_balance_law'{Core $b 16 17 4;Polygon $b $C.ice @(@(3,8),@(10,8),@(8,15));Polygon $b $C.violet @(@(22,8),@(29,8),@(24,15));Polyline $b $C.gold @(@(6,7),@(11,13),@(16,10),@(21,13),@(27,7)) 2;Head $b 2 21 1}
        # Passive magic is a vertical intake channel through throat plates into the chest core.
        'entropy_ice_magic'{Polygon $b $C.deep @(@(10,27),@(11,9),@(16,3),@(21,9),@(22,27),@(16,30));Polygon $b $C.armor @(@(12,25),@(13,10),@(16,6),@(19,10),@(20,25),@(16,28));foreach($y in 11,16,21){Rect $b $C.gold 13 $y 6 2};Line $b $C.cyan 16 5 16 26 2;Core $b 16 17 4;Polygon $b $C.ice @(@(4,6),@(9,8),@(8,12));Polygon $b $C.cyan @(@(28,7),@(23,9),@(24,13))}
        # Explicit sternum + paired folded wing ribs cradle a fractured cyan/magenta chest core.
        'entropy_ice_core'{Wing $b 15 18 -1 2;Wing $b 17 18 1 2;Polygon $b $C.deep @(@(13,5),@(19,5),@(21,24),@(16,29),@(11,24));foreach($y in 8,13,18){Rect $b $(if($y-eq13){$C.gold}else{$C.armor}) 13 $y 6 2};Core $b 16 17 6;Line $b $C.ice 16 6 16 25 3}
        # Low-entropy ordering uses four unambiguous inward arrows.
        'entropy_to_order'{Core $b 16 16 4;Ring $b $C.cobalt 16 16 10 2;Polygon $b $C.ice @(@(16,3),@(13,8),@(19,8));Polygon $b $C.cyan @(@(29,16),@(24,13),@(24,19));Polygon $b $C.ice @(@(16,29),@(13,24),@(19,24));Polygon $b $C.cyan @(@(3,16),@(8,13),@(8,19))}
        'entropy_ice_claw_and_teeth'{Head $b 1 14 1;Claw $b 16 23 1;Polygon $b $C.deep @(@(21,6),@(29,7),@(27,21),@(23,18));Polygon $b $C.ice @(@(23,8),@(27,8),@(25,18),@(23,16));Line $b $C.cyan 5 24 17 22 2}
        # One folded wing is the species silhouette; the second blue blade is a magic echo, not a second ornate wing.
        'entropy_ice_wings'{Wing $b 14 18 -1 2;Head $b 11 17 1;Polygon $b $C.cyan @(@(4,24),@(9,17),@(12,25),@(8,28));Rect $b $C.armor 13 20 5 4;Rect $b $C.gold 15 21 2 2}
        'entropy_ice_spin'{Tail $b $C.cobalt 26;Wing $b 15 17 -1;Head $b 10 16 1;Polyline $b $C.cyan @(@(4,16),@(7,8),@(15,4),@(24,7),@(29,14)) 2;Polygon $b $C.ice @(@(3,14),@(6,18),@(1,18))}
        # Avatar levels share this exact side-view dragon anchor; Evolve adds four anatomical armour layers.
        'entropy_ice_avatar'{AvatarDragonAnchor $b $false}
        # Three long-muzzled dragon echoes are deliberately displaced along one time path.
        'entropy_ice_timeline'{foreach($q in @(@(2,22,$C.steel),@(7,16,$C.cobalt),@(12,10,$C.cyan))){$x=$q[0];$y=$q[1];$co=$q[2];Polygon $b $C.deep @(@($x,($y+2)),@(($x+2),($y-4)),@(($x+7),($y-3)),@(($x+10),($y-1)),@(($x+15),$y),@(($x+14),($y+3)),@(($x+6),($y+4)));Polygon $b $co @(@(($x+2),($y+1)),@(($x+3),($y-2)),@(($x+7),($y-2)),@(($x+10),$y),@(($x+14),($y+1)),@(($x+12),($y+2)),@(($x+6),($y+2)));Px $b ($x+7) ($y-1) $C.ice;Px $b ($x+3) ($y+2) $C.gold};Polyline $b $C.magenta @(@(5,27),@(11,21),@(18,15),@(27,7)) 3}
        # Field: inward low-entropy sphere on left, outward high-entropy icosahedron on right.
        'entropy_ice_area'{Ring $b $C.cyan 10 16 8 2;Polygon $b $C.ice @(@(3,16),@(8,13),@(8,19));Polygon $b $C.ice @(@(10,8),@(8,13),@(13,13));Polygon $b $C.purple @(@(22,5),@(29,11),@(27,22),@(22,28),@(16,22),@(15,11));Polyline $b $C.magenta @(@(22,6),@(18,16),@(27,22),@(22,6)) 2;Core $b 16 16 3}
        # Two layered conical icicle orbits with a restrained dragon head at the center.
        'entropy_ice_storm'{Head $b 6 18 1;Ring $b $C.cobalt 16 16 12 2;Ring $b $C.cyan 16 16 8 1;foreach($q in @(@(5,7,1),@(15,4,1),@(27,8,-1),@(27,23,-1),@(15,28,-1),@(5,24,1))){Shard $b $q[0] $q[1] 4 $q[2] $(if($q[0]-gt20){$C.violet}else{$C.cyan})}}
        # Start collapses dark; destination expands blue-white, joined by the dragon's leap path.
        'entropy_rift_leap'{Ring $b $C.purple 8 17 6 3;Polygon $b $C.violet @(@(3,17),@(8,12),@(13,17),@(8,22));Ring $b $C.cyan 24 14 6 2;Polygon $b $C.ice @(@(24,5),@(28,10),@(24,8),@(20,10));Polyline $b $C.white @(@(8,23),@(15,18),@(22,14),@(29,12)) 2;Polygon $b $C.cobalt @(@(13,20),@(18,16),@(16,22))}
        # The pair explicitly compares a fine hexagonal ice cone and a short coarse chaos octahedron.
        'entropy_ice_condensation'{Polygon $b $C.deep @(@(4,8),@(9,4),@(15,8),@(11,25),@(8,29),@(6,25));Polygon $b $C.cyan @(@(6,9),@(9,6),@(12,9),@(10,23),@(8,27),@(7,23));Line $b $C.ice 9 7 9 25;Polygon $b $C.purple @(@(20,8),@(26,10),@(29,18),@(24,27),@(18,24),@(16,15));Polygon $b $C.violet @(@(21,10),@(25,12),@(27,18),@(23,24),@(19,22),@(18,15));Px $b 22 17 $C.magenta;Rect $b $C.gold 13 14 4 5}
        # A stored anti-death scale has visibly left the chest core and erupts through a stopped-time hex ring.
        'entropy_ice_revival'{
            ClosedCore $b 16 22 3
            Polyline $b $C.ice @(@(6,11),@(9,5),@(13,3)) 2;Polyline $b $C.cyan @(@(19,3),@(23,5),@(27,11)) 2
            Polyline $b $C.cobalt @(@(27,20),@(23,27),@(20,29)) 2;Polyline $b $C.cyan @(@(12,29),@(8,27),@(5,21)) 2
            Polygon $b $C.deep @(@(16,3),@(22,7),@(20,13),@(17,18),@(16,16),@(15,18),@(12,13),@(10,7))
            Polygon $b $C.armor @(@(16,5),@(20,8),@(18,12),@(16,15),@(14,12),@(12,8))
            Polygon $b $C.cobalt @(@(16,6),@(19,9),@(16,13),@(13,9));Polyline $b $C.ice @(@(13,9),@(16,13),@(19,9)) 2
            Line $b $C.white 14 20 15 16 2;Line $b $C.cyan 18 20 17 16 2
            foreach($q in @(@(5,8,-1),@(27,8,1),@(5,23,-1),@(27,23,1))){Shard $b $q[0] $q[1] 3 $q[2] $(if($q[1]-lt12){$C.ice}else{$C.cyan})}
            Rect $b $C.rust 13 25 7 3;Rect $b $C.gold 15 25 4 3
        }
        # Power is the same side-view body visibly reinforced by overlapping scales and a sealed ice core.
        'entropy_ice_power'{
            AvatarDragonAnchor $b $false;ClosedCore $b 18 20 3
            foreach($plate in @(@(9,17),@(13,15),@(17,14))){$x=$plate[0];$y=$plate[1];Polygon $b $C.deep @(@($x,$y),@(($x+3),($y-3)),@(($x+6),$y),@(($x+3),($y+4)));Polygon $b $C.cobalt @(@(($x+1),$y),@(($x+3),($y-2)),@(($x+5),$y),@(($x+3),($y+2)));Line $b $C.cyan ($x+1) $y ($x+5) $y}
            Polyline $b $C.ice @(@(8,20),@(12,16),@(17,14),@(22,16)) 2
            Polygon $b $C.armor @(@(11,21),@(15,20),@(16,27),@(12,29),@(9,26));Line $b $C.cyan 12 22 13 28 2
            Polygon $b $C.armor @(@(21,20),@(25,19),@(27,25),@(23,28),@(20,25));Line $b $C.ice 23 21 25 26 2
            Rect $b $C.rust 15 23 7 3;Rect $b $C.gold 17 23 4 3
        }
        # Tenacity is one dragon scale filled by an ordered lattice while separate impacts disperse outside it.
        'entropy_ice_tenacity'{
            Polygon $b $C.deep @(@(16,3),@(24,7),@(27,14),@(24,23),@(16,29),@(8,23),@(5,14),@(8,7))
            Polygon $b $C.armor @(@(16,6),@(22,9),@(24,14),@(21,21),@(16,26),@(11,21),@(8,14),@(10,9))
            Polygon $b $C.cobalt @(@(16,7),@(21,10),@(22,15),@(19,21),@(16,24),@(13,21),@(10,15),@(11,10))
            Polyline $b $C.cyan @(@(11,10),@(16,14),@(21,10)) 2;Polyline $b $C.ice @(@(10,15),@(16,19),@(22,15)) 2
            Line $b $C.blue 13 8 19 22 2;Line $b $C.cyan 19 8 13 22 2;Line $b $C.ice 16 7 16 24
            Polygon $b $C.cyan @(@(4,8),@(2,4),@(7,6));Polygon $b $C.ice @(@(28,8),@(30,4),@(25,6))
            Polygon $b $C.blue @(@(4,22),@(1,25),@(7,25));Polygon $b $C.cyan @(@(28,22),@(31,25),@(25,25))
            Line $b $C.pale 3 14 7 14 2;Line $b $C.ice 25 15 29 16 2;Rect $b $C.rust 14 25 5 3;Rect $b $C.gold 16 25 3 2
        }
        # Magic resistance is a six-faced ice crystal; Evolve supplies expanding and breaking hex ripples.
        'magic_resistance'{
            Polygon $b $C.deep @(@(16,7),@(21,11),@(20,20),@(16,25),@(12,20),@(11,11))
            Polygon $b $C.cobalt @(@(16,9),@(19,12),@(18,19),@(16,22),@(14,19),@(13,12))
            Polygon $b $C.blue @(@(16,9),@(19,12),@(16,16),@(13,12));Polygon $b $C.cyan @(@(13,12),@(16,16),@(14,19))
            Polygon $b $C.ice @(@(19,12),@(18,19),@(16,16));Line $b $C.white 16 9 16 22
        }
        # Low entropy starts as a fully closed core; ranks grow the lattice, heat block and steam diversion.
        'low_entropy_resistance'{ClosedCore $b 16 16 4;Rect $b $C.rust 14 21 5 3;Rect $b $C.gold 16 21 3 2}
        # Chaos breath is a dark outward cone with only the unstable core/fissure in magenta.
        'entropy_chaos_breath'{Head $b 0 18 1;Polygon $b $C.deep @(@(17,14),@(22,8),@(30,5),@(27,15),@(31,24),@(22,20));Polygon $b $C.purple @(@(18,15),@(23,10),@(29,8),@(26,15),@(29,21),@(22,19));Line $b $C.violet 18 16 29 14 3;Px $b 22 15 $C.magenta;Shard $b 27 26 4 1 $C.violet}
        default{throw "Unknown ability $id"}
    }
}

function Ability([string]$id,[int]$level,[int]$max,[int]$seed){
    $b=Canvas 32 32;Frame $b
    if($level-eq0){LockedSemantic $b $id;Gray $b;return $b}
    Semantic $b $id $level
    # Learned tiers grow in broad ribs, plates, channels or wings after the semantic anchor is painted.
    Evolve $b $id $level $max $seed
    $b
}

function MiniCore($b,[int]$x=9,[int]$y=9){
    Polygon $b $C.deep @(@(($x-5),($y+4)),@(($x-2),($y-2)),@(($x+4),($y-5)),@(($x+5),($y-1)),@(($x+1),($y+5)))
    Polygon $b $C.cobalt @(@(($x-4),($y+3)),@(($x-1),($y-1)),@(($x+3),($y-4)),@(($x+3),($y-1)),@($x,($y+4)))
    Line $b $C.cyan ($x-3) ($y+2) ($x+3) ($y-3) 2;Polygon $b $C.magenta @(@(($x-1),$y),@(($x+1),($y-2)),@(($x+2),$y),@($x,($y+2)))
    Rect $b $C.rust ($x-5) ($y-1) 2 3;Px $b ($x-4) $y $C.gold;Px $b ($x+3) ($y-4) $C.white
}
function EffectPrism($b,[int]$cx,[int]$cy,[int]$direction,[Drawing.Color]$tone,[int]$len=4){
    # Rotate a slender six-faced cone in 45-degree increments for compact double-track arrays.
    $angle=($direction%8)*[Math]::PI/4.0;$cos=[Math]::Cos($angle);$sin=[Math]::Sin($angle)
    $outer=@();foreach($q in @(@(0,-$len),@(1,-1),@(1,($len-1)),@(0,$len),@(-1,($len-1)),@(-1,-1))){
        $outer+=,@(($cx+[int][Math]::Round($q[0]*$cos-$q[1]*$sin)),($cy+[int][Math]::Round($q[0]*$sin+$q[1]*$cos)))
    }
    Polygon $b $C.deep $outer
    $tip=$outer[0];$base=$outer[3];Line $b $tone $base[0] $base[1] $tip[0] $tip[1];Px $b $tip[0] $tip[1] $C.white;Px $b $cx $cy $C.ice
}
function Effect([string]$id){
    $b=Canvas 18 18
    switch($id){
        'entropy_ice_scale'{Polygon $b $C.deep @(@(1,5),@(5,5),@(9,0),@(13,5),@(17,5),@(14,9),@(13,13),@(10,16),@(9,18),@(8,16),@(7,18),@(6,15),@(4,13),@(3,9));Polygon $b $C.armor @(@(4,6),@(6,6),@(9,2),@(12,6),@(15,6),@(12,10),@(12,13),@(9,16),@(6,13),@(6,10));Polygon $b $C.cobalt @(@(9,3),@(12,7),@(9,13),@(6,7));Polyline $b $C.cyan @(@(5,8),@(9,13),@(13,8)) 3;Px $b 9 7 $C.magenta;Polyline $b $C.ice @(@(2,15),@(0,11),@(2,5))}
        'entropy_ice_avatar_effect'{Polygon $b $C.deep @(@(1,15),@(3,4),@(9,1),@(15,4),@(17,15),@(13,13),@(9,17),@(5,13));Polygon $b $C.armor @(@(3,13),@(5,5),@(9,3),@(13,5),@(15,13),@(12,12),@(9,15),@(6,12));Line $b $C.cyan 3 5 9 2 3;Line $b $C.cyan 15 5 9 2 3;MiniCore $b 9 10}
        'timeline_effect'{
            # One branching time path carries three spatially separated side-profile dragon echoes.
            Polyline $b $C.purple @(@(1,17),@(5,12),@(10,7),@(15,2)) 2
            Polyline $b $C.magenta @(@(5,12),@(10,15),@(16,14)) 2;Polyline $b $C.cyan @(@(10,7),@(15,10),@(17,9)) 2
            Polygon $b $C.deep @(@(0,15),@(1,13),@(3,13),@(4,14),@(7,14),@(7,16),@(5,17),@(2,16));Polygon $b $C.steel @(@(1,15),@(2,14),@(4,14),@(5,15),@(7,15),@(5,16),@(2,15));Px $b 4 14 $C.pale
            Polygon $b $C.deep @(@(5,10),@(6,8),@(8,8),@(9,9),@(12,9),@(12,11),@(10,12),@(7,11));Polygon $b $C.cobalt @(@(6,10),@(7,9),@(9,9),@(10,10),@(12,10),@(10,11),@(7,10));Px $b 9 9 $C.ice
            Polygon $b $C.deep @(@(10,5),@(11,3),@(13,3),@(14,4),@(17,4),@(17,6),@(15,7),@(12,6));Polygon $b $C.cyan @(@(11,5),@(12,4),@(14,4),@(15,5),@(17,5),@(15,6),@(12,5));Px $b 14 4 $C.white
            Rect $b $C.ice 15 0 2 2;Rect $b $C.cyan 15 13 2 2;Px $b 17 9 $C.white
        }
        'entropy_ice_storm_effect'{
            # Slender six-faced icicles ride separate outer and inner hex tracks.
            HexOutline $b $C.border 9 9 8 7 1;HexOutline $b $C.cobalt 9 9 5 4 1
            EffectPrism $b 4 4 7 $C.cyan 3;EffectPrism $b 14 4 1 $C.ice 3
            EffectPrism $b 14 14 3 $C.cyan 3;EffectPrism $b 4 14 5 $C.ice 3
            EffectPrism $b 9 6 0 $C.blue 2;EffectPrism $b 12 9 2 $C.cyan 2
            EffectPrism $b 9 12 4 $C.blue 2;EffectPrism $b 6 9 6 $C.cyan 2
        }
        'entropy_reduction_area_effect'{
            # Reduction is a shaded sphere with four unmistakable inward vectors.
            Ring $b $C.deep 9 9 7 2;Ring $b $C.cyan 9 9 5 1
            Polygon $b $C.cobalt @(@(6,5),@(10,4),@(13,7),@(12,12),@(8,14),@(5,10));Polygon $b $C.blue @(@(7,6),@(10,5),@(9,12),@(6,10))
            Polyline $b $C.ice @(@(6,7),@(9,9),@(12,7)) 2;Px $b 7 6 $C.white
            Line $b $C.cyan 0 9 4 9;Polygon $b $C.ice @(@(7,9),@(3,6),@(3,12))
            Line $b $C.cyan 17 9 14 9;Polygon $b $C.ice @(@(11,9),@(15,6),@(15,12))
            Line $b $C.cyan 9 0 9 4;Polygon $b $C.ice @(@(9,7),@(6,3),@(12,3))
            Line $b $C.cyan 9 17 9 14;Polygon $b $C.ice @(@(9,11),@(6,15),@(12,15))
        }
        'entropy_increase_area_effect'{
            # Increase is a regular faceted icosahedron whose four vectors point away from the shell.
            Polygon $b $C.deep @(@(9,1),@(14,4),@(17,9),@(14,14),@(9,17),@(4,14),@(1,9),@(4,4))
            Polygon $b $C.purple @(@(9,3),@(13,5),@(15,9),@(13,13),@(9,15),@(5,13),@(3,9),@(5,5))
            Polyline $b $C.violet @(@(9,3),@(9,9),@(13,5),@(15,9),@(9,9),@(13,13),@(9,15),@(9,9),@(5,13),@(3,9),@(9,9),@(5,5),@(9,3)) 2
            Polyline $b $C.magenta @(@(5,5),@(13,5),@(15,9),@(13,13),@(5,13),@(3,9),@(5,5))
            Px $b 9 9 $C.magenta;Px $b 10 8 $C.white
            Polygon $b $C.magenta @(@(0,9),@(4,7),@(4,11));Polygon $b $C.magenta @(@(18,9),@(14,7),@(14,11))
            Polygon $b $C.magenta @(@(9,0),@(7,4),@(11,4));Polygon $b $C.magenta @(@(9,18),@(7,14),@(11,14))
        }
        'time_stop'{
            # A broken heraldic hex ward locks a dragon-sternum pause glyph; no generic circular clock.
            Polyline $b $C.deep @(@(2,8),@(5,2),@(9,0),@(13,2),@(16,7)) 2;Polyline $b $C.deep @(@(16,11),@(13,16),@(9,17),@(5,16),@(2,11)) 2
            Polyline $b $C.cobalt @(@(3,7),@(6,3),@(9,2),@(12,3),@(15,7)) 2;Polyline $b $C.cyan @(@(15,11),@(12,15),@(9,16),@(6,15),@(3,11)) 2
            Polygon $b $C.armor @(@(9,2),@(12,6),@(11,13),@(9,16),@(7,13),@(6,6));Rect $b $C.ice 7 6 2 7;Rect $b $C.cyan 10 6 2 7
            Px $b 9 9 $C.magenta;Px $b 4 9 $C.white;Px $b 14 9 $C.white;Rect $b $C.gold 8 14 3 2
        }
        'time_slow'{MiniCore $b 11 9;Polyline $b $C.cobalt @(@(15,3),@(9,2),@(3,6),@(2,12),@(6,16)) 2;Polyline $b $C.cyan @(@(8,4),@(4,7),@(3,11));Polygon $b $C.armor @(@(2,13),@(5,16),@(1,16))}
        'time_acceleration'{MiniCore $b 7 9;Polygon $b $C.cyan @(@(10,4),@(16,9),@(10,14));Polygon $b $C.magenta @(@(13,3),@(18,9),@(13,15));Px $b 16 9 $C.white;Line $b $C.armor 3 3 1 1}
        'entropy_ice'{
            # Buff mark: shoulder-ridged reverse scale, forked root and the HUD's broken diagonal ice seam.
            Polygon $b $C.deep @(@(1,5),@(5,5),@(9,0),@(13,4),@(17,5),@(14,9),@(13,13),@(10,17),@(9,15),@(8,17),@(7,15),@(5,13),@(4,9))
            Polygon $b $C.armor @(@(4,6),@(6,6),@(9,2),@(12,6),@(15,6),@(12,10),@(12,13),@(9,15),@(6,13),@(6,10))
            Polygon $b $C.cobalt @(@(9,3),@(12,7),@(10,10),@(12,13),@(9,15),@(6,12),@(8,9),@(6,7))
            Polygon $b $C.cyan @(@(3,6),@(5,2),@(8,3),@(6,7));Polygon $b $C.ice @(@(13,5),@(15,2),@(16,6))
            Polyline $b $C.cyan @(@(5,13),@(8,10),@(10,9),@(12,6)) 2;Line $b $C.ice 7 14 13 6
            Polygon $b $C.magenta @(@(8,8),@(10,7),@(11,9),@(9,11),@(7,10));Rect $b $C.gold 8 13 3 2;Px $b 13 6 $C.white
        }
        default{throw "Unknown effect $id"}
    };$b
}

function Mana([string]$state){
    $b=Canvas 9 9
    # Miniature sternum with paired dragon-rib shoulders; all four states share one alpha silhouette.
    Polygon $b $C.deep @(@(4,0),@(6,1),@(7,3),@(8,4),@(7,7),@(5,8),@(4,7),@(3,8),@(1,7),@(0,4),@(1,2),@(3,2))
    $fill=if($state-eq'empty'){$C.steel}elseif($state-eq'reserved'){$C.purple}elseif($state-eq'recovery'){$C.blue}else{$C.cobalt}
    $rib=if($state-eq'empty'){$C.mist}elseif($state-eq'reserved'){$C.violet}elseif($state-eq'recovery'){$C.cyan}else{$C.ice}
    Polygon $b $fill @(@(4,1),@(6,3),@(7,4),@(6,6),@(4,7),@(2,6),@(1,4),@(3,3))
    Polyline $b $rib @(@(2,3),@(4,5),@(6,3)) 2;Line $b $rib 4 1 4 7
    Px $b 4 5 $(if($state-eq'empty'){$C.border}elseif($state-eq'reserved'){$C.magenta}elseif($state-eq'recovery'){$C.ice}else{$C.white})
    Px $b 4 7 $C.gold;if($state-eq'recovery'){Px $b 6 2 $C.white};if($state-eq'full'){Px $b 3 3 $C.cyan};$b
}
function GrowthCrystal([string]$state){
    $b=Canvas 8 16
    # Fork-crowned dragon sternum, not the official long diamond; empty/full preserve exact alpha.
    Polygon $b $C.deep @(@(4,0),@(6,3),@(7,5),@(6,8),@(7,11),@(5,15),@(3,15),@(1,11),@(2,8),@(1,5),@(3,3))
    $fill=if($state-eq'full'){$C.cobalt}else{$C.steel};$rib=if($state-eq'full'){$C.cyan}else{$C.mist}
    Polygon $b $fill @(@(4,2),@(5,4),@(6,5),@(5,8),@(6,11),@(4,13),@(2,11),@(3,8),@(2,6),@(3,4))
    Polyline $b $rib @(@(2,6),@(4,8),@(6,5)) 2;Polyline $b $rib @(@(2,11),@(4,10),@(6,11))
    Line $b $(if($state-eq'full'){$C.ice}else{$C.pale}) 4 2 4 13;Px $b 4 8 $(if($state-eq'full'){$C.magenta}else{$C.border});Px $b 4 13 $C.gold;$b
}
function GrowthArrow([string]$dir,[string]$state){
    $b=Canvas 12 16;$s=if($dir-eq'right'){1}else{-1};$cx=if($dir-eq'right'){5}else{6};$p={param($d)$cx+$s*$d}
    # Mirrored jaw-and-wing-bone chevron; main/hover recolour the same alpha silhouette.
    Polygon $b $C.deep @(@((&$p -4),6),@((&$p -1),6),@((&$p 0),4),@((&$p 2),5),@((&$p 3),1),@((&$p 6),8),@((&$p 3),15),@((&$p 2),11),@((&$p 0),12),@((&$p -1),10),@((&$p -4),10))
    $fill=if($state-eq'hover'){$C.cobalt}else{$C.armor};$rib=if($state-eq'hover'){$C.cyan}else{$C.steel}
    Polygon $b $fill @(@((&$p -3),7),@((&$p 0),7),@((&$p 2),6),@((&$p 4),4),@((&$p 5),8),@((&$p 4),12),@((&$p 2),10),@((&$p 0),9),@((&$p -3),9))
    Polyline $b $rib @(@((&$p -2),8),@((&$p 2),8),@((&$p 5),8)) 2;Line $b $rib (&$p 1) 7 (&$p 3) 4;Line $b $rib (&$p 1) 9 (&$p 3) 12
    Px $b (&$p 1) 8 $C.gold;Px $b (&$p 2) 8 $(if($state-eq'hover'){$C.white}else{$C.pale});$b
}
function Stage([string]$stage,[string]$state){
    $b=Canvas 20 20;$rank=@{newborn=1;young=2;adult=3;ancient=4}[$stage]
    # All stages are the same side-profile Western-dragon head; age enlarges neck and ice crest.
    $back=5-[Math]::Min(3,$rank-1);$top=8-[Math]::Min(2,$rank-1)
    Polygon $b $C.deep @(@($back,13),@(($back+1),$top),@(($back+6),($top-2)),@(($back+9),($top+1)),@(18,($top+2)),@(19,($top+5)),@(16,($top+7)),@(($back+7),($top+7)),@(($back+5),16),@($back,16))
    Polygon $b $C.armor @(@(($back+2),12),@(($back+3),($top+1)),@(($back+7),$top),@(($back+9),($top+2)),@(17,($top+3)),@(17,($top+5)),@(($back+7),($top+5)),@(($back+5),14))
    Rect $b $C.cobalt 13 ($top+3) 5 2;Px $b ($back+8) ($top+2) $C.cyan;Px $b ($back+9) ($top+2) $C.ice
    Polygon $b $C.rust @(@(($back+3),14),@(($back+7),13),@(($back+7),16),@(($back+4),17));Rect $b $C.gold ($back+4) 14 3 2
    Polygon $b $C.cyan @(@(($back+2),($top+1)),@(($back+1),($top-4-$rank)),@(($back+5),($top-1)))
    if($rank-ge2){Polygon $b $C.ice @(@(($back+6),$top),@(($back+7),($top-5-$rank)),@(($back+9),($top-1)))}
    if($rank-ge3){Polygon $b $C.blue @(@(($back+1),($top+2)),@(($back-2),($top-2)),@(($back+2),$top));Line $b $C.cobalt ($back+3) 16 ($back+1) 19 3;Rect $b $C.gold ($back+1) 16 2 2}
    if($rank-ge4){Polygon $b $C.cyan @(@(($back+9),($top+1)),@(($back+12),($top-4)),@(($back+11),($top+2)));Rect $b $C.armor ($back+1) 17 6 2;Rect $b $C.gold ($back+2) 17 2 2}
    if($state-eq'main'){Gray $b};$b
}

function BannerHalf(){
    $b=Canvas 49 147
    # One folded wing behind a vertical bust; never a mirrored full-body heraldic beast.
    Polygon $b $C.deep @(@(18,51),@(7,40),@(1,67),@(10,59),@(4,103),@(19,88),@(28,61),@(27,47))
    Polygon $b $C.membrane @(@(17,55),@(9,45),@(4,62),@(12,56),@(8,92),@(17,83),@(24,61),@(24,51))
    Polyline $b $C.cobalt @(@(19,53),@(8,42),@(2,67)) 3;Polyline $b $C.gold @(@(18,57),@(12,67),@(8,91)) 2
    # Large right-facing head with a long block muzzle and one cyan eye.
    Polygon $b $C.deep @(@(7,33),@(9,18),@(17,10),@(29,9),@(34,15),@(46,17),@(48,23),@(44,30),@(33,32),@(24,31),@(20,40),@(12,43))
    Polygon $b $C.armor @(@(11,31),@(12,20),@(19,14),@(28,13),@(33,18),@(45,20),@(45,25),@(39,28),@(27,27),@(22,34),@(14,38))
    Rect $b $C.cobalt 32 21 13 4;Line $b $C.ice 35 27 44 27 3;Px $b 29 18 $C.cyan;Px $b 30 18 $C.white
    Polygon $b $C.cyan @(@(12,19),@(6,5),@(16,14));Polygon $b $C.ice @(@(19,13),@(17,1),@(23,11));Polygon $b $C.blue @(@(10,24),@(2,14),@(11,18))
    # Thick neck descends into the portrait; segmented gold is throat/chest anatomy.
    Polygon $b $C.deep @(@(12,36),@(23,31),@(33,40),@(35,69),@(31,101),@(36,124),@(29,143),@(13,142),@(17,121),@(12,99),@(15,73))
    Polygon $b $C.armor @(@(16,39),@(23,35),@(29,42),@(31,68),@(27,99),@(32,123),@(27,138),@(18,138),@(21,121),@(17,99),@(19,72))
    Polygon $b $C.cobalt @(@(20,40),@(25,38),@(28,45),@(28,70),@(24,96),@(28,122),@(25,135),@(21,134),@(23,121),@(20,98),@(22,70))
    foreach($plate in @(@(14,39,8,6),@(16,48,8,6),@(17,58,8,6),@(18,69,8,6),@(18,80,7,6),@(18,91,7,6))){Polygon $b $C.rust @(@($plate[0],$plate[1]),@(($plate[0]+$plate[2]),($plate[1]-2)),@(($plate[0]+$plate[2]),($plate[1]+$plate[3])),@(($plate[0]+2),($plate[1]+$plate[3]+1)));Rect $b $C.gold ($plate[0]+2) ($plate[1]+1) ($plate[2]-2) ($plate[3]-2)}
    # A small chest core is the only magenta-bearing part of the species portrait.
    Polygon $b $C.cyan @(@(24,103),@(30,110),@(25,118),@(19,110));Polygon $b $C.cobalt @(@(24,106),@(28,110),@(24,115),@(21,110));Px $b 24 110 $C.magenta;Line $b $C.ice 20 110 27 107
    foreach($q in @(@(15,66),@(13,82),@(15,99),@(18,122))){Polygon $b $C.cyan @(@($q[0],$q[1]),@(($q[0]-4),($q[1]-5)),@(($q[0]+1),($q[1]-2)))};$b
}
function Banner(){
    $top=BannerHalf;$b=Canvas 49 294
    for($y=0;$y-lt147;$y++){for($x=0;$x-lt49;$x++){$p=$top.GetPixel($x,$y);$b.SetPixel($x,$y,$p);if($p.A-eq0){$b.SetPixel($x,$y+147,$p)}else{$g=[int][Math]::Round(.2126*$p.R+.7152*$p.G+.0722*$p.B);$b.SetPixel($x,$y+147,[Drawing.Color]::FromArgb(255,$g,$g,$g))}}};$top.Dispose();$b
}
function CastBar(){
    $b=Canvas 196 47
    # One continuous low reclining side-view dragon: curled tail left, long-muzzled head right.
    Polyline $b $C.deep @(@(74,31),@(61,34),@(44,34),@(28,30),@(14,31),@(5,25),@(4,17),@(10,11),@(17,12)) 7
    Polyline $b $C.cobalt @(@(75,31),@(61,32),@(44,32),@(28,28),@(15,29),@(8,25),@(7,18),@(11,14),@(17,14)) 3
    Rect $b $C.rust 30 29 12 5;Rect $b $C.gold 33 29 8 4;Rect $b $C.rust 59 30 13 6;Rect $b $C.gold 62 31 9 4
    Polygon $b $C.cyan @(@(13,13),@(17,7),@(19,15));Polygon $b $C.ice @(@(7,20),@(3,14),@(9,16))
    # One clearly folded bat wing on the left half.
    Polygon $b $C.deep @(@(48,29),@(37,9),@(61,3),@(56,15),@(76,18),@(63,27))
    Polygon $b $C.membrane @(@(48,25),@(40,11),@(57,6),@(53,17),@(72,19),@(61,24))
    Polyline $b $C.cobalt @(@(48,27),@(38,9),@(61,3)) 3;Polyline $b $C.gold @(@(49,26),@(47,18),@(41,11)) 2
    # Torso is visually continuous behind the required central aperture and reconnects below it.
    Polygon $b $C.deep @(@(65,24),@(80,20),@(98,22),@(116,20),@(134,23),@(145,31),@(135,39),@(62,39))
    Polygon $b $C.armor @(@(69,27),@(80,23),@(98,25),@(116,23),@(131,25),@(141,31),@(132,37),@(67,37))
    Rect $b $C.cobalt 69 29 63 7;Rect $b $C.gold 70 34 13 4;Rect $b $C.gold 111 34 22 4
    # Hind and fore legs remain blocky and low to the bar.
    foreach($leg in @(@(51,31,-1),@(70,32,1),@(126,32,-1),@(144,31,1))){$x=$leg[0];$y=$leg[1];$s=$leg[2];Line $b $C.deep $x $y ($x+$s*5) 39 5;Line $b $C.cobalt $x ($y+1) ($x+$s*5) 39 3;Rect $b $C.gold ($x-2) ($y+1) 5 3;Polyline $b $C.ice @(@(($x+$s*5),39),@(($x+$s*9),37),@(($x+$s*8),40))}
    # Short thick neck and ordinary Entropy-Ice-Dragon profile head.
    Polygon $b $C.deep @(@(132,31),@(141,18),@(151,14),@(160,17),@(166,13),@(181,14),@(194,20),@(195,26),@(188,31),@(168,31),@(158,35),@(144,38))
    Polygon $b $C.armor @(@(137,31),@(144,21),@(151,17),@(159,20),@(166,16),@(180,17),@(191,21),@(191,25),@(185,28),@(166,27),@(157,32),@(145,35))
    Rect $b $C.cobalt 166 20 25 5;Line $b $C.ice 174 27 190 27 3;Px $b 161 20 $C.cyan;Px $b 162 20 $C.white
    Polygon $b $C.cyan @(@(145,20),@(141,7),@(150,16));Polygon $b $C.ice @(@(152,16),@(153,4),@(158,17));Polygon $b $C.blue @(@(140,24),@(134,15),@(143,19))
    Polygon $b $C.rust @(@(143,31),@(157,29),@(159,36),@(148,39),@(138,36));Rect $b $C.gold 147 31 10 6;Rect $b $C.gold 137 34 8 4
    # Only the chest core carries magenta.
    Polygon $b $C.cyan @(@(120,27),@(125,31),@(121,36),@(116,31));Px $b 121 31 $C.magenta;Line $b $C.ice 118 33 123 28
    # A two-pixel bridge below the 36x36 aperture keeps the creature one silhouette.
    Rect $b $C.deep 74 39 48 2;Rect $b $C.cobalt 80 39 36 1
    Line $b $C.border 0 45 195 45 3;Px $b 0 45 $C.gold;Px $b 195 45 $C.gold
    # Required x78..113/y3..38 and x2..192/y41..44 regions remain transparent.
    for($y=3;$y-lt39;$y++){for($x=78;$x-lt114;$x++){Px $b $x $y $C.clear}};for($y=41;$y-lt45;$y++){for($x=2;$x-lt193;$x++){Px $b $x $y $C.clear}};$b
}
function Soul(){
    $b=Canvas 16 16
    # Tiny side-profile: folded wing behind, long muzzle right, broken chest core below.
    Polygon $b $C.deep @(@(5,8),@(1,6),@(0,14),@(6,11));Polygon $b $C.membrane @(@(4,8),@(2,7),@(2,12),@(6,10));Line $b $C.cobalt 5 9 1 14 3
    Polygon $b $C.deep @(@(3,8),@(4,3),@(8,2),@(10,5),@(15,6),@(15,9),@(12,10),@(7,9),@(6,12),@(3,11))
    Polygon $b $C.cobalt @(@(5,8),@(6,4),@(8,4),@(10,6),@(14,7),@(13,8),@(8,7),@(6,10));Px $b 9 5 $C.cyan;Px $b 10 5 $C.white
    Polygon $b $C.cyan @(@(5,4),@(3,0),@(7,3));Polygon $b $C.ice @(@(8,3),@(9,0),@(10,4))
    Rect $b $C.gold 4 9 3 3;Px $b 5 12 $C.goldLight
    Px $b 4 8 $C.gold;Px $b 5 8 $C.gold;Px $b 6 11 $C.gold;Px $b 7 11 $C.gold
    Polygon $b $C.cyan @(@(8,9),@(12,12),@(8,16),@(5,13));Px $b 8 12 $C.magenta;Line $b $C.ice 6 13 10 10;$b
}
function FoodGlyph($b,[int]$ox,[int]$idx){
    # DS 2.0.51 consumes fourteen fixed 9x9 cells on the atlas top row. Each index gets an
    # original semantic glyph; paired category cells retain one silhouette and change fill only.
    switch($idx){
        0 { # neutral
            HexOutline $b $C.steel ($ox+4) 4 3 3 1;Rect $b $C.border ($ox+3) 3 3 3;Px $b ($ox+4) 4 $C.pale
        }
        1 { # small hint
            Polygon $b $C.deep @(@(($ox+4),0),@(($ox+7),3),@(($ox+5),6),@(($ox+3),6),@(($ox+1),3));Polygon $b $C.cobalt @(@(($ox+4),1),@(($ox+6),3),@(($ox+4),5),@(($ox+2),3));Px $b ($ox+4) 2 $C.ice;Px $b ($ox+4) 7 $C.cyan
        }
        2 { # small remnant
            Polygon $b $C.deep @(@(($ox+1),6),@(($ox+4),1),@(($ox+5),4),@(($ox+3),8));Line $b $C.cyan ($ox+2) 6 ($ox+4) 2
            Polygon $b $C.deep @(@(($ox+5),7),@(($ox+8),3),@(($ox+8),7));Line $b $C.ice ($ox+6) 6 ($ox+8) 4
        }
        3 { # primary hint
            Polygon $b $C.deep @(@(($ox+4),0),@(($ox+8),3),@(($ox+7),7),@(($ox+4),8),@(($ox+1),7),@($ox,3));Polygon $b $C.armor @(@(($ox+4),1),@(($ox+7),3),@(($ox+6),6),@(($ox+4),8),@(($ox+2),6),@(($ox+1),3));Polyline $b $C.cyan @(@(($ox+1),3),@(($ox+4),5),@(($ox+7),3)) 2;Px $b ($ox+4) 2 $C.white;Rect $b $C.gold ($ox+3) 7 3 2
        }
        4 { # category I full: plated scale
            Polygon $b $C.deep @(@(($ox+4),0),@(($ox+8),3),@(($ox+7),7),@(($ox+4),8),@(($ox+1),7),@($ox,3));Polygon $b $C.cobalt @(@(($ox+4),1),@(($ox+7),3),@(($ox+6),6),@(($ox+4),8),@(($ox+2),6),@(($ox+1),3));Polyline $b $C.ice @(@(($ox+2),3),@(($ox+4),6),@(($ox+6),3)) 2
        }
        5 { # category I half
            Polyline $b $C.steel @(@(($ox+4),0),@(($ox+8),3),@(($ox+4),4))
            Polygon $b $C.deep @(@(($ox+4),4),@(($ox+7),5),@(($ox+7),7),@(($ox+4),8),@(($ox+1),7),@(($ox+1),5));Polygon $b $C.cobalt @(@(($ox+2),5),@(($ox+6),5),@(($ox+6),7),@(($ox+4),8),@(($ox+2),7));Line $b $C.cyan ($ox+2) 5 ($ox+6) 5
        }
        6 { # category II full: six-faced icicle
            Polygon $b $C.deep @(@(($ox+4),0),@(($ox+7),2),@(($ox+6),6),@(($ox+4),8),@(($ox+2),6),@(($ox+1),2));Polygon $b $C.cyan @(@(($ox+4),1),@(($ox+6),3),@(($ox+5),6),@(($ox+4),8),@(($ox+3),6),@(($ox+2),3));Line $b $C.white ($ox+4) 1 ($ox+4) 7
        }
        7 { # category II half
            Polyline $b $C.steel @(@(($ox+4),0),@(($ox+6),2),@(($ox+5),4))
            Polygon $b $C.deep @(@(($ox+3),4),@(($ox+6),4),@(($ox+6),6),@(($ox+4),8),@(($ox+2),6));Polygon $b $C.cyan @(@(($ox+3),5),@(($ox+5),5),@(($ox+5),6),@(($ox+4),8),@(($ox+3),6));Line $b $C.ice ($ox+4) 5 ($ox+4) 8
        }
        8 { # category III full: folded wing chevron
            Polygon $b $C.deep @(@($ox,7),@(($ox+2),1),@(($ox+5),4),@(($ox+8),1),@(($ox+7),8),@(($ox+4),6));Polygon $b $C.armor @(@(($ox+2),6),@(($ox+3),2),@(($ox+5),5),@(($ox+7),2),@(($ox+6),7),@(($ox+4),5));Polyline $b $C.cyan @(@(($ox+2),2),@(($ox+4),5),@(($ox+7),2)) 2;Px $b ($ox+6) 6 $C.ice
        }
        9 { # category III half
            Polyline $b $C.steel @(@($ox,7),@(($ox+2),1),@(($ox+5),4))
            Polygon $b $C.deep @(@(($ox+4),5),@(($ox+8),1),@(($ox+7),8));Polygon $b $C.cobalt @(@(($ox+5),5),@(($ox+7),3),@(($ox+6),7));Line $b $C.cyan ($ox+4) 5 ($ox+7) 5
        }
        10 { # category IV full: closed core
            Polygon $b $C.deep @(@(($ox+4),0),@(($ox+8),4),@(($ox+4),8),@($ox,4));Polygon $b $C.cobalt @(@(($ox+4),1),@(($ox+7),4),@(($ox+4),8),@(($ox+1),4));Polygon $b $C.cyan @(@(($ox+1),4),@(($ox+4),3),@(($ox+7),4),@(($ox+4),6));Line $b $C.white ($ox+4) 1 ($ox+4) 7
        }
        11 { # category IV half
            Polyline $b $C.steel @(@(($ox+4),0),@(($ox+8),4),@(($ox+4),4))
            Polygon $b $C.deep @(@($ox,4),@(($ox+4),4),@(($ox+4),8));Polygon $b $C.cobalt @(@(($ox+1),5),@(($ox+4),5),@(($ox+4),8));Line $b $C.cyan ($ox+1) 5 ($ox+4) 5
        }
        12 { # magenta reject outline
            HexOutline $b $C.purple ($ox+4) 4 4 4 1;Line $b $C.magenta ($ox+1) 1 ($ox+7) 7 2;Line $b $C.violet ($ox+7) 1 ($ox+1) 7;Px $b ($ox+1) 1 $C.ice
        }
        13 { # cyan accept outline
            HexOutline $b $C.cobalt ($ox+4) 4 4 4 1;Polyline $b $C.cyan @(@(($ox+1),4),@(($ox+3),7),@(($ox+8),1)) 2;Px $b ($ox+8) 1 $C.white
        }
        default{throw "Unknown food sprite index $idx"}
    }
}
function FoodAtlas(){$b=Canvas 256 256;for($i=0;$i-lt14;$i++){FoodGlyph $b ($i*9) $i};$b}
function FoodTooltip(){
    $b=Canvas 27 18
    # Top row: fork-rooted chest crests. Bottom row: tiny right-facing dragon skulls over folded ribs.
    for($col=0;$col-lt3;$col++){
        $x=$col*9;$tone=@($C.armor,$C.cobalt,$C.blue)[$col];$glint=@($C.mist,$C.cyan,$C.ice)[$col]
        Polygon $b $C.deep @(@(($x+4),0),@(($x+6),2),@(($x+8),3),@(($x+7),6),@(($x+5),8),@(($x+4),7),@(($x+3),8),@(($x+1),6),@($x,3),@(($x+2),2))
        Polygon $b $tone @(@(($x+4),1),@(($x+6),3),@(($x+7),4),@(($x+6),6),@(($x+4),6),@(($x+2),6),@(($x+1),4),@(($x+3),3))
        Polyline $b $glint @(@(($x+2),3),@(($x+4),5),@(($x+6),3)) 2;Line $b $glint ($x+4) 1 ($x+4) 7
        Px $b ($x+4) 5 $(if($col-eq1){$C.magenta}else{$C.cyan});Rect $b $C.gold ($x+3) 7 3 2

        $y=9
        Polygon $b $C.deep @(@(($x+3),($y+5)),@($x,($y+4)),@(($x+1),($y+8)),@(($x+5),($y+6)))
        Polygon $b $C.deep @(@(($x+2),($y+5)),@(($x+3),($y+1)),@(($x+6),$y),@(($x+7),($y+2)),@(($x+8),($y+3)),@(($x+8),($y+6)),@(($x+5),($y+5)),@(($x+4),($y+8)),@(($x+2),($y+7)))
        Polygon $b $tone @(@(($x+4),($y+5)),@(($x+4),($y+2)),@(($x+6),($y+1)),@(($x+7),($y+3)),@(($x+8),($y+4)),@(($x+6),($y+4)),@(($x+5),($y+6)))
        Px $b ($x+6) ($y+2) $glint;Line $b $C.ice ($x+6) ($y+5) ($x+8) ($y+5);Px $b ($x+3) ($y+6) $C.gold
    }
    $b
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
if($files.Count-ne128){throw "Style D expected 128 PNG, found $($files.Count)"}
$files.Count
