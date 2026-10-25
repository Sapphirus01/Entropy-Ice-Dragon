"""Review the final adult head, horns, and gold root sheaths offline."""
from __future__ import annotations

import hashlib
import json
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
    path = paint.OUT / "defaults/adult.png"
    texture_bytes = path.read_bytes()
    texture = np.asarray(Image.open(path).convert("RGBA"))
    with ZipFile(paint.DEFAULT_JAR) as archive:
        geometry_bytes = archive.read(preview.GEOMETRY_ENTRY)
        geometry = json.loads(geometry_bytes)["minecraft:geometry"][0]
    faces, _ = preview.geometry_faces(geometry, texture, "bind")
    keep = {"BlendHandlerHead", "Snout", "BlendHandlerJaw", "EyeRight", "BlendHandlerEyeRight", "EyeLeft", "BlendHandlerEyeLeft", "LeftEyeBrow", "RightEyeBrow", "HornLeft6", "HornRight6"}
    faces = [face for face in faces if face[3] in keep]
    views = ["side", "threequarter", "front"]
    sheet = Image.new("RGB", (2400, 820), (12, 19, 33))
    d = ImageDraw.Draw(sheet)
    d.text((25, 16), "ENTROPY ICE DRAGON / SWEPT CYAN HORNS + CHAMPAGNE GOLD SHEATHS", font=preview.font(27), fill=(211, 234, 250))
    d.text((25, 54), "Final adult texture | original shared geometry | paired HornLeft6 / HornRight6", font=preview.font(19), fill=(144, 178, 202))
    for column, view in enumerate(views):
        panel = preview.render(faces, texture, view, 1600, 1320).resize((800, 660), Image.Resampling.LANCZOS)
        sheet.paste(panel, (column*800, 92))
        d.text((column*800+25, 106), view.upper(), font=preview.font(17), fill=(144, 179, 203))
    d.text((25, 774), "OFFLINE STATIC ART PREVIEW - not Minecraft lighting, animation, or in-game acceptance", font=preview.font(18), fill=(167, 183, 197))
    out = HERE.parent / "head-detail.png"
    sheet.save(out)
    out.with_suffix(".json").write_text(json.dumps({"source_jar": str(paint.DEFAULT_JAR), "geometry_entry": preview.GEOMETRY_ENTRY, "geometry_sha256": hashlib.sha256(geometry_bytes).hexdigest(), "texture": str(path.relative_to(paint.ROOT)), "texture_sha256": hashlib.sha256(texture_bytes).hexdigest(), "views": views, "included_bones": sorted(keep), "visible_faces": len(faces), "limitation": "Offline bind-pose UV review only; not Minecraft lighting or runtime acceptance."}, indent=2)+"\n", encoding="utf-8")
    print(str(out))


if __name__ == "__main__":
    main()
