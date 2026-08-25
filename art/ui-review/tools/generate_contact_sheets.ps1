[CmdletBinding()]
param(
    [string]$ReviewRoot,
    [string]$OutputDirectory
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

if (-not $ReviewRoot) { $ReviewRoot = Join-Path $PSScriptRoot ".." }
if (-not $OutputDirectory) { $OutputDirectory = Join-Path $PSScriptRoot "..\contact_sheets" }
$root = (Resolve-Path -LiteralPath $ReviewRoot).Path
$output = [System.IO.Path]::GetFullPath($OutputDirectory)
New-Item -ItemType Directory -Path $output -Force | Out-Null

$styles = [ordered]@{
    style_a_official = "A  OFFICIAL WESTERN"
    style_b_crystal = "B  CRYSTAL DRAGON"
    style_c_temporal = "C  TEMPORAL DRAGON"
    style_d_heraldic = "D  HERALDIC DRAGON"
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

function Get-Scale {
    param([int]$Width, [int]$Height)
    $largest = [Math]::Max($Width, $Height)
    if ($largest -le 9) { return 10 }
    if ($largest -le 20) { return 6 }
    if ($largest -le 32) { return 4 }
    if ($Width -eq 196 -and $Height -eq 47) { return 2 }
    return 1
}

function Draw-Checkerboard {
    param(
        [System.Drawing.Graphics]$Graphics,
        [System.Drawing.Rectangle]$Rectangle,
        [int]$Cell = 8
    )
    $light = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(255, 42, 52, 70))
    $dark = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(255, 27, 34, 49))
    try {
        for ($y = $Rectangle.Y; $y -lt $Rectangle.Bottom; $y += $Cell) {
            for ($x = $Rectangle.X; $x -lt $Rectangle.Right; $x += $Cell) {
                $brush = if ((([int](($x - $Rectangle.X) / $Cell) + [int](($y - $Rectangle.Y) / $Cell)) % 2) -eq 0) { $light } else { $dark }
                $width = [Math]::Min($Cell, $Rectangle.Right - $x)
                $height = [Math]::Min($Cell, $Rectangle.Bottom - $y)
                $Graphics.FillRectangle($brush, $x, $y, $width, $height)
            }
        }
    }
    finally {
        $light.Dispose()
        $dark.Dispose()
    }
}

function Write-FamilySheet {
    param(
        [string]$AssetId,
        [string[]]$StateLabels,
        [scriptblock]$FileNameFor,
        [int]$Width,
        [int]$Height,
        [switch]$AddTopRowZoom
    )
    $scale = Get-Scale $Width $Height
    $labelWidth = 170
    $headerHeight = 34
    $imageWidth = $Width * $scale
    $imageHeight = $Height * $scale
    $zoomWidth = if ($AddTopRowZoom) { 126 * 4 } else { 0 }
    $zoomHeight = if ($AddTopRowZoom) { 9 * 4 } else { 0 }
    $cellWidth = [Math]::Max([Math]::Max(112, $imageWidth + 22), $zoomWidth + 22)
    $cellHeight = $imageHeight + 36 + $(if ($AddTopRowZoom) { $zoomHeight + 22 } else { 0 })
    $sheetWidth = $labelWidth + $cellWidth * $StateLabels.Count
    $sheetHeight = $headerHeight + $cellHeight * $styles.Count
    $sheet = [System.Drawing.Bitmap]::new($sheetWidth, $sheetHeight, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $graphics = [System.Drawing.Graphics]::FromImage($sheet)
    $font = [System.Drawing.Font]::new("Consolas", 11, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
    $smallFont = [System.Drawing.Font]::new("Consolas", 10, [System.Drawing.FontStyle]::Regular, [System.Drawing.GraphicsUnit]::Pixel)
    $textBrush = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(255, 173, 247, 255))
    $mutedBrush = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(255, 134, 182, 203))
    $linePen = [System.Drawing.Pen]::new([System.Drawing.Color]::FromArgb(255, 58, 98, 145), 1)
    try {
        $graphics.Clear([System.Drawing.Color]::FromArgb(255, 5, 10, 29))
        $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
        $graphics.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
        $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
        $graphics.DrawString($AssetId.ToUpperInvariant(), $font, $textBrush, 8, 9)
        for ($column = 0; $column -lt $StateLabels.Count; $column++) {
            $x = $labelWidth + $column * $cellWidth
            $graphics.DrawString($StateLabels[$column].ToUpperInvariant(), $smallFont, $mutedBrush, $x + 7, 11)
            $graphics.DrawLine($linePen, $x, 0, $x, $sheetHeight)
        }
        $row = 0
        foreach ($styleEntry in $styles.GetEnumerator()) {
            $rowY = $headerHeight + $row * $cellHeight
            $graphics.DrawLine($linePen, 0, $rowY, $sheetWidth, $rowY)
            $graphics.DrawString($styleEntry.Value, $font, $textBrush, 8, $rowY + 13)
            for ($column = 0; $column -lt $StateLabels.Count; $column++) {
                $state = $StateLabels[$column]
                $fileName = & $FileNameFor $styleEntry.Key $state
                $filePath = Join-Path (Join-Path $root $styleEntry.Key) $fileName
                if (-not (Test-Path -LiteralPath $filePath)) {
                    throw "Missing contact-sheet input: $filePath"
                }
                $targetX = $labelWidth + $column * $cellWidth + [int](($cellWidth - $imageWidth) / 2)
                $targetY = $rowY + 27
                $target = [System.Drawing.Rectangle]::new($targetX, $targetY, $imageWidth, $imageHeight)
                Draw-Checkerboard $graphics $target ([Math]::Max(4, $scale * 2))
                $source = [System.Drawing.Bitmap]::new($filePath)
                try {
                    $graphics.DrawImage($source, $target, 0, 0, $source.Width, $source.Height, [System.Drawing.GraphicsUnit]::Pixel)
                    if ($AddTopRowZoom) {
                        $zoomX = $labelWidth + $column * $cellWidth + [int](($cellWidth - $zoomWidth) / 2)
                        $zoomY = $targetY + $imageHeight + 16
                        $graphics.DrawString("TOP ROW 14 CELLS x4", $smallFont, $mutedBrush, $zoomX, $zoomY - 13)
                        $zoomTarget = [System.Drawing.Rectangle]::new($zoomX, $zoomY, $zoomWidth, $zoomHeight)
                        Draw-Checkerboard $graphics $zoomTarget 8
                        $graphics.DrawImage($source, $zoomTarget, 0, 0, 126, 9, [System.Drawing.GraphicsUnit]::Pixel)
                    }
                }
                finally { $source.Dispose() }
            }
            $row++
        }
        $graphics.DrawRectangle($linePen, 0, 0, $sheetWidth - 1, $sheetHeight - 1)
        $targetPath = Join-Path $output "${AssetId}_contact_sheet.png"
        $sheet.Save($targetPath, [System.Drawing.Imaging.ImageFormat]::Png)
    }
    finally {
        $linePen.Dispose()
        $mutedBrush.Dispose()
        $textBrush.Dispose()
        $smallFont.Dispose()
        $font.Dispose()
        $graphics.Dispose()
        $sheet.Dispose()
    }
}

foreach ($entry in $abilityLevels.GetEnumerator()) {
    $assetId = $entry.Key
    $states = @(0..$entry.Value | ForEach-Object { "level_$_" })
    Write-FamilySheet $assetId $states {
        param($style, $state)
        $number = $state.Substring(6)
        return "${assetId}_${style}_level_${number}_32x32.png"
    } 32 32
}

foreach ($effect in $effects) {
    $effectId = $effect
    Write-FamilySheet $effectId @("visible") {
        param($style, $state)
        return "${effectId}_${style}_state_visible_18x18.png"
    } 18 18
}

Write-FamilySheet "cast_bar" @("frame") { param($style, $state) "cast_bar_${style}_state_frame_196x47.png" } 196 47
Write-FamilySheet "mana" @("full", "reserved", "recovery", "empty") { param($style, $state) "mana_${style}_state_${state}_9x9.png" } 9 9
Write-FamilySheet "growth_crystal" @("empty", "full") { param($style, $state) "growth_crystal_${style}_state_${state}_8x16.png" } 8 16
Write-FamilySheet "growth_arrow" @("left_main", "left_hover", "right_main", "right_hover") { param($style, $state) "growth_arrow_${style}_${state}_12x16.png" } 12 16
Write-FamilySheet "stage_icons" @("newborn_main", "newborn_hover", "young_main", "young_hover", "adult_main", "adult_hover", "ancient_main", "ancient_hover") { param($style, $state) "stage_icons_${style}_${state}_20x20.png" } 20 20
Write-FamilySheet "altar_banner" @("two_state_sheet") { param($style, $state) "altar_banner_${style}_state_sheet_49x294.png" } 49 294
Write-FamilySheet "food_sprites" @("fixed_atlas") { param($style, $state) "food_sprites_${style}_state_atlas_256x256.png" } 256 256 -AddTopRowZoom
Write-FamilySheet "food_tooltip_icons" @("two_row_sheet") { param($style, $state) "food_tooltip_icons_${style}_state_sheet_27x18.png" } 27 18
Write-FamilySheet "entropy_ice_dragon_soul" @("default") { param($style, $state) "entropy_ice_dragon_soul_${style}_state_default_16x16.png" } 16 16
Write-FamilySheet "entropy_corroded_core" @("concept") { param($style, $state) "entropy_corroded_core_${style}_state_concept_32x32.png" } 32 32

$generated = @(Get-ChildItem -LiteralPath $output -File -Filter "*_contact_sheet.png")
if ($generated.Count -ne 43) {
    throw "Expected 43 contact sheets, generated $($generated.Count)"
}
"Generated $($generated.Count) contact sheets in $output"
