"""Pack supplied pixels into DS 2.0.51 food slots; this is artwork authoring, not datagen."""
from pathlib import Path
from hashlib import sha256
import json
import shutil
from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
SOURCE = Path("C:/Users/Administrator/Desktop/Assets/Entropy Ice Dragon")
NAMES = {
    "full": "整格饱食度.png",
    "half": "半格饱食度.png",
    "saturation_full": "整格饱和度.png",
    "saturation_half": "半格饱和度.png",
    "saturation_tiny": "一小点饱和度.png",
}
ATLAS = "src/main/resources/assets/entropy_ice_dragon/textures/gui/custom/food_icons/entropy_ice_food_icons.png"
FONT = "src/main/resources/assets/entropy_ice_dragon/textures/icons/food_tooltip_icons.png"
MANIFEST = HERE / "food-implementation.json"


def digest(path):
    return sha256(path.read_bytes()).hexdigest()


def main():
    previous = json.loads(MANIFEST.read_text(encoding="utf-8")) if MANIFEST.exists() else None
    images, sources = {}, []
    for key, name in NAMES.items():
        path = SOURCE / name
        image = Image.open(path).convert("RGBA")
        if image.size != (9, 9):
            raise ValueError(f"Unexpected source dimensions: {name}")
        snapshot = HERE / "sources" / name
        snapshot.parent.mkdir(parents=True, exist_ok=True)
        if snapshot.exists() and digest(snapshot) != digest(path):
            raise ValueError(f"Source changed since first import: {name}")
        if not snapshot.exists():
            shutil.copy2(path, snapshot)
        images[key] = image
        sources.append({"role": key, "path": str(path), "sha256": digest(path)})

    for relative in (ATLAS, FONT):
        path, backup = ROOT / relative, HERE / "before" / relative
        backup.parent.mkdir(parents=True, exist_ok=True)
        if not backup.exists():
            shutil.copy2(path, backup)
        expected = previous["outputs"][relative] if previous else digest(backup)
        if digest(path) != expected:
            raise ValueError(f"Target changed outside this import: {relative}")

    # No separate empty artwork was supplied. Reuse the full icon's RGB and
    # silhouette at quarter alpha so empty cells align with the new half/full art.
    empty = images["full"].copy()
    empty.putalpha(empty.getchannel("A").point(lambda a: round(a * 0.25)))
    atlas = Image.open(HERE / "before" / ATLAS).convert("RGBA")
    if atlas.size != (256, 256):
        raise ValueError("FoodBar's legacy blit expects a 256x256 atlas")
    slots = {
        0: empty,
        9: images["saturation_half"],
        18: images["saturation_tiny"],
        27: images["saturation_full"],
        36: images["full"],
        45: images["half"],
        72: images["full"],
        81: images["half"],
        90: images["full"],
        99: images["half"],
        108: empty,
        117: empty,
    }
    for x, image in slots.items():
        atlas.paste(image, (x, 0))  # No mask: replace RGBA, including transparent pixels.
    atlas.save(ROOT / ATLAS)

    font = Image.open(HERE / "before" / FONT).convert("RGBA")
    if font.size != (27, 18):
        raise ValueError("Unexpected tooltip bitmap font cell layout")
    font.paste(images["full"], (9, 0))             # U+EA02, configured nutrition glyph
    font.paste(images["saturation_full"], (9, 9))  # U+EA05, configured saturation glyph
    font.save(ROOT / FONT)

    report = {
        "sources": sources,
        "atlas_slots": {str(x): role for x, role in {
            0: "empty", 9: "saturation_half", 18: "saturation_tiny", 27: "saturation_full",
            36: "full", 45: "half", 72: "full_hunger", 81: "half_hunger",
            90: "full_preview", 99: "half_preview", 108: "empty_preview", 117: "empty_hunger",
        }.items()},
        "adaptation": "Provided 9x9 RGBA art copied without scaling/recoloring. Empty uses full RGB with alpha x0.25. Hunger-effect and preview slots reuse supplied full/half; no alternate effect artwork supplied. Unused atlas cells and other font glyphs retained.",
        "font_glyphs": {"U+EA02": "full", "U+EA05": "saturation_full"},
        "before": {p: digest(HERE / "before" / p) for p in (ATLAS, FONT)},
        "outputs": {p: digest(ROOT / p) for p in (ATLAS, FONT)},
    }
    MANIFEST.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({"files": list(report["outputs"]), "source_count": len(sources)}))


if __name__ == "__main__":
    main()
