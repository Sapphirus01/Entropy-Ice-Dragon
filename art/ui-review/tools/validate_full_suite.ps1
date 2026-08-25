[CmdletBinding()]
param(
    [string]$ReviewRoot,
    [string]$ReportPath,
    [string[]]$StyleFilter
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

if (-not $ReviewRoot) { $ReviewRoot = Join-Path $PSScriptRoot ".." }
$root = (Resolve-Path -LiteralPath $ReviewRoot).Path
$allStyles = @(
    "style_a_official",
    "style_b_crystal",
    "style_c_temporal",
    "style_d_heraldic"
)
$styles = if ($StyleFilter) {
    foreach ($style in $StyleFilter) {
        if ($allStyles -notcontains $style) { throw "Unknown style filter: $style" }
        $style
    }
} else {
    $allStyles
}

$abilityLevels = [ordered]@{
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

$effects = @(
    "entropy_ice_scale",
    "entropy_ice_avatar_effect",
    "timeline_effect",
    "entropy_ice_storm_effect",
    "entropy_reduction_area_effect",
    "entropy_increase_area_effect",
    "time_stop",
    "time_slow",
    "time_acceleration",
    "entropy_ice"
)

# Per-style antique-gold tokens. Identity checks intentionally sample only transparent-backed
# dragon art (or the coloured banner half) so dark ability backgrounds cannot dilute the ratio.
$styleGoldKeys = @{
    style_a_official = @("FF806239", "FFB78B43")
    style_b_crystal  = @("FF806239", "FFB78B43", "FFBA923B")
    style_c_temporal = @("FF806239", "FFB78B43", "FFD6B25C")
    style_d_heraldic = @("FF806239", "FFC99A48", "FFF0C56A")
}

function Add-Expected {
    param(
        [hashtable]$Map,
        [string]$Name,
        [int]$Width,
        [int]$Height,
        [string]$Family
    )
    $Map[$Name] = [ordered]@{
        width = $Width
        height = $Height
        family = $Family
    }
}

function Get-ExpectedFiles {
    param([string]$Style)
    $map = @{}
    foreach ($entry in $abilityLevels.GetEnumerator()) {
        for ($level = 0; $level -le $entry.Value; $level++) {
            Add-Expected $map "$($entry.Key)_${Style}_level_${level}_32x32.png" 32 32 "ability"
        }
    }
    foreach ($effect in $effects) {
        Add-Expected $map "${effect}_${Style}_state_visible_18x18.png" 18 18 "effect"
    }
    Add-Expected $map "cast_bar_${Style}_state_frame_196x47.png" 196 47 "cast_bar"
    foreach ($state in @("full", "reserved", "recovery", "empty")) {
        Add-Expected $map "mana_${Style}_state_${state}_9x9.png" 9 9 "mana"
    }
    foreach ($state in @("empty", "full")) {
        Add-Expected $map "growth_crystal_${Style}_state_${state}_8x16.png" 8 16 "growth_crystal"
    }
    foreach ($state in @("left_main", "left_hover", "right_main", "right_hover")) {
        Add-Expected $map "growth_arrow_${Style}_${state}_12x16.png" 12 16 "growth_arrow"
    }
    foreach ($stage in @("newborn", "young", "adult", "ancient")) {
        foreach ($state in @("main", "hover")) {
            Add-Expected $map "stage_icons_${Style}_${stage}_${state}_20x20.png" 20 20 "stage_icons"
        }
    }
    Add-Expected $map "altar_banner_${Style}_state_sheet_49x294.png" 49 294 "altar_banner"
    Add-Expected $map "food_sprites_${Style}_state_atlas_256x256.png" 256 256 "food_sprites"
    Add-Expected $map "food_tooltip_icons_${Style}_state_sheet_27x18.png" 27 18 "food_tooltip_icons"
    Add-Expected $map "entropy_ice_dragon_soul_${Style}_state_default_16x16.png" 16 16 "soul"
    Add-Expected $map "entropy_corroded_core_${Style}_state_concept_32x32.png" 32 32 "penalty"
    return $map
}

function Get-PixelKey {
    param([System.Drawing.Color]$Color)
    return "{0:X2}{1:X2}{2:X2}{3:X2}" -f $Color.A, $Color.R, $Color.G, $Color.B
}

function Get-ForegroundMask {
    param([System.Drawing.Bitmap]$Bitmap)
    $colorCounts = @{}
    for ($y = 0; $y -lt $Bitmap.Height; $y++) {
    for ($x = 0; $x -lt $Bitmap.Width; $x++) {
            $key = Get-PixelKey $Bitmap.GetPixel($x, $y)
            $colorCounts[$key] = 1 + [int]$colorCounts[$key]
        }
    }
    $background = @($colorCounts.GetEnumerator() | Sort-Object Value -Descending | Select-Object -First 3 -ExpandProperty Key)
    $mask = New-Object bool[] ($Bitmap.Width * $Bitmap.Height)
    for ($y = 0; $y -lt $Bitmap.Height; $y++) {
        for ($x = 0; $x -lt $Bitmap.Width; $x++) {
            $pixel = $Bitmap.GetPixel($x, $y)
            $key = Get-PixelKey $pixel
            $mask[$y * $Bitmap.Width + $x] = $pixel.A -gt 0 -and $background -notcontains $key
        }
    }
    return $mask
}

function Compare-LevelFrames {
    param(
        [string]$PreviousPath,
        [string]$CurrentPath,
        [int]$MaxLevel
    )
    $previous = [System.Drawing.Bitmap]::new($PreviousPath)
    $current = [System.Drawing.Bitmap]::new($CurrentPath)
    try {
        $rawDelta = 0
        for ($y = 0; $y -lt $previous.Height; $y++) {
            for ($x = 0; $x -lt $previous.Width; $x++) {
                if ($previous.GetPixel($x, $y).ToArgb() -ne $current.GetPixel($x, $y).ToArgb()) {
                    $rawDelta++
                }
            }
        }
        $previousMask = Get-ForegroundMask $previous
        $currentMask = Get-ForegroundMask $current
        $shapeDelta = 0
        for ($index = 0; $index -lt $previousMask.Length; $index++) {
            if ($previousMask[$index] -ne $currentMask[$index]) { $shapeDelta++ }
        }
        $minimumShapeDelta = if ($MaxLevel -le 1) { 20 } elseif ($MaxLevel -le 4) { 12 } else { 8 }
        return [ordered]@{
            raw_pixel_delta = $rawDelta
            shape_mask_delta = $shapeDelta
            minimum_shape_delta = $minimumShapeDelta
            passed = ($rawDelta -ge 40 -and $shapeDelta -ge $minimumShapeDelta)
        }
    }
    finally {
        $previous.Dispose()
        $current.Dispose()
    }
}

function Test-AlphaMatch {
    param(
        [string]$FirstPath,
        [string]$SecondPath
    )
    $first = [System.Drawing.Bitmap]::new($FirstPath)
    $second = [System.Drawing.Bitmap]::new($SecondPath)
    try {
        if ($first.Width -ne $second.Width -or $first.Height -ne $second.Height) { return $false }
        for ($y = 0; $y -lt $first.Height; $y++) {
            for ($x = 0; $x -lt $first.Width; $x++) {
                if ($first.GetPixel($x, $y).A -ne $second.GetPixel($x, $y).A) { return $false }
            }
        }
        return $true
    }
    finally {
        $first.Dispose()
        $second.Dispose()
    }
}

function Measure-IdentityGold {
    param(
        [string]$Path,
        [string[]]$GoldKeys,
        [int]$StartY = 0,
        [int]$EndY = -1
    )
    $bitmap = [System.Drawing.Bitmap]::new($Path)
    try {
        if ($EndY -lt 0 -or $EndY -ge $bitmap.Height) { $EndY = $bitmap.Height - 1 }
        $opaque = 0
        $gold = 0
        for ($y = $StartY; $y -le $EndY; $y++) {
            for ($x = 0; $x -lt $bitmap.Width; $x++) {
                $pixel = $bitmap.GetPixel($x, $y)
                if ($pixel.A -eq 0) { continue }
                $opaque++
                if ($GoldKeys -contains (Get-PixelKey $pixel)) { $gold++ }
            }
        }
        return [ordered]@{
            opaque_pixels = $opaque
            gold_pixels = $gold
            gold_percent = if ($opaque -gt 0) { [Math]::Round(100.0 * $gold / $opaque, 2) } else { 0.0 }
        }
    }
    finally { $bitmap.Dispose() }
}

$errors = [System.Collections.Generic.List[string]]::new()
$warnings = [System.Collections.Generic.List[string]]::new()
$styleReports = @()

foreach ($style in $styles) {
    $stylePath = Join-Path $root $style
    $expected = Get-ExpectedFiles $style
    if (-not (Test-Path -LiteralPath $stylePath)) {
        $errors.Add("Missing style directory: $stylePath")
        continue
    }
    $actual = @(Get-ChildItem -LiteralPath $stylePath -File -Filter "*.png")
    $actualNames = @($actual | Select-Object -ExpandProperty Name)
    foreach ($name in $expected.Keys) {
        if ($actualNames -notcontains $name) { $errors.Add("[$style] Missing $name") }
    }
    foreach ($name in $actualNames) {
        if (-not $expected.ContainsKey($name)) { $errors.Add("[$style] Unexpected PNG $name") }
    }

    $partialAlpha = 0
    $uniqueColors = [System.Collections.Generic.HashSet[string]]::new()
    foreach ($file in $actual) {
        if (-not $expected.ContainsKey($file.Name)) { continue }
        $bytes = [System.IO.File]::ReadAllBytes($file.FullName)
        $signature = @(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        for ($index = 0; $index -lt $signature.Count; $index++) {
            if ($bytes[$index] -ne $signature[$index]) {
                $errors.Add("[$style] Invalid PNG signature: $($file.Name)")
                break
            }
        }
        $bitmap = [System.Drawing.Bitmap]::new($file.FullName)
        try {
            $spec = $expected[$file.Name]
            if ($bitmap.Width -ne $spec.width -or $bitmap.Height -ne $spec.height) {
                $errors.Add("[$style] Wrong dimensions $($file.Name): $($bitmap.Width)x$($bitmap.Height)")
            }
            if ([System.Drawing.Image]::GetPixelFormatSize($bitmap.PixelFormat) -ne 32 -or -not [System.Drawing.Image]::IsAlphaPixelFormat($bitmap.PixelFormat)) {
                $errors.Add("[$style] Not decoded as RGBA8/ARGB32: $($file.Name) ($($bitmap.PixelFormat))")
            }
            $isLevelZero = $file.Name -match "_level_0_32x32\.png$"
            for ($y = 0; $y -lt $bitmap.Height; $y++) {
                for ($x = 0; $x -lt $bitmap.Width; $x++) {
                    $pixel = $bitmap.GetPixel($x, $y)
                    [void]$uniqueColors.Add((Get-PixelKey $pixel))
                    if ($pixel.A -gt 0 -and $pixel.A -lt 255) { $partialAlpha++ }
                    if ($isLevelZero -and $pixel.A -gt 0 -and ($pixel.R -ne $pixel.G -or $pixel.G -ne $pixel.B)) {
                        $errors.Add("[$style] Level 0 is not grayscale: $($file.Name) at $x,$y")
                        $y = $bitmap.Height
                        break
                    }
                }
            }
        }
        finally {
            $bitmap.Dispose()
        }
    }
    if ($partialAlpha -gt 0) { $errors.Add("[$style] Found $partialAlpha partially transparent pixels") }

    $duplicateGroups = @(
        $actual |
            ForEach-Object { [pscustomobject]@{ name = $_.Name; hash = (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash } } |
            Group-Object hash |
            Where-Object Count -gt 1
    )
    foreach ($group in $duplicateGroups) {
        $duplicateNames = @($group.Group | ForEach-Object { $_.name }) -join ", "
        $errors.Add("[$style] Exact duplicate PNG content: $duplicateNames")
    }

    $sequenceReports = @()
    foreach ($entry in $abilityLevels.GetEnumerator()) {
        for ($level = 1; $level -le $entry.Value; $level++) {
            $previous = Join-Path $stylePath "$($entry.Key)_${style}_level_$($level - 1)_32x32.png"
            $current = Join-Path $stylePath "$($entry.Key)_${style}_level_${level}_32x32.png"
            if (-not (Test-Path -LiteralPath $previous) -or -not (Test-Path -LiteralPath $current)) { continue }
            $delta = Compare-LevelFrames $previous $current $entry.Value
            $sequenceReports += [ordered]@{
                ability = $entry.Key
                transition = "$($level - 1)-$level"
                raw_pixel_delta = $delta.raw_pixel_delta
                shape_mask_delta = $delta.shape_mask_delta
                minimum_shape_delta = $delta.minimum_shape_delta
                passed = $delta.passed
            }
            if (-not $delta.passed) {
                $errors.Add("[$style] Weak level delta $($entry.Key) $($level - 1)->${level}: raw=$($delta.raw_pixel_delta), shape=$($delta.shape_mask_delta), required_shape=$($delta.minimum_shape_delta)")
            }
        }
    }

    $castPath = Join-Path $stylePath "cast_bar_${style}_state_frame_196x47.png"
    if (Test-Path -LiteralPath $castPath) {
        $cast = [System.Drawing.Bitmap]::new($castPath)
        try {
            for ($y = 3; $y -lt 39; $y++) {
                for ($x = 78; $x -lt 114; $x++) {
                    if ($cast.GetPixel($x, $y).A -ne 0) {
                        $errors.Add("[$style] Cast center aperture obstructed at $x,$y")
                        $y = 39
                        break
                    }
                }
            }
            $fillColors = [System.Collections.Generic.HashSet[string]]::new()
            for ($y = 41; $y -lt 45; $y++) {
                for ($x = 2; $x -lt 193; $x++) {
                    [void]$fillColors.Add((Get-PixelKey $cast.GetPixel($x, $y)))
                }
            }
            if ($fillColors.Count -gt 1) { $errors.Add("[$style] Cast fill strip is not clear or uniform") }
        }
        finally { $cast.Dispose() }
    }

    $bannerPath = Join-Path $stylePath "altar_banner_${style}_state_sheet_49x294.png"
    if (Test-Path -LiteralPath $bannerPath) {
        $banner = [System.Drawing.Bitmap]::new($bannerPath)
        try {
            for ($y = 0; $y -lt 147; $y++) {
                for ($x = 0; $x -lt 49; $x++) {
                    if ($banner.GetPixel($x, $y).A -ne $banner.GetPixel($x, $y + 147).A) {
                        $errors.Add("[$style] Banner top/bottom alpha anchors differ at $x,$y")
                        $y = 147
                        break
                    }
                }
            }
        }
        finally { $banner.Dispose() }
    }

    foreach ($pair in @(
        @("growth_crystal_${style}_state_empty_8x16.png", "growth_crystal_${style}_state_full_8x16.png"),
        @("growth_arrow_${style}_left_main_12x16.png", "growth_arrow_${style}_left_hover_12x16.png"),
        @("growth_arrow_${style}_right_main_12x16.png", "growth_arrow_${style}_right_hover_12x16.png")
    )) {
        $firstPath = Join-Path $stylePath $pair[0]
        $secondPath = Join-Path $stylePath $pair[1]
        if ((Test-Path -LiteralPath $firstPath) -and (Test-Path -LiteralPath $secondPath) -and -not (Test-AlphaMatch $firstPath $secondPath)) {
            $errors.Add("[$style] State pair alpha anchors differ: $($pair[0]) / $($pair[1])")
        }
    }
    foreach ($stage in @("newborn", "young", "adult", "ancient")) {
        $mainPath = Join-Path $stylePath "stage_icons_${style}_${stage}_main_20x20.png"
        $hoverPath = Join-Path $stylePath "stage_icons_${style}_${stage}_hover_20x20.png"
        if ((Test-Path -LiteralPath $mainPath) -and (Test-Path -LiteralPath $hoverPath) -and -not (Test-AlphaMatch $mainPath $hoverPath)) {
            $errors.Add("[$style] Stage pair alpha anchors differ: $stage")
        }
    }

    $foodContract = [ordered]@{
        slot_opaque_pixels = @()
        outside_top_row_opaque_pixels = 0
        full_half_pairs = @()
    }
    $foodPath = Join-Path $stylePath "food_sprites_${style}_state_atlas_256x256.png"
    if (Test-Path -LiteralPath $foodPath) {
        $food = [System.Drawing.Bitmap]::new($foodPath)
        try {
            $slotCounts = [int[]]::new(14)
            $outside = 0
            for ($y = 0; $y -lt $food.Height; $y++) {
                for ($x = 0; $x -lt $food.Width; $x++) {
                    if ($food.GetPixel($x, $y).A -eq 0) { continue }
                    if ($y -ge 9 -or $x -ge 126) { $outside++; continue }
                    $slotCounts[[Math]::Floor($x / 9)]++
                }
            }
            $foodContract.slot_opaque_pixels = @($slotCounts)
            $foodContract.outside_top_row_opaque_pixels = $outside
            if ($outside -gt 0) {
                $errors.Add("[$style] Food atlas has $outside opaque pixels outside the 14 fixed top-row cells")
            }
            for ($slot = 0; $slot -lt 14; $slot++) {
                if ($slotCounts[$slot] -eq 0) { $errors.Add("[$style] Food atlas fixed cell $slot is empty") }
            }
            foreach ($pair in @(@(4,5), @(6,7), @(8,9), @(10,11))) {
                $pairPassed = $slotCounts[$pair[0]] -gt $slotCounts[$pair[1]]
                $foodContract.full_half_pairs += [ordered]@{
                    full_cell = $pair[0]
                    half_cell = $pair[1]
                    full_opaque_pixels = $slotCounts[$pair[0]]
                    half_opaque_pixels = $slotCounts[$pair[1]]
                    passed = $pairPassed
                }
                if (-not $pairPassed) {
                    $errors.Add("[$style] Food atlas full/half pair $($pair[0])/$($pair[1]) does not visibly deplete")
                }
            }
        }
        finally { $food.Dispose() }
    }

    $identityGold = [ordered]@{}
    $identitySamples = [ordered]@{
        cast_bar = [ordered]@{ path = (Join-Path $stylePath "cast_bar_${style}_state_frame_196x47.png"); start_y = 0; end_y = 39 }
        altar_banner_hover = [ordered]@{ path = (Join-Path $stylePath "altar_banner_${style}_state_sheet_49x294.png"); start_y = 0; end_y = 146 }
        soul = [ordered]@{ path = (Join-Path $stylePath "entropy_ice_dragon_soul_${style}_state_default_16x16.png"); start_y = 0; end_y = 15 }
        ancient_stage_hover = [ordered]@{ path = (Join-Path $stylePath "stage_icons_${style}_ancient_hover_20x20.png"); start_y = 0; end_y = 19 }
    }
    foreach ($sample in $identitySamples.GetEnumerator()) {
        if (-not (Test-Path -LiteralPath $sample.Value.path)) { continue }
        $metric = Measure-IdentityGold $sample.Value.path $styleGoldKeys[$style] $sample.Value.start_y $sample.Value.end_y
        $identityGold[$sample.Key] = $metric
        if ($metric.gold_percent -lt 6.0 -or $metric.gold_percent -gt 14.0) {
            $errors.Add("[$style] $($sample.Key) structural-gold ratio $($metric.gold_percent)% is outside 6-14%")
        }
    }

    $styleReports += [ordered]@{
        style = $style
        expected_png = $expected.Count
        actual_png = $actual.Count
        unique_rgba_colors = $uniqueColors.Count
        partial_alpha_pixels = $partialAlpha
        duplicate_hash_groups = $duplicateGroups.Count
        food_atlas_contract = $foodContract
        identity_gold_metrics = $identityGold
        level_transitions = $sequenceReports
    }
}

$actualPngTotal = 0
foreach ($styleReport in $styleReports) { $actualPngTotal += [int]$styleReport.actual_png }

$allCandidateFiles = @(
    foreach ($style in $styles) {
        $stylePath = Join-Path $root $style
        if (Test-Path -LiteralPath $stylePath) {
            Get-ChildItem -LiteralPath $stylePath -File -Filter "*.png"
        }
    }
)
$crossStyleDuplicateGroups = @(
    $allCandidateFiles |
        ForEach-Object {
            [pscustomobject]@{
                path = $_.FullName.Substring($root.Length).TrimStart('\', '/')
                hash = (Get-FileHash -LiteralPath $_.FullName -Algorithm SHA256).Hash
            }
        } |
        Group-Object hash |
        Where-Object Count -gt 1
)
foreach ($group in $crossStyleDuplicateGroups) {
    $duplicatePaths = @($group.Group | ForEach-Object { $_.path }) -join ", "
    $errors.Add("Cross-style exact duplicate PNG content: $duplicatePaths")
}

$report = [ordered]@{
    schema_version = 2
    review_root = $root
    generated_on = (Get-Date).ToString("yyyy-MM-ddTHH:mm:ssK")
    expected_styles = $styles.Count
    expected_png_per_style = 128
    expected_png_total = 128 * $styles.Count
    actual_png_total = $actualPngTotal
    cross_style_duplicate_hash_groups = $crossStyleDuplicateGroups.Count
    styles = $styleReports
    errors = @($errors)
    warnings = @($warnings)
    passed = ($errors.Count -eq 0)
}

if ($ReportPath) {
    $target = [System.IO.Path]::GetFullPath($ReportPath)
    $report | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath $target -Encoding UTF8
}

$report | ConvertTo-Json -Depth 8
if ($errors.Count -gt 0) { exit 1 }
