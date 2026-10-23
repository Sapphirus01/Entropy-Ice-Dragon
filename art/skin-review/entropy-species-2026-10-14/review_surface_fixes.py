"""Offline surface review using the pinned shared geometry and current atlas.

Writes a review sheet and adjacent JSON only when explicitly invoked. Northern
panels filter the hidden limb subtrees; they do not simulate northern animation.
"""
from __future__ import annotations

import argparse
import copy
import hashlib
import importlib.util
import io
import json
from pathlib import Path
import sys
import zipfile

import numpy as np
from PIL import Image, ImageDraw


HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
DEFAULT_TEXTURE = ROOT / "src/main/resources/assets/entropy_ice_dragon/textures/dragon/defaults/adult.png"
HIDDEN_NORTH = ("FrontLegLeft", "FrontLegRight", "BackLegLeft", "BackLegRight",
                "SmallWingLeft", "SmallWingRight")
FLIPPERS = ("FrontFlipperLeft", "FrontFlipperRight", "BackFlipperLeft", "BackFlipperRight")


def load_renderer():
    spec = importlib.util.spec_from_file_location("surface_review_renderer", HERE / "render_preview.py")
    module = importlib.util.module_from_spec(spec)
    previous = sys.dont_write_bytecode
    try:
        sys.dont_write_bytecode = True
        spec.loader.exec_module(module)
    finally:
        sys.dont_write_bytecode = previous
    return module


def subtree_names(geometry, roots):
    selected = set(roots)
    while True:
        expanded = selected | {bone["name"] for bone in geometry["bones"]
                               if bone.get("parent") in selected}
        if expanded == selected:
            return selected
        selected = expanded


def select_geometry(geometry, names, membrane_face=None):
    """Keep the shared hierarchy; remove unselected review cubes in memory."""
    result = copy.deepcopy(geometry)
    for bone in result["bones"]:
        if bone["name"] not in names:
            bone["cubes"] = []
        elif membrane_face:
            cubes = []
            for cube in bone.get("cubes", []):
                if cube["size"][1] != 0 or not isinstance(cube.get("uv"), dict):
                    continue
                if membrane_face in cube["uv"]:
                    cube["uv"] = {membrane_face: cube["uv"][membrane_face]}
                    cubes.append(cube)
            bone["cubes"] = cubes
    return result


def face_counts(faces, texture):
    mask = np.zeros(texture.shape[:2], dtype=bool)
    for _points, uv, _normal, _name in faces:
        low = np.maximum(np.floor(uv.min(axis=0)).astype(int), 0)
        high = np.minimum(np.ceil(uv.max(axis=0)).astype(int),
                          [texture.shape[1], texture.shape[0]])
        if np.all(high > low):
            mask[low[1]:high[1], low[0]:high[0]] = True
    yy, xx = np.nonzero(mask)
    return {
        "textured_faces": len(faces),
        "bone_names": sorted({face[3] for face in faces}),
        "unique_uv_texels": int(mask.sum()),
        "nonzero_alpha_uv_texels": int((mask & (texture[..., 3] > 0)).sum()),
        "uv_bounds_right_bottom_exclusive":
            [int(xx.min()), int(yy.min()), int(xx.max()+1), int(yy.max()+1)] if len(xx) else None,
    }


def main():
    renderer = load_renderer()
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--texture", type=Path, default=DEFAULT_TEXTURE)
    parser.add_argument("--out", type=Path, default=HERE / "surface-fixes-review.png")
    parser.add_argument("--jar", type=Path, default=renderer.DEFAULT_JAR)
    parser.add_argument("--width", type=int, default=1800)
    args = parser.parse_args()
    if args.width < 900:
        parser.error("--width must be at least 900")

    with zipfile.ZipFile(args.jar) as archive:
        geometry_bytes = archive.read(renderer.GEOMETRY_ENTRY)
        geometry = json.loads(geometry_bytes)["minecraft:geometry"][0]
        animation_entry = "assets/dragonsurvival/animations/dragon_north.json"
        animation_bytes = archive.read(animation_entry)
        north_idle = json.loads(animation_bytes)["animations"]["idle"]["bones"]
    texture_bytes = args.texture.read_bytes()
    texture = np.asarray(Image.open(io.BytesIO(texture_bytes)).convert("RGBA"))
    all_names = {bone["name"] for bone in geometry["bones"]}
    hidden_names = subtree_names(geometry, HIDDEN_NORTH)
    north_names = all_names - hidden_names
    wings = {name for name in all_names if name.startswith("Wing")}
    eyes_left = subtree_names(geometry, ("EyeLeft", "LeftEyeBrow"))
    eyes_right = subtree_names(geometry, ("EyeRight", "RightEyeBrow"))
    front_paws = subtree_names(geometry, ("FrontLegLeftHand", "FrontLegRightHand"))
    back_paws = subtree_names(geometry, ("BackLegLeftFoot", "BackLegRightFoot"))
    front_fins = subtree_names(geometry, FLIPPERS[:2])
    back_fins = subtree_names(geometry, FLIPPERS[2:])

    # Opposite cameras inspect real paired surfaces; no image is mirror-flipped.
    panels = [
        ("WING OUTER / UP UV", wings, "spread-wings", (0.02, 1, -0.02), "up"),
        ("WING INNER / DOWN UV", wings, "spread-wings", (0.02, -1, -0.02), "down"),
        ("LEFT EYE / LEFT CAMERA", eyes_left, "bind", (1, 0.12, -0.5), None),
        ("RIGHT EYE / RIGHT CAMERA", eyes_right, "bind", (-1, 0.12, -0.5), None),
        ("FRONT PAW SOLES / BELOW", front_paws, "bind", (0.02, -1, -0.25), None),
        ("BACK PAW SOLES / BELOW", back_paws, "bind", (0.02, -1, -0.25), None),
        ("FRONT DIGITS + CLAWS / ABOVE", front_paws, "bind", (-0.25, 0.8, -1), None),
        ("BACK DIGITS + CLAWS / ABOVE", back_paws, "bind", (-0.25, 0.8, -1), None),
        ("NORTHERN / BIND VISIBILITY / SIDE", north_names, "bind", (-1, 0.15, -0.03), None),
        ("NORTHERN / BIND VISIBILITY / OBLIQUE", north_names, "bind", (-1, 0.5, -0.9), None),
        ("NORTHERN FRONT FLIPPERS / PAIR", front_fins, "bind", (-0.05, 1, -0.25), None),
        ("NORTHERN BACK FLIPPERS / PAIR", back_fins, "bind", (-0.05, 1, -0.25), None),
    ]
    panel_width = args.width // 3
    panel_height = round(panel_width * 0.66)
    title_height, row_height = 100, panel_height + 62
    canvas = Image.new("RGB", (panel_width*3, title_height + row_height*4 + 62), (12, 19, 33))
    draw = ImageDraw.Draw(canvas)
    draw.text((22, 16), "ENTROPY ICE DRAGON / SURFACE REVIEW", font=renderer.font(25), fill=(205, 235, 250))
    draw.text((22, 52), "OFFLINE VISIBILITY ONLY - NOT ANIMATION OR GAME ACCEPTANCE", font=renderer.font(17), fill=(232, 191, 124))
    records = []
    for index, (label, names, pose, camera, membrane_face) in enumerate(panels):
        selected = select_geometry(geometry, names, membrane_face)
        faces, overrides = renderer.geometry_faces(selected, texture, pose)
        key = f"surface_review_{index}"
        renderer.VIEWS[key] = camera
        x, y = (index % 3)*panel_width, title_height + (index // 3)*row_height
        draw.text((x+15, y+5), label, font=renderer.font(14), fill=(177, 210, 232))
        if faces:
            panel = renderer.render(faces, texture, key, panel_width*2, panel_height*2)
            panel = panel.resize((panel_width, panel_height), Image.Resampling.LANCZOS)
            canvas.paste(panel, (x, y+31))
        else:
            draw.text((x+20, y+80), "NO OPAQUE TEXTURED FACES", font=renderer.font(16), fill=(232, 191, 124))
        counts = face_counts(faces, texture)
        draw.text((x+15, y+panel_height+35),
                  f"{counts['textured_faces']} faces | {counts['nonzero_alpha_uv_texels']} alpha texels",
                  font=renderer.font(13), fill=(132, 166, 193))
        records.append({"label": label, "camera": camera, "pose": pose,
                        "selected_bones": sorted(names), "membrane_uv_face": membrane_face,
                        "preview_only_rotation_overrides": overrides, **counts})
    draw.text((22, canvas.height-48), "Exact shared cubes + atlas UVs; isolated panels auto-frame independently. No saved model/animation changes.",
              font=renderer.font(14), fill=(155, 175, 193))
    draw.text((22, canvas.height-26), "Northern hides standard leg and SmallWing subtrees; front/back flippers remain visible. Bind pose only.",
              font=renderer.font(14), fill=(155, 175, 193))

    flipper_records = {}
    for root in FLIPPERS:
        selected = select_geometry(geometry, subtree_names(geometry, (root,)))
        faces, _overrides = renderer.geometry_faces(selected, texture, "bind")
        flipper_records[root] = face_counts(faces, texture)
    metadata = {
        "review_only": True, "source_jar": str(args.jar),
        "geometry_entry": renderer.GEOMETRY_ENTRY,
        "geometry_sha256": hashlib.sha256(geometry_bytes).hexdigest(),
        "texture": str(args.texture), "texture_sha256": hashlib.sha256(texture_bytes).hexdigest(),
        "texture_dimensions": [texture.shape[1], texture.shape[0]],
        "geometry_uv_dimensions": [geometry["description"]["texture_width"], geometry["description"]["texture_height"]],
        "northern_visibility": {
            "basis_entry": animation_entry, "basis_animation": "idle",
            "animation_sha256": hashlib.sha256(animation_bytes).hexdigest(),
            "hidden_roots": HIDDEN_NORTH, "hidden_subtree_bones": sorted(hidden_names),
            "source_root_entries": {name: north_idle[name] for name in (*HIDDEN_NORTH, *FLIPPERS)},
            "retained_flippers": flipper_records,
            "actual_animation_transforms_applied": False,
        },
        "panels": records,
        "limitations": [
            "Offline orthographic visibility review only; not a game or animation acceptance check.",
            "Northern panels apply subtree hiding only, with unchanged shared bind transforms.",
            "No Molang, body posture, pose transitions, age scaling, glow, runtime skin cache, or game lighting.",
            "The two wing panels isolate up/down membrane UV faces; bones and other surfaces are omitted.",
            "Left/right eye cameras use actual geometry without a horizontal image flip.",
            "Paws and flippers retain shared bind positions; closeups auto-frame independently.",
            "UV counts cover selected textured face rectangles, including transparent texels within those rectangles.",
            "Alpha blending and directional lighting use the existing approximate offline renderer.",
        ],
    }
    args.out.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(args.out)
    args.out.with_suffix(".json").write_text(json.dumps(metadata, indent=2)+"\n", encoding="utf-8")
    print(json.dumps({"output": str(args.out), "panels": len(panels), "review_only": True}))


if __name__ == "__main__":
    main()
