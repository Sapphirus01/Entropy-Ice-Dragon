"""Recolor the 23 registered food and ingredient item textures, pixel for pixel.

Run with Python/Pillow: python recolor.py --preview, inspect comparison.png, then
python recolor.py --apply. A later run always starts from the immutable backup.
"""

from __future__ import annotations

import argparse
import colorsys
import hashlib
import json
import shutil
from pathlib import Path

from PIL import Image, ImageDraw


HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
ITEMS = ROOT / "src/main/resources/assets/entropy_ice_dragon/textures/item"
BACKUP = HERE / "backup"

# EIDItems: 3 ingredients + berry seeds + 19 foods (including the berry itself).
IDS = (
    "absolute_zero_platter", "arcane_ice_pudding", "chaos_crystal_candy",
    "condensed_mana_ice_crystal", "core_stabilizer_tart", "crystalline_mint",
    "crystalline_mint_cake", "dual_phase_cup", "echo_ice_marrow",
    "echo_marrow_soup", "entropy_frost_berry", "entropy_frost_berry_seeds",
    "entropy_ice_dragon_treat", "frost_berry_fish", "frost_honey",
    "golden_scale_crisp",
    "mana_frost_cookie", "ordered_snow_jelly", "rift_pepper_skewer",
    "thermal_seal_jelly", "timeline_sorbet", "unstable_core_feast",
    "void_berry_pie",
)

# Each family retains an edible identity; the same restrained hue rules tie
# existing dishes to the newer cobalt/cyan items.
MINT = {"crystalline_mint", "crystalline_mint_cake", "entropy_frost_berry_seeds"}
BERRY = {"entropy_frost_berry", "void_berry_pie", "unstable_core_feast", "frost_berry_fish"}
CHAOS = {"chaos_crystal_candy", "dual_phase_cup", "unstable_core_feast"}
PEPPER = {"rift_pepper_skewer", "thermal_seal_jelly"}


def sha256(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def recolor(rgb: tuple[int, int, int], name: str) -> tuple[int, int, int]:
    h, s, v = colorsys.rgb_to_hsv(*(channel / 255 for channel in rgb))
    degrees = h * 360
    if s < 0.10:
        # Snow and icing share a quiet ice tint; source value stays unchanged.
        degrees, s = 208, 0.12 if v >= 0.45 else 0.18
    elif (name in PEPPER and (degrees >= 320 or degrees < 15)) or 345 <= degrees or degrees < 15:
        # Pepper and warm jelly stay recognizable, but lose neon reds.
        degrees, s = (350 if name in PEPPER else 277), min(s, 0.72 if name in PEPPER else 0.68)
    elif degrees < 70:
        # Pastry, bowl wood, honey, and vessel gold keep a muted food warmth.
        degrees, s = 34, min(max(s * 0.79, 0.22), 0.67 if name == "thermal_seal_jelly" else 0.58)
    elif degrees < 175:
        # Leaf and mint remain green-teal rather than becoming blue crystals.
        degrees = 158 if name in MINT else 166
        s = min(max(s * 0.79, 0.28), 0.58)
    elif degrees < 207:
        degrees, s = 195, min(max(s * 0.82, 0.35), 0.72)
    elif degrees < 255:
        degrees = 218 if degrees >= 230 else 210
        s = min(max(s * 0.83, 0.38), 0.76)
    elif degrees < 345:
        # Violet is an accent for berries and high-entropy dishes.
        degrees = 275 if name in BERRY | CHAOS else 263
        s = min(max(s * 0.75, 0.28), 0.63)
    r, g, b = colorsys.hsv_to_rgb(degrees / 360, s, v)
    return tuple(round(channel * 255) for channel in (r, g, b))


def render_tiles(images: dict[str, Image.Image], title: str) -> Image.Image:
    tile_w, tile_h, columns = 180, 172, 6
    rows = (len(IDS) + columns - 1) // columns
    sheet = Image.new("RGB", (tile_w * columns, tile_h * rows + 30), "#252b37")
    draw = ImageDraw.Draw(sheet)
    draw.text((10, 7), title, fill="#f1f5fa")
    for index, name in enumerate(IDS):
        x, y = index % columns * tile_w, index // columns * tile_h + 30
        enlarged = images[name].resize((128, 128), Image.Resampling.NEAREST)
        sheet.paste(enlarged, (x + 26, y + 3), enlarged)
        draw.text((x + 5, y + 137), name, fill="#e2e8ef")
    return sheet


def main(apply: bool) -> None:
    BACKUP.mkdir(parents=True, exist_ok=True)
    before: dict[str, Image.Image] = {}
    after: dict[str, Image.Image] = {}
    rows = []
    for name in IDS:
        current_path = ITEMS / f"{name}.png"
        backup_path = BACKUP / current_path.name
        if not backup_path.exists():
            shutil.copy2(current_path, backup_path)
        source = Image.open(backup_path).convert("RGBA")
        if source.size != (16, 16):
            raise ValueError(f"{name}: expected 16x16, got {source.size}")
        pixels = []
        for r, g, b, a in source.get_flattened_data():
            pixels.append((*recolor((r, g, b), name), a) if a else (r, g, b, a))
        changed = source.copy()
        changed.putdata(pixels)
        original_pixels = list(source.get_flattened_data())
        changed_pixels = list(changed.get_flattened_data())
        alpha_ok = all(a[3] == b[3] for a, b in zip(original_pixels, changed_pixels))
        value_ok = all(
            a[3] == 0 or max(a[:3]) == max(b[:3])
            for a, b in zip(original_pixels, changed_pixels)
        )
        if not alpha_ok or not value_ok:
            raise AssertionError(f"{name}: alpha or brightness invariant failed")
        changed_count = sum(a != b for a, b in zip(original_pixels, changed_pixels))
        if changed_count == 0:
            raise AssertionError(f"{name}: no recoloring took place")
        before[name], after[name] = source, changed
        rows.append({
            "name": name,
            "backup": str(backup_path.relative_to(ROOT)).replace("\\", "/"),
            "source_sha256": sha256(backup_path),
            "size": list(source.size),
            "alpha_identical": alpha_ok,
            "nontransparent_mask_identical": all(
                (a[3] > 0) == (b[3] > 0)
                for a, b in zip(original_pixels, changed_pixels)
            ),
            "pixel_brightness_max_identical": value_ok,
            "changed_pixels": changed_count,
        })

    if apply:
        # No unrecorded third-party edit may be overwritten.
        for row in rows:
            current_path = ITEMS / f"{row['name']}.png"
            actual = Image.open(current_path).convert("RGBA")
            if sha256(current_path) != row["source_sha256"] and actual.tobytes() != after[row["name"]].tobytes():
                raise RuntimeError(f"{row['name']}: current file differs from backup")
        for row in rows:
            current_path = ITEMS / f"{row['name']}.png"
            if sha256(current_path) == row["source_sha256"]:
                after[row["name"]].save(current_path)
            row["output_sha256"] = sha256(current_path)
            actual = Image.open(current_path).convert("RGBA")
            original = before[row["name"]]
            row["readback_alpha_identical"] = (
                actual.getchannel("A").tobytes() == original.getchannel("A").tobytes()
            )
            row["readback_size_identical"] = actual.size == original.size
            row["readback_pixels_identical"] = actual.tobytes() == after[row["name"]].tobytes()
            if not (row["readback_alpha_identical"] and row["readback_size_identical"] and row["readback_pixels_identical"]):
                raise AssertionError(f"{row['name']}: readback check failed")
            after[row["name"]] = actual

    before_sheet = render_tiles(before, "Before: formal food / ingredient item textures")
    after_sheet = render_tiles(after, "After: formal food / ingredient item textures" if apply else "After: palette harmony preview")
    before_sheet.save(HERE / "before.png")
    after_sheet.save(HERE / "after.png")
    comparison = Image.new("RGB", (before_sheet.width * 2, before_sheet.height), "#252b37")
    comparison.paste(before_sheet, (0, 0))
    comparison.paste(after_sheet, (before_sheet.width, 0))
    comparison.save(HERE / "comparison.png")
    (HERE / "manifest.json").write_text(json.dumps({
        "applied": apply,
        "scope": "23 registered food and ingredient item textures only",
        "method": "deterministic HSV hue/saturation mapping; preserve each pixel's alpha and maximum RGB channel",
        "items": rows,
    }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"{'Applied' if apply else 'Previewed'} {len(rows)} textures; alpha, mask and brightness checks passed")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--apply", action="store_true")
    parser.add_argument("--preview", action="store_true")
    args = parser.parse_args()
    if args.apply == args.preview:
        parser.error("choose exactly one of --preview or --apply")
    main(args.apply)
