Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

# An orthographic, opaque UV review of the real cube plans, not a game/Blockbench screenshot.
function Project-Vertex($point, $cube, [double]$yaw, [double]$pitch) {
    $v = @([double]$point[0], [double]$point[1], [double]$point[2])
    for ($axis = 0; $axis -lt 3; $axis++) {
        $angle = [double]$cube.rotation[$axis] * [math]::PI / 180
        if ($angle -eq 0) { continue }
        $a = ($axis + 1) % 3; $b = ($axis + 2) % 3
        $u = $v[$a] - $cube.origin[$a]; $w = $v[$b] - $cube.origin[$b]
        $v[$a] = $cube.origin[$a] + $u * [math]::Cos($angle) - $w * [math]::Sin($angle)
        $v[$b] = $cube.origin[$b] + $u * [math]::Sin($angle) + $w * [math]::Cos($angle)
    }
    $x = $v[0] - 8; $y = $v[1] - 8; $z = $v[2] - 8
    $u = $x * [math]::Cos($yaw) + $z * [math]::Sin($yaw)
    $d = -$x * [math]::Sin($yaw) + $z * [math]::Cos($yaw)
    return ,@($u, ($y * [math]::Cos($pitch) - $d * [math]::Sin($pitch)), ($y * [math]::Sin($pitch) + $d * [math]::Cos($pitch)))
}

$ids = @('entropy_ice_scale', 'entropy_icicle', 'entropy_chaos_icicle')
$sheet = [Drawing.Bitmap]::new(1080, 860)
$graphics = [Drawing.Graphics]::FromImage($sheet)
$font = [Drawing.Font]::new('Consolas', 12)
$smallFont = [Drawing.Font]::new('Consolas', 10)
$report = @()
try {
    $graphics.Clear([Drawing.ColorTranslator]::FromHtml('#1E2634'))
    $graphics.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
    $graphics.PixelOffsetMode = [Drawing.Drawing2D.PixelOffsetMode]::Half
    $graphics.DrawString('OPAQUE UV / GEOMETRY REVIEW - NOT A GAME OR BLOCKBENCH SCREENSHOT', $smallFont, [Drawing.Brushes]::White, 15, 10)
    for ($index = 0; $index -lt $ids.Count; $index++) {
        $id = $ids[$index]
        $plan = Get-Content -LiteralPath (Join-Path $PSScriptRoot "$id\plan.json") -Raw -Encoding UTF8 | ConvertFrom-Json
        $texture = [Drawing.Bitmap]::FromFile((Join-Path $PSScriptRoot "$id\textures\material.png"))
        $opaque = [Drawing.Bitmap]::new(32, 32)
        try {
            for ($y = 0; $y -lt 32; $y++) { for ($x = 0; $x -lt 32; $x++) {
                $p = $texture.GetPixel($x, $y)
                $opaque.SetPixel($x, $y, [Drawing.Color]::FromArgb(255, $p.R, $p.G, $p.B))
            } }
            $minimum = @(999.0,999.0,999.0); $maximum = @(-999.0,-999.0,-999.0)
            for ($view = 0; $view -lt 2; $view++) {
                $yaw = if ($view -eq 0) { 0 } else { -0.55 }
                $pitch = if ($view -eq 0) { 0 } else { 0.25 }
                $polygons = [Collections.Generic.List[object]]::new()
                foreach ($cube in $plan.cubes) {
                    for ($a = 0; $a -lt 3; $a++) { if ($cube.from[$a] -ge $cube.to[$a]) { throw "Invalid cube bounds: $id/$($cube.name)" } }
                    $vertices = @()
                    foreach ($z in @($cube.from[2], $cube.to[2])) { foreach ($y in @($cube.from[1], $cube.to[1])) { foreach ($x in @($cube.from[0], $cube.to[0])) {
                        $point = @($x,$y,$z)
                        $vertices += ,(Project-Vertex $point $cube $yaw $pitch)
                        if ($view -eq 0) {
                            $actual = Project-Vertex $point $cube 0 0
                            for ($a = 0; $a -lt 3; $a++) {
                                $minimum[$a] = [math]::Min($minimum[$a], $actual[$a] + 8)
                                $maximum[$a] = [math]::Max($maximum[$a], $actual[$a] + 8)
                            }
                        }
                    } } }
                    $faceIndices = @{ north=@(2,3,0,1); south=@(7,6,5,4); west=@(6,2,4,0); east=@(3,7,1,5); up=@(6,7,2,3); down=@(0,1,4,5) }
                    foreach ($faceName in $faceIndices.Keys) {
                        $uv = $cube.faces.$faceName.uv
                        foreach ($n in $uv) { if ($n -lt 0 -or $n -gt 32) { throw "UV outside atlas: $id/$($cube.name)" } }
                        $points = [Drawing.PointF[]]::new(3); $depth = 0.0
                        for ($j = 0; $j -lt 4; $j++) {
                            $v = $vertices[$faceIndices[$faceName][$j]]
                            $depth += $v[2]
                            if ($j -lt 3) { $points[$j] = [Drawing.PointF]::new(($index * 360 + 180 + $v[0] * 11), (235 + $view * 380 - $v[1] * 11)) }
                        }
                        $polygons.Add([pscustomobject]@{Depth=$depth/4; Points=$points; UV=$uv})
                    }
                }
                foreach ($face in ($polygons | Sort-Object Depth -Descending)) {
                    $uv = $face.UV
                    $rect = [Drawing.RectangleF]::new($uv[0], $uv[1], ($uv[2]-$uv[0]), ($uv[3]-$uv[1]))
                    $graphics.DrawImage($opaque, [Drawing.PointF[]]$face.Points, $rect, [Drawing.GraphicsUnit]::Pixel)
                }
            }
            $size = @(0,1,2 | ForEach-Object { [math]::Round($maximum[$_] - $minimum[$_], 4) })
            $report += [pscustomobject]@{ id=$id; cubes=$plan.cubes.Count; actual_size=$size; uv_in_bounds=$true }
            $graphics.DrawString($id, $font, [Drawing.Brushes]::White, ($index*360 + 35), 42)
            $graphics.DrawString(($size -join ' x '), $smallFont, [Drawing.Brushes]::LightCyan, ($index*360 + 50), 68)
        } finally { $opaque.Dispose(); $texture.Dispose() }
    }
    $graphics.DrawString('TOP: FRONT  |  BOTTOM: THREE-QUARTER  |  SAME GEOMETRIC SCALE', $smallFont, [Drawing.Brushes]::White, 15, 825)
    $sheet.Save((Join-Path $PSScriptRoot 'models-preview.png'), [Drawing.Imaging.ImageFormat]::Png)
} finally { $smallFont.Dispose(); $font.Dispose(); $graphics.Dispose(); $sheet.Dispose() }
$report | ConvertTo-Json -Depth 6
