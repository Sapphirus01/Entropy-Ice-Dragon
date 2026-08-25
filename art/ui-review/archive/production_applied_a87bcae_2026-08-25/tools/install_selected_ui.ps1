param(
    [Parameter(Mandatory = $false)]
    [string]$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..\..")).Path
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$ReviewRoot = Join-Path $ProjectRoot "art\ui-review"
$ResourceRoot = Join-Path $ProjectRoot "src\main\resources"
$AbilityDataRoot = Join-Path $ResourceRoot "data\dragonsurvival\dragonsurvival\dragon_ability"
$AbilityTextureRoot = Join-Path $ResourceRoot "assets\entropy_ice_dragon\textures\gui\sprites\abilities"
$MobEffectTextureRoot = Join-Path $ResourceRoot "assets\entropy_ice_dragon\textures\mob_effect"
$ArchiveRoot = Join-Path $ReviewRoot "archive\production_applied_a87bcae_2026-08-25"
$Utf8NoBom = [System.Text.UTF8Encoding]::new($false)

$AbilityLevels = [ordered]@{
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

# The user selected these families explicitly. Everything else uses the temporal
# family so the installed suite keeps one dominant visual language.
$AbilityStyles = @{
    entropy_balance_law  = "style_b_crystal"
    entropy_chaos_breath = "style_c_temporal"
    entropy_ice_core     = "style_a_official"
    entropy_ice_magic    = "style_c_temporal"
    entropy_reverse_scale = "style_c_temporal"
}
$DefaultStyle = "style_c_temporal"

$EffectSources = [ordered]@{
    entropy_ice_scale                = "entropy_ice_scale"
    entropy_ice_avatar_effect        = "entropy_ice_avatar"
    timeline_effect                  = "timeline"
    entropy_ice_storm_effect         = "entropy_ice_storm"
    entropy_reduction_area_effect    = "entropy_reduction_area"
    entropy_increase_area_effect     = "entropy_increase_area"
    time_stop                        = "time_stop"
    time_slow                        = "time_slow"
    time_acceleration                = "time_acceleration"
    entropy_ice                      = "entropy_ice"
}

$MiscCopies = [ordered]@{
    "mana_style_c_temporal_state_empty_9x9.png" = "assets\entropy_ice_dragon\textures\gui\custom\mana_icons\entropy_ice\empty.png"
    "mana_style_c_temporal_state_full_9x9.png" = "assets\entropy_ice_dragon\textures\gui\custom\mana_icons\entropy_ice\full.png"
    "mana_style_c_temporal_state_recovery_9x9.png" = "assets\entropy_ice_dragon\textures\gui\custom\mana_icons\entropy_ice\recovery.png"
    "mana_style_c_temporal_state_reserved_9x9.png" = "assets\entropy_ice_dragon\textures\gui\custom\mana_icons\entropy_ice\reserved.png"
    "growth_crystal_style_c_temporal_state_empty_8x16.png" = "assets\entropy_ice_dragon\textures\gui\custom\stage\entropy_ice\point_main.png"
    "growth_crystal_style_c_temporal_state_full_8x16.png" = "assets\entropy_ice_dragon\textures\gui\custom\stage\entropy_ice\point_hover.png"
    "growth_arrow_style_c_temporal_left_main_12x16.png" = "assets\entropy_ice_dragon\textures\gui\custom\stage\entropy_ice\left_arrow_main.png"
    "growth_arrow_style_c_temporal_left_hover_12x16.png" = "assets\entropy_ice_dragon\textures\gui\custom\stage\entropy_ice\left_arrow_hover.png"
    "growth_arrow_style_c_temporal_right_main_12x16.png" = "assets\entropy_ice_dragon\textures\gui\custom\stage\entropy_ice\right_arrow_main.png"
    "growth_arrow_style_c_temporal_right_hover_12x16.png" = "assets\entropy_ice_dragon\textures\gui\custom\stage\entropy_ice\right_arrow_hover.png"
    "food_sprites_style_c_temporal_state_atlas_256x256.png" = "assets\entropy_ice_dragon\textures\gui\custom\food_icons\entropy_ice_food_icons.png"
    "food_tooltip_icons_style_c_temporal_state_sheet_27x18.png" = "assets\entropy_ice_dragon\textures\icons\food_tooltip_icons.png"
}

function Copy-SelectedAsset {
    param(
        [Parameter(Mandatory = $true)][string]$Source,
        [Parameter(Mandatory = $true)][string]$Destination,
        [Parameter(Mandatory = $true)][string]$ArchiveCategory
    )

    if (-not (Test-Path -LiteralPath $Source -PathType Leaf)) {
        throw "Missing selected source asset: $Source"
    }
    $destinationDirectory = Split-Path -Parent $Destination
    New-Item -ItemType Directory -Path $destinationDirectory -Force | Out-Null
    Copy-Item -LiteralPath $Source -Destination $Destination -Force

    $archiveDirectory = Join-Path $ArchiveRoot "selected_sources\$ArchiveCategory"
    New-Item -ItemType Directory -Path $archiveDirectory -Force | Out-Null
    Copy-Item -LiteralPath $Source -Destination (Join-Path $archiveDirectory (Split-Path -Leaf $Source)) -Force
}

function Set-AbilityIconEntries {
    param(
        [Parameter(Mandatory = $true)][string]$AbilityId,
        [Parameter(Mandatory = $true)][int]$MaximumLevel
    )

    $abilityPath = Join-Path $AbilityDataRoot "$AbilityId.json"
    $content = [IO.File]::ReadAllText($abilityPath)
    $lines = [Collections.Generic.List[string]]::new()
    $lines.Add('    "icon": {')
    $lines.Add('        "texture_entries": [')
    for ($level = 0; $level -le $MaximumLevel; $level++) {
        $lines.Add('            {')
        $lines.Add("                `"from_level`": $level,")
        $lines.Add("                `"texture_resource`": `"entropy_ice_dragon:abilities/${AbilityId}_$level`"")
        if ($level -lt $MaximumLevel) {
            $lines.Add('            },')
        } else {
            $lines.Add('            }')
        }
    }
    $lines.Add('        ]')
    $lines.Add('    }')
    $replacement = [string]::Join([Environment]::NewLine, $lines)
    $pattern = '(?ms)^[ \t]*"icon"\s*:\s*\{\s*"texture_entries"\s*:\s*\[.*?^[ \t]*\]\s*^[ \t]*\}'
    $regex = [regex]::new($pattern)
    $matches = $regex.Matches($content)
    if ($matches.Count -ne 1) {
        throw "Expected exactly one icon block in $abilityPath, found $($matches.Count)."
    }
    $updated = $regex.Replace($content, [Text.RegularExpressions.MatchEvaluator]{ param($match) $replacement }, 1)
    [IO.File]::WriteAllText($abilityPath, $updated, $Utf8NoBom)
}

New-Item -ItemType Directory -Path $AbilityTextureRoot, $MobEffectTextureRoot, $ArchiveRoot -Force | Out-Null

foreach ($entry in $AbilityLevels.GetEnumerator()) {
    $abilityId = [string]$entry.Key
    $maximumLevel = [int]$entry.Value
    $style = if ($AbilityStyles.ContainsKey($abilityId)) { $AbilityStyles[$abilityId] } else { $DefaultStyle }
    for ($level = 0; $level -le $maximumLevel; $level++) {
        $sourceName = "${abilityId}_${style}_level_${level}_32x32.png"
        $source = Join-Path (Join-Path $ReviewRoot $style) $sourceName
        $destination = Join-Path $AbilityTextureRoot "${abilityId}_${level}.png"
        Copy-SelectedAsset -Source $source -Destination $destination -ArchiveCategory "abilities"
    }
    Set-AbilityIconEntries -AbilityId $abilityId -MaximumLevel $maximumLevel
}

foreach ($entry in $EffectSources.GetEnumerator()) {
    $sourceId = [string]$entry.Key
    $destinationId = [string]$entry.Value
    $sourceName = "${sourceId}_style_c_temporal_state_visible_18x18.png"
    $source = Join-Path (Join-Path $ReviewRoot $DefaultStyle) $sourceName
    $destination = Join-Path $MobEffectTextureRoot "${destinationId}.png"
    Copy-SelectedAsset -Source $source -Destination $destination -ArchiveCategory "mob_effects"
}

foreach ($entry in $MiscCopies.GetEnumerator()) {
    $source = Join-Path (Join-Path $ReviewRoot $DefaultStyle) ([string]$entry.Key)
    $destination = Join-Path $ResourceRoot ([string]$entry.Value)
    Copy-SelectedAsset -Source $source -Destination $destination -ArchiveCategory "misc"
}

# The selected corroded-core image currently has no honest DS 2.0.51 consumer.
# Preserve it as an approved deferred asset without inventing a gameplay penalty.
$corrodedSource = Join-Path (Join-Path $ReviewRoot "style_b_crystal") "entropy_corroded_core_style_b_crystal_state_concept_32x32.png"
$deferredDirectory = Join-Path $ArchiveRoot "deferred_no_consumer"
New-Item -ItemType Directory -Path $deferredDirectory -Force | Out-Null
Copy-Item -LiteralPath $corrodedSource -Destination (Join-Path $deferredDirectory (Split-Path -Leaf $corrodedSource)) -Force

$hashLines = Get-ChildItem -LiteralPath $ReviewRoot -File -Recurse |
    Where-Object { $_.FullName -notlike "$ArchiveRoot*" } |
    Sort-Object FullName |
    ForEach-Object {
        $projectPrefix = $ProjectRoot.TrimEnd('\') + '\'
        $relative = $_.FullName.Substring($projectPrefix.Length).Replace('\', '/')
        $hash = (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
        "$hash  $relative"
    }
[IO.File]::WriteAllLines((Join-Path $ArchiveRoot "all_candidate_assets.sha256"), $hashLines, $Utf8NoBom)

Write-Output "Installed $($AbilityLevels.Count) ability families, $($EffectSources.Count) visible effect icons, and $($MiscCopies.Count) non-dragon misc UI assets."
