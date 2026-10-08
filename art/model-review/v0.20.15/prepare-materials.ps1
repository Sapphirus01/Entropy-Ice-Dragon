Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..')).Path
$assets = Join-Path $projectRoot 'src\main\resources\assets\entropy_ice_dragon'
$materials = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'material-generation.json') -Raw -Encoding UTF8 | ConvertFrom-Json
foreach ($material in $materials) {
    if ($material.id -notin @('entropy_ice_scale','entropy_icicle','entropy_chaos_icicle')) { throw 'Unexpected material target' }
    $source = [Drawing.Bitmap]::FromFile($material.generated_path)
    $small = [Drawing.Bitmap]::new(32, 32)
    try {
        # Mechanical nearest-neighbor sampling of imagegen artwork. Keep crystal translucency.
        for ($y=0; $y -lt 32; $y++) { for ($x=0; $x -lt 32; $x++) {
            $p=$source.GetPixel([int][math]::Floor(($x+0.5)*$source.Width/32), [int][math]::Floor(($y+0.5)*$source.Height/32))
            $small.SetPixel($x,$y,[Drawing.Color]::FromArgb(216,$p.R,$p.G,$p.B))
        } }
        $itemPath=Join-Path $assets "textures\item\$($material.id).png"
        $small.Save($itemPath,[Drawing.Imaging.ImageFormat]::Png)
        Copy-Item -LiteralPath $itemPath -Destination (Join-Path $PSScriptRoot "$($material.id)\textures\material.png")
        if ($material.id -ne 'entropy_ice_scale') {
            $large=[Drawing.Bitmap]::new(64,64)
            try {
                for($y=0; $y -lt 64; $y++) { for($x=0; $x -lt 64; $x++) {
                    $large.SetPixel($x,$y,$small.GetPixel([int][math]::Floor($x/2),[int][math]::Floor($y/2)))
                } }
                $large.Save((Join-Path $assets "textures\entity\entropy_icicle\$($material.id).png"),[Drawing.Imaging.ImageFormat]::Png)
            } finally { $large.Dispose() }
        }
    } finally { $small.Dispose(); $source.Dispose() }
}
Write-Output 'Saved three item materials and two 64x64 projectile atlases.'
