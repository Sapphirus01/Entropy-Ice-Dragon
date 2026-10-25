"""Offline head-only comparison of existing paired horn geometry slots.

Reads the pinned Dragon Survival JAR and this project's component textures.
Produces review images only; does not alter shared geometry or game assets.
"""
from __future__ import annotations

import hashlib
import json
from io import BytesIO
from pathlib import Path
import sys
from zipfile import ZipFile

import numpy as np
from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
import paint_components as paint
import render_preview as preview


def main():
    definition = json.loads((paint.RES / "assets/dragonsurvival/skin/default_parts/test_cave_dragon/adult.json").read_text(encoding="utf-8"))
    body = Image.new("RGBA", (512, 512))
    for layer, key in definition["parts"].items():
        if layer != "horns":
            if key == "eyes_1":
                with ZipFile(paint.DEFAULT_JAR) as archive:
                    component = Image.open(BytesIO(archive.read("assets/dragonsurvival/textures/dragon/custom/forest_eyes_1.png"))).convert("RGBA")
            else:
                component = Image.open(paint.OUT / "components" / f"{key}.png").convert("RGBA")
            body = Image.alpha_composite(body, component)
    with ZipFile(paint.DEFAULT_JAR) as archive:
        geo_bytes = archive.read(preview.GEOMETRY_ENTRY)
        geometry = json.loads(geo_bytes)["minecraft:geometry"][0]
        candidates = []
        for number, source in [(5, "horns_11"), (6, "horns_4")]:
            source_path = f"assets/dragonsurvival/textures/dragon/custom/{source}.png"
            source_bytes = archive.read(source_path)
            mask = paint.uv_mask(geometry, lambda n: n in {f"HornLeft{number}", f"HornRight{number}"})
            horns = paint.clipped(paint.ramp(Image.open(BytesIO(source_bytes)).convert("RGBA"), ["#234875", "#247FA9", "#50CFE1", "#B4F4ED"]), mask)
            texture = np.asarray(Image.alpha_composite(body, horns))
            faces, _ = preview.geometry_faces(geometry, texture, "bind")
            keep = {"BlendHandlerHead", "Snout", "BlendHandlerJaw", "EyeRight", "BlendHandlerEyeRight", "EyeLeft", "BlendHandlerEyeLeft", "LeftEyeBrow", "RightEyeBrow", f"HornLeft{number}", f"HornRight{number}"}
            faces = [face for face in faces if face[3] in keep]
            candidates.append((number, source, texture, faces, hashlib.sha256(source_bytes).hexdigest()))
    views = ["side", "threequarter", "front"]
    width, row_height = 2400, 700
    sheet = Image.new("RGB", (width, row_height*2+130), (12, 19, 33))
    d = ImageDraw.Draw(sheet)
    d.text((25, 14), "PAIRED SWEPT HORN COMPARISON / shared DS 2.0.51 geometry", font=preview.font(28), fill=(210, 233, 249))
    d.text((25, 54), "Offline art preview; original horn cubes and UVs, cyan recolor. No geometry edits.", font=preview.font(18), fill=(145, 177, 200))
    for row, (number, source, texture, faces, _) in enumerate(candidates):
        y = 100+row*row_height
        for column, view in enumerate(views):
            panel = preview.render(faces, texture, view, 1600, 1260).resize((800, 630), Image.Resampling.LANCZOS)
            sheet.paste(panel, (column*800, y+45))
        d.text((25, y+5), f"HORN SLOT {number} / source {source} / only left-right pair", font=preview.font(24), fill=(215, 231, 242))
        for column, view in enumerate(views):
            d.text((column*800+25, y+52), view.upper(), font=preview.font(17), fill=(146, 181, 204))
    path = HERE / "curved-head-comparison.png"
    sheet.save(path)
    path.with_suffix(".json").write_text(json.dumps({"geometry_source": str(paint.DEFAULT_JAR), "geometry_entry": preview.GEOMETRY_ENTRY, "geometry_sha256": hashlib.sha256(geo_bytes).hexdigest(), "views": views, "candidates": [{"slot": n, "source": s, "source_sha256": sha, "head_faces": len(f)} for n,s,t,f,sha in candidates], "limitation": "Offline bind-pose UV review only; not Minecraft lighting or runtime acceptance."}, indent=2)+"\n", encoding="utf-8")
    print(str(path))


if __name__ == "__main__":
    main()
