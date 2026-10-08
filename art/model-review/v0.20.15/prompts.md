# Imagegen prompts

Mode: built-in image_gen, one original redraw per asset. Food subjects are enumerated in food-generation.json; replace the frost-berry subject below for each item. Output is mechanically sampled onto an actual 16x16 grid, with binary alpha and at most 12 colors.

```text
Use case: stylized-concept. Production Minecraft Java inventory food sprite, frost berries. Make NEW original pixel artwork matching vanilla Minecraft 16x16 sweet_berries/cookie/pumpkin_pie icon visual grammar. Subject: a little cluster of three chunky frost-blue edible berries on a tiny muted teal stem, pale cyan 1-pixel highlights and deep indigo shaded lower edges. Single icon, transparent background. CRITICAL: draw in a STRICT logical 16 BY 16 PIXEL GRID, exactly 16 cells across the entire square canvas; each logical pixel an equal sized large flat square block. Render this 16x16 sprite at 1024x1024 by NEAREST NEIGHBOR enlargement (64px per logical pixel). Only 10 flat opaque colors total, no subdivisions inside cells, no smaller pixels, no antialiasing, no soft alpha, no glow, no gradients, no high-resolution details. The sprite fits x2..13 y2..13, one pixel margin minimum, sparse one-pixel highlights, top-left lighting, jagged stepped silhouette, no black border, no text, no display frame, no checkerboard pattern, no extra fragments. Genuinely transparent alpha background. Needs to remain readable when reduced directly to actual 16x16 pixels.
```

Model material edit prompts and output paths are recorded separately in material-generation.json. The existing texture was supplied as the edit target; model geometry was authored as editable cube plans, not inferred from an AI-rendered model picture.
