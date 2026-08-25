param(
    [Parameter(Mandatory = $false)]
    [string]$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..\..")).Path
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

$Errors = [Collections.Generic.List[string]]::new()
$ResourceRoot = Join-Path $ProjectRoot "src\main\resources\assets\entropy_ice_dragon"
$ArchiveRoot = Join-Path $ProjectRoot "art\model-review\archive\production_applied_a87bcae_2026-08-25"

$ItemModels = @("entropy_icicle", "entropy_chaos_icicle", "entropy_ice_scale")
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
}

$Textures = [ordered]@{
    "textures\entity\entropy_icicle\entropy_icicle.png" = @(64, 64)
    "textures\entity\entropy_icicle\entropy_chaos_icicle.png" = @(64, 64)
    "textures\entity\entropy_order_missile\entropy_order_missile.png" = @(64, 64)
    "textures\item\entropy_icicle.png" = @(32, 32)
    "textures\item\entropy_chaos_icicle.png" = @(32, 32)
    "textures\item\entropy_ice_scale.png" = @(32, 32)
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
}

$icicleModel = [IO.File]::ReadAllText((Join-Path $ProjectRoot "src\main\java\by\sapphirus\entropy_ice_dragon\entity\client\EntropyIcicleModel.java"))
$missileModel = [IO.File]::ReadAllText((Join-Path $ProjectRoot "src\main\java\by\sapphirus\entropy_ice_dragon\entity\client\EntropyOrderMissileModel.java"))
$icicleRenderer = [IO.File]::ReadAllText((Join-Path $ProjectRoot "src\main\java\by\sapphirus\entropy_ice_dragon\entity\client\EntropyIcicleRenderer.java"))
if ($icicleModel -notmatch 'LayerDefinition\.create\(meshdefinition, 64, 64\)') { $Errors.Add("Icicle layer is not 64x64") }
if ($missileModel -notmatch 'LayerDefinition\.create\(meshdefinition, 64, 64\)') { $Errors.Add("Missile layer is not 64x64") }
if ($icicleRenderer -notmatch 'entropy_chaos_icicle\.png') { $Errors.Add("Chaos icicle texture is not selected by the renderer") }

$report = [ordered]@{
    generated_on = (Get-Date).ToString("yyyy-MM-ddTHH:mm:ssK")
    passed = ($Errors.Count -eq 0)
    item_models = $ItemModels.Count
    texture_atlases = $Textures.Count
    errors = @($Errors)
    build_or_game_run = $false
}
[IO.File]::WriteAllText((Join-Path $ArchiveRoot "static-validation-report.json"), ($report | ConvertTo-Json -Depth 8), [Text.UTF8Encoding]::new($false))
$report | ConvertTo-Json -Depth 8
if ($Errors.Count -ne 0) { exit 1 }
