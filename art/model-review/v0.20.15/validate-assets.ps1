Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..')).Path
$assets = Join-Path $projectRoot 'src\main\resources\assets\entropy_ice_dragon'
$foods = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'food-generation.json') -Raw -Encoding UTF8 | ConvertFrom-Json
if ($foods.Count -ne 15 -or @($foods.id | Sort-Object -Unique).Count -ne 15) { throw 'Expected 15 unique food ids' }
$foodReport = @()
foreach ($food in $foods) {
    $bitmap = [Drawing.Bitmap]::FromFile((Join-Path $assets "textures\item\$($food.id).png"))
    try {
        if ($bitmap.Width -ne 16 -or $bitmap.Height -ne 16) { throw "Food size: $($food.id)" }
        $colors = [Collections.Generic.HashSet[int]]::new()
        $visible = 0
        for ($y = 0; $y -lt 16; $y++) { for ($x = 0; $x -lt 16; $x++) {
            $p = $bitmap.GetPixel($x,$y)
            if ($p.A -notin @(0,255)) { throw "Soft food alpha: $($food.id)" }
            if ($p.A -eq 255) {
                $visible++; [void]$colors.Add($p.ToArgb())
                if ($x -eq 0 -or $y -eq 0 -or $x -eq 15 -or $y -eq 15) { throw "Missing transparent food margin: $($food.id)" }
            }
        } }
        if ($colors.Count -gt 12 -or $visible -lt 24) { throw "Food palette or occupancy: $($food.id)" }
        $model = Get-Content -LiteralPath (Join-Path $assets "models\item\$($food.id).json") -Raw | ConvertFrom-Json
        if ($model.textures.layer0 -ne "entropy_ice_dragon:item/$($food.id)") { throw "Food texture reference: $($food.id)" }
        $foodReport += [pscustomobject]@{ id=$food.id; size='16x16'; colors=$colors.Count; visible_pixels=$visible; alpha='binary' }
    } finally { $bitmap.Dispose() }
}

foreach ($id in @('entropy_ice_scale','entropy_icicle','entropy_chaos_icicle')) {
    $plan = Get-Content -LiteralPath (Join-Path $PSScriptRoot "$id\plan.json") -Raw | ConvertFrom-Json
    $source = Get-Content -LiteralPath (Join-Path $PSScriptRoot "$id\model.bbmodel") -Raw | ConvertFrom-Json
    $model = Get-Content -LiteralPath (Join-Path $assets "models\item\$id.json") -Raw | ConvertFrom-Json
    if ($source.elements.Count -ne $plan.cubes.Count -or $model.elements.Count -ne $plan.cubes.Count) { throw "Element count mismatch: $id" }
    if ($model.render_type -ne 'minecraft:translucent') { throw "Render type: $id" }
    if (($model.display | ConvertTo-Json -Depth 10 -Compress) -ne ($source.display | ConvertTo-Json -Depth 10 -Compress)) { throw "Display mismatch: $id" }
    for ($i=0; $i -lt $plan.cubes.Count; $i++) {
        $cube=$plan.cubes[$i]; $export=$model.elements[$i]; $bb=$source.elements[$i]
        if ($cube.name -ne $export.name -or $cube.name -ne $bb.name) { throw "Cube name mismatch: $id" }
        for ($a=0; $a -lt 3; $a++) {
            if ($cube.from[$a] -ne $export.from[$a] -or $cube.to[$a] -ne $export.to[$a] -or $cube.from[$a] -ne $bb.from[$a] -or $cube.to[$a] -ne $bb.to[$a]) { throw "Cube bounds mismatch: $id" }
            if ($cube.from[$a] -lt -16 -or $cube.to[$a] -gt 32) { throw "Outside Java model range: $id" }
        }
        foreach ($face in @('north','south','east','west','up','down')) {
            for ($j=0; $j -lt 4; $j++) {
                $uv=$export.faces.$face.uv[$j]
                if ($uv -lt 0 -or $uv -gt 16 -or [math]::Abs($uv*2-$cube.faces.$face.uv[$j]) -gt 0.0002) { throw "UV/export mismatch: $id" }
                if ($bb.faces.$face.uv[$j] -ne $cube.faces.$face.uv[$j]) { throw "BB UV mismatch: $id" }
            }
            if ($bb.faces.$face.texture -ne $source.textures[0].uuid) { throw "BB texture reference: $id" }
        }
        if ($export.PSObject.Properties['rotation']) {
            if ($export.rotation.angle -notin @(-45,-22.5,0,22.5,45)) { throw "Invalid Java rotation: $id" }
        }
    }
    $texturePath=Join-Path $assets "textures\item\$id.png"
    if ((Get-FileHash -LiteralPath $texturePath).Hash -ne (Get-FileHash -LiteralPath (Join-Path $PSScriptRoot "$id\textures\material.png")).Hash) { throw "Source texture differs: $id" }
    $embedded='data:image/png;base64,'+[Convert]::ToBase64String([IO.File]::ReadAllBytes($texturePath))
    if ($source.textures[0].source -ne $embedded) { throw "Embedded texture mismatch: $id" }
    $paths=@($texturePath)
    if ($id -ne 'entropy_ice_scale') { $paths += Join-Path $assets "textures\entity\entropy_icicle\$id.png" }
    foreach ($path in $paths) {
        $bitmap=[Drawing.Bitmap]::FromFile($path)
        try {
            $size=if ($path -match '\\entity\\') {64} else {32}
            if ($bitmap.Width -ne $size -or $bitmap.Height -ne $size) { throw "Material dimensions: $path" }
            if ($bitmap.GetPixel(0,0).A -le 0 -or $bitmap.GetPixel(0,0).A -ge 255) { throw "Expected translucent crystal material: $path" }
        } finally { $bitmap.Dispose() }
    }
}
$normal=Get-Content -LiteralPath (Join-Path $assets 'models\item\entropy_icicle.json') -Raw | ConvertFrom-Json
if ($normal.overrides.Count -ne 2 -or $normal.overrides[0].predicate.custom_model_data -ne 1 -or $normal.overrides[0].model -ne 'entropy_ice_dragon:item/entropy_ice_scale' -or $normal.overrides[1].predicate.custom_model_data -ne 2 -or $normal.overrides[1].model -ne 'entropy_ice_dragon:item/entropy_order_fragment') { throw 'Custom-model overrides changed' }
$java=[IO.File]::ReadAllText((Join-Path $projectRoot 'src\main\java\by\sapphirus\entropy_ice_dragon\entity\client\EntropyIcicleModel.java'))
$boxes=[regex]::Matches($java,'\.texOffs\((\d+),\s*(\d+)\)\s*\.addBox\(([^)]+)\)')
if ($boxes.Count -ne 16) { throw 'Expected 16 projectile boxes' }
foreach($box in $boxes) {
    $numbers=@($box.Groups[3].Value.Split(',') | ForEach-Object { [double]::Parse(($_.Trim() -replace 'F$',''),[Globalization.CultureInfo]::InvariantCulture) })
    $u=[int]$box.Groups[1].Value; $v=[int]$box.Groups[2].Value
    if ($u+2*($numbers[3]+$numbers[5]) -gt 64 -or $v+$numbers[4]+$numbers[5] -gt 64) { throw 'Projectile box UV exceeds 64x64' }
}
[pscustomobject]@{ passed=$true; foods=$foodReport; item_models=3; projectile_boxes=16; blockbench_gui='NOT_RUN'; build_and_game='NOT_RUN' } | ConvertTo-Json -Depth 6
