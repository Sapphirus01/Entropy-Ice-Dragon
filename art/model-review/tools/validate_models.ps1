param(
    [Parameter(Mandatory = $false)]
    [string]$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..\..")).Path,
    [Parameter(Mandatory = $false)]
    [string]$ArchiveRoot
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

$Errors = [Collections.Generic.List[string]]::new()
$ResourceRoot = Join-Path $ProjectRoot "src\main\resources\assets\entropy_ice_dragon"
if ([string]::IsNullOrWhiteSpace($ArchiveRoot)) {
    $ArchiveRoot = Join-Path $ProjectRoot "art\model-review\archive\production_stability_a87bcae_2026-08-25_r4"
}
New-Item -ItemType Directory -Path $ArchiveRoot -Force | Out-Null

$ItemModels = @("entropy_icicle", "entropy_chaos_icicle", "entropy_ice_scale", "entropy_order_fragment")
$ParsedModels = @{}
foreach ($id in $ItemModels) {
    $path = Join-Path $ResourceRoot "models\item\$id.json"
    try {
        $json = [IO.File]::ReadAllText($path) | ConvertFrom-Json
    } catch {
        $Errors.Add("Invalid item model ${id}: $($_.Exception.Message)")
        continue
    }
    $ParsedModels[$id] = $json
    if ($json.render_type -ne 'minecraft:translucent') {
        $Errors.Add("$id does not use the NeoForge translucent item render type")
    }
    $elementsProperty = $json.PSObject.Properties['elements']
    if ($null -eq $elementsProperty) {
        continue
    }
    foreach ($element in @($elementsProperty.Value)) {
        if ($null -eq $element) { continue }
        foreach ($face in @($element.faces.PSObject.Properties.Value)) {
            foreach ($uv in @($face.uv)) {
                if ([double]$uv -lt 0.0 -or [double]$uv -gt 16.0) {
                    $Errors.Add("$id has UV outside 0..16: $uv")
                }
            }
        }
        $rotationProperty = $element.PSObject.Properties['rotation']
        if ($null -ne $rotationProperty -and [double]$rotationProperty.Value.angle -notin @(-45.0, -22.5, 0.0, 22.5, 45.0)) {
            $Errors.Add("$id has unsupported element rotation $($rotationProperty.Value.angle)")
        }
    }
}

function Get-ModelBounds {
    param([Parameter(Mandatory = $true)]$Model)

    $elementsProperty = $Model.PSObject.Properties['elements']
    if ($null -eq $elementsProperty -or @($elementsProperty.Value).Count -eq 0) {
        return $null
    }
    $minimum = @( [double]::PositiveInfinity, [double]::PositiveInfinity, [double]::PositiveInfinity )
    $maximum = @( [double]::NegativeInfinity, [double]::NegativeInfinity, [double]::NegativeInfinity )
    foreach ($element in @($elementsProperty.Value)) {
        for ($axis = 0; $axis -lt 3; $axis++) {
            $minimum[$axis] = [math]::Min($minimum[$axis], [double]$element.from[$axis])
            $maximum[$axis] = [math]::Max($maximum[$axis], [double]$element.to[$axis])
        }
    }
    return [pscustomobject]@{
        Width = $maximum[0] - $minimum[0]
        Height = $maximum[1] - $minimum[1]
        Depth = $maximum[2] - $minimum[2]
    }
}

$icicleItemModel = $ParsedModels['entropy_icicle']
if ($null -eq $icicleItemModel) {
    $Errors.Add("Entropy icicle item model was not parsed")
} else {
    $overridesProperty = $icicleItemModel.PSObject.Properties['overrides']
    $scaleOverride = @(if ($null -eq $overridesProperty) { @() } else {
        $overridesProperty.Value | Where-Object {
            $_.predicate.custom_model_data -eq 1 -and $_.model -eq 'entropy_ice_dragon:item/entropy_ice_scale'
        }
    })
    if ($scaleOverride.Count -ne 1) {
        $Errors.Add("custom_model_data=1 does not resolve entropy_icicle to entropy_ice_scale")
    }
    $fragmentOverride = @(if ($null -eq $overridesProperty) { @() } else {
        $overridesProperty.Value | Where-Object {
            $_.predicate.custom_model_data -eq 2 -and $_.model -eq 'entropy_ice_dragon:item/entropy_order_fragment'
        }
    })
    if ($fragmentOverride.Count -ne 1) {
        $Errors.Add("custom_model_data=2 does not resolve entropy_icicle to entropy_order_fragment")
    }
}

$normalBounds = Get-ModelBounds -Model $ParsedModels['entropy_icicle']
$chaosBounds = Get-ModelBounds -Model $ParsedModels['entropy_chaos_icicle']
if ($null -eq $normalBounds -or $null -eq $chaosBounds) {
    $Errors.Add("Normal and chaos icicles must both own explicit element geometry")
} else {
    if ($normalBounds.Height -ge $chaosBounds.Height) {
        $Errors.Add("Normal icicle is not shorter than the chaos icicle")
    }
    if ($chaosBounds.Width -ge $normalBounds.Width) {
        $Errors.Add("Chaos icicle is not slimmer than the normal icicle")
    }
}

$fragmentBounds = Get-ModelBounds -Model $ParsedModels['entropy_order_fragment']
if ($null -eq $fragmentBounds) {
    $Errors.Add("Order fragment must own explicit short polyhedron geometry")
} elseif ($fragmentBounds.Height -gt 11.0 -or $fragmentBounds.Height -gt $fragmentBounds.Width * 1.75) {
    $Errors.Add("Order fragment is still too long for the approved short-polyhedron silhouette")
}

$Textures = [ordered]@{
    "textures\entity\entropy_icicle\entropy_icicle.png" = @(64, 64)
    "textures\entity\entropy_icicle\entropy_chaos_icicle.png" = @(64, 64)
    "textures\entity\entropy_order_missile\entropy_order_missile.png" = @(64, 64)
    "textures\item\entropy_icicle.png" = @(32, 32)
    "textures\item\entropy_chaos_icicle.png" = @(32, 32)
    "textures\item\entropy_ice_scale.png" = @(32, 32)
    "textures\item\entropy_order_fragment.png" = @(32, 32)
}
foreach ($entry in $Textures.GetEnumerator()) {
    $path = Join-Path $ResourceRoot ([string]$entry.Key)
    if (-not (Test-Path -LiteralPath $path -PathType Leaf)) {
        $Errors.Add("Missing model texture $path")
        continue
    }
    $image = [Drawing.Image]::FromFile($path)
    try {
        if ($image.Width -ne $entry.Value[0] -or $image.Height -ne $entry.Value[1]) {
            $Errors.Add("Wrong model texture dimensions for $($entry.Key): $($image.Width)x$($image.Height)")
        }
    } finally {
        $image.Dispose()
    }

    $bitmap = [Drawing.Bitmap]::FromFile($path)
    try {
        $hasPartialAlpha = $false
        for ($y = 0; $y -lt $bitmap.Height -and -not $hasPartialAlpha; $y++) {
            for ($x = 0; $x -lt $bitmap.Width; $x++) {
                $alpha = $bitmap.GetPixel($x, $y).A
                if ($alpha -gt 0 -and $alpha -lt 255) {
                    $hasPartialAlpha = $true
                    break
                }
            }
        }
        if (-not $hasPartialAlpha) {
            $Errors.Add("Model texture is not semi-transparent: $($entry.Key)")
        }
    } finally {
        $bitmap.Dispose()
    }
}

$scaleTexturePath = Join-Path $ResourceRoot "textures\item\entropy_ice_scale.png"
$scaleBitmap = [Drawing.Bitmap]::FromFile($scaleTexturePath)
try {
    $forbiddenScaleColors = [Collections.Generic.HashSet[string]]::new([StringComparer]::OrdinalIgnoreCase)
    $observedScaleColors = [Collections.Generic.HashSet[string]]::new([StringComparer]::OrdinalIgnoreCase)
    @("E34DEB", "7624C8", "D5A52E") | ForEach-Object { [void]$forbiddenScaleColors.Add($_) }
    for ($y = 0; $y -lt $scaleBitmap.Height; $y++) {
        for ($x = 0; $x -lt $scaleBitmap.Width; $x++) {
            $pixel = $scaleBitmap.GetPixel($x, $y)
            $rgb = "{0:X2}{1:X2}{2:X2}" -f $pixel.R, $pixel.G, $pixel.B
            [void]$observedScaleColors.Add($rgb)
            if ($forbiddenScaleColors.Contains($rgb)) {
                $Errors.Add("Entropy ice scale still contains the retired high-contrast accent #$rgb")
                $x = $scaleBitmap.Width
                $y = $scaleBitmap.Height
            }
        }
    }
    foreach ($requiredColor in @("0758D6", "821ED4")) {
        if (-not $observedScaleColors.Contains($requiredColor)) {
            $Errors.Add("Entropy ice scale is missing the approved saturated color #$requiredColor")
        }
    }
} finally {
    $scaleBitmap.Dispose()
}

$icicleModel = [IO.File]::ReadAllText((Join-Path $ProjectRoot "src\main\java\by\sapphirus\entropy_ice_dragon\entity\client\EntropyIcicleModel.java"))
$missileModel = [IO.File]::ReadAllText((Join-Path $ProjectRoot "src\main\java\by\sapphirus\entropy_ice_dragon\entity\client\EntropyOrderMissileModel.java"))
$icicleRenderer = [IO.File]::ReadAllText((Join-Path $ProjectRoot "src\main\java\by\sapphirus\entropy_ice_dragon\entity\client\EntropyIcicleRenderer.java"))
$missileRenderer = [IO.File]::ReadAllText((Join-Path $ProjectRoot "src\main\java\by\sapphirus\entropy_ice_dragon\entity\client\EntropyOrderMissileRenderer.java"))
$icicleEntity = [IO.File]::ReadAllText((Join-Path $ProjectRoot "src\main\java\by\sapphirus\entropy_ice_dragon\entity\custom\EntropyIcicleEntity.java"))
$orbitingEntity = [IO.File]::ReadAllText((Join-Path $ProjectRoot "src\main\java\by\sapphirus\entropy_ice_dragon\entity\custom\OrbitingEntropyIcicleItemDisplayEntity.java"))
$orbitingRenderer = [IO.File]::ReadAllText((Join-Path $ProjectRoot "src\main\java\by\sapphirus\entropy_ice_dragon\entity\client\OrbitingEntropyIcicleItemDisplayRenderer.java"))
$orderEntity = [IO.File]::ReadAllText((Join-Path $ProjectRoot "src\main\java\by\sapphirus\entropy_ice_dragon\entity\custom\EntropyOrderMissileEntity.java"))
$orderOrbitingEntity = [IO.File]::ReadAllText((Join-Path $ProjectRoot "src\main\java\by\sapphirus\entropy_ice_dragon\entity\custom\OrbitingEntropyOrderMissileItemDisplayEntity.java"))
$orderOrbitingRenderer = [IO.File]::ReadAllText((Join-Path $ProjectRoot "src\main\java\by\sapphirus\entropy_ice_dragon\entity\client\OrbitingEntropyOrderMissileItemDisplayRenderer.java"))
$icicleDamageEvent = [IO.File]::ReadAllText((Join-Path $ProjectRoot "src\main\java\by\sapphirus\entropy_ice_dragon\event\EntropyIcicleDamageEvent.java"))
if ($icicleModel -notmatch 'LayerDefinition\.create\(meshdefinition, 64, 64\)') { $Errors.Add("Icicle layer is not 64x64") }
if ($missileModel -notmatch 'LayerDefinition\.create\(meshdefinition, 64, 64\)') { $Errors.Add("Missile layer is not 64x64") }
if ($icicleRenderer -notmatch 'entropy_chaos_icicle\.png') { $Errors.Add("Chaos icicle texture is not selected by the renderer") }
if ($icicleRenderer -notmatch 'pitch\s*=\s*-Math\.atan2\(direction\.y, horizontalLength\)') { $Errors.Add("Projectile renderer does not use the corrected negative pitch") }
if ($icicleRenderer -notmatch 'NORMAL_LENGTH_SCALE\s*=\s*1\.05F' -or $icicleRenderer -notmatch 'CHAOS_LENGTH_SCALE\s*=\s*1\.30F') { $Errors.Add("Projectile variant proportions are not the approved refined values") }
if ($icicleRenderer -notmatch 'RenderType\.entityTranslucent' -or $missileRenderer -notmatch 'RenderType\.entityTranslucent') { $Errors.Add("Entity projectile models do not use translucent render types") }
if ($icicleEntity -notmatch 'EntityDataSerializers\.VECTOR3' -or $icicleEntity -notmatch 'visualDirection\s*=\s*resolveLaunchDirection\(owner\)' -or $icicleEntity -notmatch 'private boolean launch[\s\S]{0,180}direction\s*=\s*resolveLaunchDirection\(owner\)') { $Errors.Add("Icicles do not track the live crosshair while growing and resolve it again on launch") }
if ($icicleEntity -match 'initialDirection\s*=\s*resolveLaunchDirection\(owner\)') { $Errors.Add("Icicle direction is still frozen during construction") }
if ($icicleDamageEvent -notmatch 'getDirectEntity\(\) instanceof EntropyIcicleEntity' -or $icicleDamageEvent -notmatch 'setInvulnerabilityTicks\(0\)') { $Errors.Add("Entropy icicle projectile and storm-volley i-frame reset was changed or removed") }
if ($orbitingEntity -notmatch 'tangent\s*=\s*axis\.cross\(direction\)' -or $orbitingEntity -notmatch 'newPos\.add\(tangent\.normalize\(\)\)') { $Errors.Add("Orbiting icicles do not face the orbit tangent") }
if ($orbitingEntity -notmatch 'Anchor\.FEET') { $Errors.Add("Orbiting icicle tangent still uses an eye-height-offset anchor") }
if ($orbitingRenderer -notmatch 'MODEL_SCALE\s*=\s*1\.44F') { $Errors.Add("Orbiting icicle renderer is not reduced by 40 percent") }
if ($orbitingRenderer -notmatch 'Axis\.XP\.rotationDegrees\(90\.0F\)') { $Errors.Add("Orbiting item +Y tip is not corrected to the display forward axis") }
if ($orderEntity -notmatch 'new CustomModelData\(2\)' -or $orderEntity -notmatch 'fragmentStack\.copy\(\)') { $Errors.Add("Order missile does not use the dedicated short-fragment model") }
if ($orderOrbitingEntity -notmatch 'FINAL_RADIUS\s*=\s*0\.55' -or $orderOrbitingEntity -notmatch 'easedProgress' -or $orderOrbitingEntity -notmatch 'Anchor\.FEET') { $Errors.Add("Order fragments do not use a smooth nonzero final orbit") }
if ($orderOrbitingEntity -notmatch 'setPos\(orderProjectile\.position\(\)\.add\(direction\.scale\(radius\)\)\)' -or $orderOrbitingEntity -match 'setPos\(projectile\.position\(\)\)') { $Errors.Add("Server tracking position is not aligned with the predicted order-fragment orbit") }
if ($orderOrbitingEntity -notmatch 'tangent\s*=\s*syncedAxis\.cross\(direction\)') { $Errors.Add("Order fragments do not face their orbit tangent") }
if ($orderOrbitingRenderer -notmatch 'Axis\.XP\.rotationDegrees\(90\.0F\)') { $Errors.Add("Order-fragment +Y tip is not corrected to the display forward axis") }

$report = [ordered]@{
    generated_on = (Get-Date).ToString("yyyy-MM-ddTHH:mm:ssK")
    passed = ($Errors.Count -eq 0)
    item_models = $ItemModels.Count
    texture_atlases = $Textures.Count
    projectile_pitch_corrected = ($icicleRenderer -match 'pitch\s*=\s*-Math\.atan2')
    growing_direction_synchronized = ($icicleEntity -match 'visualDirection\s*=\s*resolveLaunchDirection\(owner\)')
    launch_direction_resolved_fresh = ($icicleEntity -match 'private boolean launch[\s\S]{0,180}direction\s*=\s*resolveLaunchDirection\(owner\)')
    icicle_iframe_reset_preserved = ($icicleDamageEvent -match 'setInvulnerabilityTicks\(0\)')
    orbit_scale_ratio = 0.60
    order_fragment_final_radius = 0.55
    order_fragment_server_prediction_aligned = ($orderOrbitingEntity -match 'setPos\(orderProjectile\.position\(\)\.add\(direction\.scale\(radius\)\)\)')
    scale_saturated_cobalt_and_purple = ($observedScaleColors.Contains("0758D6") -and $observedScaleColors.Contains("821ED4"))
    translucent_rendering = ($icicleRenderer -match 'RenderType\.entityTranslucent' -and $missileRenderer -match 'RenderType\.entityTranslucent')
    normal_item_height = if ($null -eq $normalBounds) { $null } else { $normalBounds.Height }
    chaos_item_height = if ($null -eq $chaosBounds) { $null } else { $chaosBounds.Height }
    normal_item_width = if ($null -eq $normalBounds) { $null } else { $normalBounds.Width }
    chaos_item_width = if ($null -eq $chaosBounds) { $null } else { $chaosBounds.Width }
    order_fragment_height = if ($null -eq $fragmentBounds) { $null } else { $fragmentBounds.Height }
    errors = @($Errors)
    build_or_game_run = $false
}
[IO.File]::WriteAllText((Join-Path $ArchiveRoot "static-validation-report.json"), ($report | ConvertTo-Json -Depth 8), [Text.UTF8Encoding]::new($false))
$report | ConvertTo-Json -Depth 8
if ($Errors.Count -ne 0) { exit 1 }
