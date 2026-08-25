param(
    [Parameter(Mandatory = $false)]
    [string]$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..\..")).Path
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

$ReviewRoot = Join-Path $ProjectRoot "art\ui-review"
$ResourceRoot = Join-Path $ProjectRoot "src\main\resources"
$ArchiveRoot = Join-Path $ReviewRoot "archive\production_applied_a87bcae_2026-08-25"
$Errors = [Collections.Generic.List[string]]::new()
$CheckedPng = [Collections.Generic.List[string]]::new()

$AbilityLevels = [ordered]@{
    entropy_order_missile = 4; entropy_reverse_scale = 4; entropy_exile_breath = 1
    natural_entropy_change = 1; entropy_balance_law = 1; entropy_ice_magic = 10
    entropy_ice_core = 7; entropy_to_order = 4; entropy_ice_claw_and_teeth = 4
    entropy_ice_wings = 1; entropy_ice_spin = 1; entropy_ice_avatar = 4
    entropy_ice_timeline = 1; entropy_ice_area = 4; entropy_ice_storm = 1
    entropy_rift_leap = 4; entropy_ice_condensation = 4; entropy_ice_revival = 1
    entropy_ice_power = 1; entropy_ice_tenacity = 1; magic_resistance = 4
    low_entropy_resistance = 4; entropy_chaos_breath = 4
}
$AbilityStyles = @{
    entropy_balance_law = "style_b_crystal"
    entropy_ice_core = "style_a_official"
}
$DefaultStyle = "style_c_temporal"

function Test-Png {
    param([string]$Path, [int]$Width, [int]$Height)
    if (-not (Test-Path -LiteralPath $Path -PathType Leaf)) {
        $Errors.Add("Missing PNG: $Path")
        return
    }
    $bitmap = [Drawing.Bitmap]::new($Path)
    try {
        if ($bitmap.Width -ne $Width -or $bitmap.Height -ne $Height) {
            $Errors.Add("Wrong dimensions: $Path is $($bitmap.Width)x$($bitmap.Height), expected ${Width}x${Height}")
        }
        for ($y = 0; $y -lt $bitmap.Height; $y++) {
            for ($x = 0; $x -lt $bitmap.Width; $x++) {
                $alpha = $bitmap.GetPixel($x, $y).A
                if ($alpha -ne 0 -and $alpha -ne 255) {
                    $Errors.Add("Partial alpha in $Path at $x,$y")
                    return
                }
            }
        }
    } finally {
        $bitmap.Dispose()
    }
    $CheckedPng.Add($Path)
}

foreach ($ability in $AbilityLevels.GetEnumerator()) {
    $id = [string]$ability.Key
    $maximumLevel = [int]$ability.Value
    $style = if ($AbilityStyles.ContainsKey($id)) { $AbilityStyles[$id] } else { $DefaultStyle }
    $jsonPath = Join-Path $ResourceRoot "data\dragonsurvival\dragonsurvival\dragon_ability\$id.json"
    try {
        $json = [IO.File]::ReadAllText($jsonPath) | ConvertFrom-Json
    } catch {
        $Errors.Add("Invalid ability JSON ${jsonPath}: $($_.Exception.Message)")
        continue
    }
    $entries = @($json.icon.texture_entries)
    if ($entries.Count -ne ($maximumLevel + 1)) {
        $Errors.Add("$id has $($entries.Count) icon entries, expected $($maximumLevel + 1)")
    }
    for ($level = 0; $level -le $maximumLevel; $level++) {
        $expectedResource = "entropy_ice_dragon:abilities/${id}_$level"
        $entry = @($entries | Where-Object { [int]$_.from_level -eq $level })
        if ($entry.Count -ne 1 -or [string]$entry[0].texture_resource -ne $expectedResource) {
            $Errors.Add("$id level $level does not map exactly to $expectedResource")
        }
        $production = Join-Path $ResourceRoot "assets\entropy_ice_dragon\textures\gui\sprites\abilities\${id}_$level.png"
        $source = Join-Path $ReviewRoot "$style\${id}_${style}_level_${level}_32x32.png"
        Test-Png -Path $production -Width 32 -Height 32
        if ((Test-Path -LiteralPath $production) -and (Test-Path -LiteralPath $source)) {
            if ((Get-FileHash -LiteralPath $production -Algorithm SHA256).Hash -ne (Get-FileHash -LiteralPath $source -Algorithm SHA256).Hash) {
                $Errors.Add("Installed ability differs from selected source: $id level $level")
            }
        }
    }
}

$EffectIds = @(
    "entropy_ice_scale", "entropy_ice_avatar", "timeline", "entropy_ice_storm",
    "entropy_reduction_area", "entropy_increase_area", "time_stop", "time_slow",
    "time_acceleration", "entropy_ice"
)
foreach ($id in $EffectIds) {
    Test-Png -Path (Join-Path $ResourceRoot "assets\entropy_ice_dragon\textures\mob_effect\$id.png") -Width 18 -Height 18
}

$MiscExpected = [ordered]@{
    "assets\entropy_ice_dragon\textures\gui\custom\mana_icons\entropy_ice\empty.png" = @(9, 9)
    "assets\entropy_ice_dragon\textures\gui\custom\mana_icons\entropy_ice\full.png" = @(9, 9)
    "assets\entropy_ice_dragon\textures\gui\custom\mana_icons\entropy_ice\recovery.png" = @(9, 9)
    "assets\entropy_ice_dragon\textures\gui\custom\mana_icons\entropy_ice\reserved.png" = @(9, 9)
    "assets\entropy_ice_dragon\textures\gui\custom\stage\entropy_ice\point_main.png" = @(8, 16)
    "assets\entropy_ice_dragon\textures\gui\custom\stage\entropy_ice\point_hover.png" = @(8, 16)
    "assets\entropy_ice_dragon\textures\gui\custom\stage\entropy_ice\left_arrow_main.png" = @(12, 16)
    "assets\entropy_ice_dragon\textures\gui\custom\stage\entropy_ice\left_arrow_hover.png" = @(12, 16)
    "assets\entropy_ice_dragon\textures\gui\custom\stage\entropy_ice\right_arrow_main.png" = @(12, 16)
    "assets\entropy_ice_dragon\textures\gui\custom\stage\entropy_ice\right_arrow_hover.png" = @(12, 16)
    "assets\entropy_ice_dragon\textures\gui\custom\food_icons\entropy_ice_food_icons.png" = @(256, 256)
    "assets\entropy_ice_dragon\textures\icons\food_tooltip_icons.png" = @(27, 18)
}
foreach ($entry in $MiscExpected.GetEnumerator()) {
    Test-Png -Path (Join-Path $ResourceRoot ([string]$entry.Key)) -Width $entry.Value[0] -Height $entry.Value[1]
}

$species = [IO.File]::ReadAllText((Join-Path $ResourceRoot "data\dragonsurvival\dragonsurvival\dragon_species\entropy_ice_dragon.json")) | ConvertFrom-Json
if ($species.misc_resources.ability_bar -ne "dragonsurvival:textures/gui/custom/casting_bars/cave/cast_bar.png") {
    $Errors.Add("Excluded ability_bar was changed")
}
if ($species.misc_resources.altar_banner -ne "dragonsurvival:textures/gui/custom/altar/cave/altar_icon.png") {
    $Errors.Add("Excluded altar_banner was changed")
}
if ($species.misc_resources.food_tooltip.font -ne "entropy_ice_dragon:food_tooltip_icon_font") {
    $Errors.Add("Addon-owned food tooltip font is not selected")
}

$report = [ordered]@{
    generated_on = (Get-Date).ToString("yyyy-MM-ddTHH:mm:ssK")
    passed = ($Errors.Count -eq 0)
    ability_families = $AbilityLevels.Count
    expected_ability_png = 94
    checked_png = $CheckedPng.Count
    errors = @($Errors)
    excluded_dragon_assets_unchanged = ($Errors -notcontains "Excluded ability_bar was changed" -and $Errors -notcontains "Excluded altar_banner was changed")
}
$reportPath = Join-Path $ArchiveRoot "installed-validation-report.json"
[IO.File]::WriteAllText($reportPath, ($report | ConvertTo-Json -Depth 8), [Text.UTF8Encoding]::new($false))
$report | ConvertTo-Json -Depth 8
if ($Errors.Count -ne 0) { exit 1 }
