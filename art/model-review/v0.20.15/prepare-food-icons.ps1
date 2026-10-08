param([Parameter(Mandatory = $true)][string]$Manifest)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
# Mechanical conversion only: nearest-neighbor sampling, binary alpha and 12-color quantization.
# Artwork is supplied by imagegen, not drawn by this script.
Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @'
using System;
using System.Collections.Generic;
using System.Drawing;
public static class FoodPixelGrid {
    public static Bitmap Convert(string path) {
        var result = new Bitmap(16, 16);
        var pixels = new List<Color>();
        using (var source = new Bitmap(path)) {
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                var p = source.GetPixel((int)((x + .5) * source.Width / 16), (int)((y + .5) * source.Height / 16));
                if (p.A >= 128) { result.SetPixel(x, y, Color.FromArgb(255, p.R, p.G, p.B)); pixels.Add(p); }
            }
        }
        if (pixels.Count == 0) throw new InvalidOperationException("Empty icon: " + path);
        var centers = new List<double[]>();
        Color darkest = pixels[0];
        foreach (var p in pixels) if (p.R + p.G + p.B < darkest.R + darkest.G + darkest.B) darkest = p;
        centers.Add(new double[] { darkest.R, darkest.G, darkest.B });
        while (centers.Count < 12) {
            double farthest = 0; Color candidate = pixels[0];
            foreach (var p in pixels) {
                double d = double.MaxValue;
                foreach (var c in centers) d = Math.Min(d, Distance(p, c));
                if (d > farthest) { farthest = d; candidate = p; }
            }
            if (farthest == 0) break;
            centers.Add(new double[] { candidate.R, candidate.G, candidate.B });
        }
        for (int round = 0; round < 12; round++) {
            var sums = new double[centers.Count, 4];
            foreach (var p in pixels) {
                int k = Nearest(p, centers);
                sums[k, 0] += p.R; sums[k, 1] += p.G; sums[k, 2] += p.B; sums[k, 3]++;
            }
            for (int k = 0; k < centers.Count; k++) if (sums[k, 3] > 0)
                for (int j = 0; j < 3; j++) centers[k][j] = sums[k, j] / sums[k, 3];
        }
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            var p = result.GetPixel(x, y); if (p.A == 0) continue;
            var c = centers[Nearest(p, centers)];
            result.SetPixel(x, y, Color.FromArgb(255, (int)Math.Round(c[0]), (int)Math.Round(c[1]), (int)Math.Round(c[2])));
        }
        return result;
    }
    static double Distance(Color p, double[] c) {
        return Math.Pow(p.R - c[0], 2) + Math.Pow(p.G - c[1], 2) + Math.Pow(p.B - c[2], 2);
    }
    static int Nearest(Color p, List<double[]> centers) {
        int best = 0; double distance = double.MaxValue;
        for (int i = 0; i < centers.Count; i++) {
            double d = Distance(p, centers[i]); if (d < distance) { best = i; distance = d; }
        }
        return best;
    }
}
'@

$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..\..')).Path
$items = Get-Content -LiteralPath $Manifest -Raw -Encoding UTF8 | ConvertFrom-Json
$outputDir = Join-Path $projectRoot 'src\main\resources\assets\entropy_ice_dragon\textures\item'
foreach ($item in $items) {
    if ($item.id -notmatch '^[a-z_]+$') { throw 'Invalid item id' }
    $target = Join-Path $outputDir ($item.id + '.png')
    if (-not (Test-Path -LiteralPath $target)) { throw "Expected existing food asset: $target" }
    $bitmap = [FoodPixelGrid]::Convert($item.generated_path)
    try { $bitmap.Save($target, [Drawing.Imaging.ImageFormat]::Png) } finally { $bitmap.Dispose() }
}

$sheet = [Drawing.Bitmap]::new(1100, [int]([math]::Ceiling($items.Count / 5.0) * 210))
$graphics = [Drawing.Graphics]::FromImage($sheet)
$font = [Drawing.Font]::new('Consolas', 9)
try {
    $graphics.Clear([Drawing.ColorTranslator]::FromHtml('#35383E'))
    $graphics.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
    $graphics.PixelOffsetMode = [Drawing.Drawing2D.PixelOffsetMode]::Half
    for ($i = 0; $i -lt $items.Count; $i++) {
        $x = ($i % 5) * 220; $y = [math]::Floor($i / 5) * 210
        $bitmap = [Drawing.Bitmap]::FromFile((Join-Path $outputDir ($items[$i].id + '.png')))
        try {
            $graphics.DrawImage($bitmap, [Drawing.Rectangle]::new($x + 46, $y + 15, 128, 128), 0, 0, 16, 16, [Drawing.GraphicsUnit]::Pixel)
            $graphics.DrawImageUnscaled($bitmap, $x + 102, $y + 150)
            $graphics.DrawString(($items[$i].id -replace '_', ' '), $font, [Drawing.Brushes]::White, [Drawing.RectangleF]::new($x + 8, $y + 172, 205, 35))
        } finally { $bitmap.Dispose() }
    }
    $sheet.Save((Join-Path $PSScriptRoot 'food-icons-preview.png'), [Drawing.Imaging.ImageFormat]::Png)
} finally { $font.Dispose(); $graphics.Dispose(); $sheet.Dispose() }
Write-Output "Converted $($items.Count) food icons; nearest-neighbor contact sheet saved."
