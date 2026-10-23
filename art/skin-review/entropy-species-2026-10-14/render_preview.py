"""Offline UV review of Dragon Survival's real shared dragon geometry.

This is an art tool, not a Minecraft renderer, test, or game acceptance check.
Reads the resolved 2.0.51 JAR; never writes to that JAR or copies its geometry
into the addon's resources. Requires the existing Pillow and NumPy packages.
"""

from __future__ import annotations

import argparse
import hashlib
import io
import json
import math
from pathlib import Path
import zipfile

import numpy as np
from PIL import Image, ImageDraw, ImageFont


DEFAULT_JAR = Path(
    r"D:\DevCache\Gradle\caches\modules-2\files-2.1\curse.maven"
    r"\dragons-survival-420799\7296733\996ecb9bfaed07eca7d8ac8cc74a98a1fcd5cdef"
    r"\dragons-survival-420799-7296733.jar"
)
GEOMETRY_ENTRY = "assets/dragonsurvival/geo/dragon_model.geo.json"
VIEWS = {
    "side": (-1.0, 0.12, -0.03),
    "threequarter": (-1.0, 0.40, -0.86),
    "front": (0.0, 0.13, -1.0),
    "back": (0.0, 0.30, 1.0),
    "top": (-0.06, 1.0, -0.03),
}


def pivot_rotation(pivot, rotation):
    """GeckoLib rotation convention expressed in unreflected Bedrock axes.

    GeckoLib reflects position/pivot X and negates rotation X/Y. Expressing
    the result back in the JSON coordinate system negates rotation X/Z.
    """
    x, y, z = np.radians(rotation) * np.array([-1, 1, -1])
    rx = np.array([[1, 0, 0], [0, math.cos(x), -math.sin(x)], [0, math.sin(x), math.cos(x)]])
    ry = np.array([[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]])
    rz = np.array([[math.cos(z), -math.sin(z), 0], [math.sin(z), math.cos(z), 0], [0, 0, 1]])
    matrix = np.eye(4)
    matrix[:3, :3] = rz @ ry @ rx
    center = np.array(pivot, dtype=float)
    matrix[:3, 3] = center - matrix[:3, :3] @ center
    return matrix


def cube_uv(cube, mirror):
    uv = cube.get("uv", {})
    if isinstance(uv, dict):
        return uv
    u, v = uv
    x, y, z = cube["size"]
    # Box UV follows Bedrock's unfolded cube layout; face UV can be negative.
    result = {
        "east": {"uv": [u, v + z], "uv_size": [z, y]},
        "north": {"uv": [u + z, v + z], "uv_size": [x, y]},
        "west": {"uv": [u + z + x, v + z], "uv_size": [z, y]},
        "south": {"uv": [u + z * 2 + x, v + z], "uv_size": [x, y]},
        "up": {"uv": [u + z, v], "uv_size": [x, z]},
        "down": {"uv": [u + z + x, v + z], "uv_size": [x, -z]},
    }
    return result


def geometry_faces(geometry, texture, pose):
    bones = {bone["name"]: bone for bone in geometry["bones"]}
    transforms = {}
    pose_changes = {}
    if pose == "spread-wings":
        # A review-only pose, using the original joints and geometry unchanged.
        for side in ("Left", "Right"):
            for suffix in ("", "Arm", "Hand", "Edge"):
                name = f"Wing{side}{suffix}"
                if name in bones:
                    pose_changes[name] = [0, 0, 0]

    def transform(name):
        if name not in transforms:
            bone = bones[name]
            rotation = pose_changes.get(name, bone.get("rotation", [0, 0, 0]))
            local = pivot_rotation(bone.get("pivot", [0, 0, 0]), rotation)
            transforms[name] = transform(bone["parent"]) @ local if bone.get("parent") else local
        return transforms[name]

    def dragon_geometry(name):
        # The same file also contains detached spell circles and held-item rigs.
        # Those are not part of the skin preview and are hidden by the game.
        current = bones[name]
        while current.get("parent"):
            current = bones[current["parent"]]
        return current["name"] == "MolangHandlerDragon"

    description = geometry["description"]
    uv_scale = np.array([texture.shape[1] / description["texture_width"],
                         texture.shape[0] / description["texture_height"]])
    result = []
    for name, bone in bones.items():
        if not dragon_geometry(name):
            continue
        for cube in bone.get("cubes", []):
            inflate = cube.get("inflate", bone.get("inflate", 0))
            minimum = np.array(cube["origin"], dtype=float) - inflate
            maximum = np.array(cube["origin"], dtype=float) + cube["size"] + inflate
            # Preserve zero-thickness planes used by fins, teeth, and membranes.
            for axis in range(3):
                if cube["size"][axis] == 0:
                    minimum[axis] = maximum[axis] = cube["origin"][axis]
            a, b, c = minimum
            x, y, z = maximum
            # Face corners correspond to the UV rectangle TL, TR, BR, BL.
            corners = {
                "north": [(x, y, c), (a, y, c), (a, b, c), (x, b, c)],
                # Face direction names follow GeckoLib's reflected X axis.
                "east": [(a, y, c), (a, y, z), (a, b, z), (a, b, c)],
                "south": [(a, y, z), (x, y, z), (x, b, z), (a, b, z)],
                "west": [(x, y, z), (x, y, c), (x, b, c), (x, b, z)],
                "up": [(x, y, z), (a, y, z), (a, y, c), (x, y, c)],
                "down": [(x, b, c), (a, b, c), (a, b, z), (x, b, z)],
            }
            mirror = cube.get("mirror", bone.get("mirror", False))
            if mirror:
                corners["east"], corners["west"] = corners["west"], corners["east"]
                if isinstance(cube.get("uv"), dict):
                    corners["up"], corners["down"] = corners["down"], corners["up"]
            matrix = transform(name) @ pivot_rotation(cube.get("pivot", [0, 0, 0]), cube.get("rotation", [0, 0, 0]))
            for direction, face_uv in cube_uv(cube, cube.get("mirror", bone.get("mirror", False))).items():
                if direction not in corners:
                    continue
                uv_origin = np.array(face_uv.get("uv", [0, 0]), dtype=float)
                uv_size = np.array(face_uv.get("uv_size", [0, 0]), dtype=float)
                if abs(uv_size[0] * uv_size[1]) < 1e-8:
                    continue
                uv_end = (uv_origin + uv_size) * uv_scale
                uv_origin *= uv_scale
                lo = np.floor(np.minimum(uv_origin, uv_end)).astype(int)
                hi = np.ceil(np.maximum(uv_origin, uv_end)).astype(int)
                lo = np.maximum(lo, 0)
                hi = np.minimum(hi, [texture.shape[1], texture.shape[0]])
                if np.any(lo >= hi) or not np.any(texture[lo[1]:hi[1], lo[0]:hi[0], 3]):
                    continue
                uv = np.array([[uv_origin[0], uv_origin[1]], [uv_end[0], uv_origin[1]],
                               [uv_end[0], uv_end[1]], [uv_origin[0], uv_end[1]]])
                # GeoQuad.build reverses U unless the quad is mirrored. This
                # was checked in the resolved GeckoLib class, as were all six
                # VertexSet corner orders above (no Java execution required).
                if not mirror:
                    uv[:, 0] = uv_origin[0] + uv_end[0] - uv[:, 0]
                rotation = int(face_uv.get("uv_rotation", 0)) // 90
                if rotation:
                    uv = np.roll(uv, -rotation, axis=0)
                points = np.column_stack((np.array(corners[direction]), np.ones(4)))
                points = (matrix @ points.T).T[:, :3]
                normal = np.cross(points[1] - points[0], points[2] - points[0])
                length = np.linalg.norm(normal)
                if length < 1e-8:
                    continue
                result.append((points, uv, normal / length, name))
    return result, pose_changes


def raster_triangle(canvas, depth, points, uv, texture, shade, translucent):
    height, width = depth.shape
    lo = np.maximum(np.floor(points[:, :2].min(axis=0)).astype(int), [0, 0])
    hi = np.minimum(np.ceil(points[:, :2].max(axis=0)).astype(int), [width - 1, height - 1])
    if np.any(lo > hi):
        return
    xx, yy = np.meshgrid(np.arange(lo[0], hi[0] + 1) + 0.5, np.arange(lo[1], hi[1] + 1) + 0.5)
    x0, y0 = points[0, :2]
    x1, y1 = points[1, :2]
    x2, y2 = points[2, :2]
    denominator = (y1-y2)*(x0-x2)+(x2-x1)*(y0-y2)
    if abs(denominator) < 1e-8:
        return
    first = ((y1-y2)*(xx-x2)+(x2-x1)*(yy-y2))/denominator
    second = ((y2-y0)*(xx-x2)+(x0-x2)*(yy-y2))/denominator
    third = 1-first-second
    inside = (first >= -1e-7) & (second >= -1e-7) & (third >= -1e-7)
    z = first*points[0, 2]+second*points[1, 2]+third*points[2, 2]
    region = np.s_[lo[1]:hi[1]+1, lo[0]:hi[0]+1]
    inside &= z >= depth[region] - 1e-5
    if not inside.any():
        return
    u = np.clip((first*uv[0, 0]+second*uv[1, 0]+third*uv[2, 0]).astype(int), 0, texture.shape[1]-1)
    v = np.clip((first*uv[0, 1]+second*uv[1, 1]+third*uv[2, 1]).astype(int), 0, texture.shape[0]-1)
    pixels = texture[v, u].astype(float)
    alpha = pixels[:, :, 3] / 255
    inside &= ((alpha > 0) & (alpha < 0.98)) if translucent else (alpha >= 0.98)
    if not inside.any():
        return
    rgb = np.clip(pixels[:, :, :3] * shade, 0, 255)
    part = canvas[region]
    if translucent:
        part[inside] = rgb[inside]*alpha[inside, None]+part[inside]*(1-alpha[inside, None])
    else:
        part[inside] = rgb[inside]
        depth[region][inside] = z[inside]


def render(faces, texture, view, width, height):
    eye = np.array(VIEWS[view], dtype=float)
    eye /= np.linalg.norm(eye)
    right = np.cross([0, 1, 0], eye)
    right /= np.linalg.norm(right)
    up = np.cross(eye, right)
    basis = np.stack((right, up, eye))
    projected = [(points @ basis.T, uv, normal, name) for points, uv, normal, name in faces]
    points = np.concatenate([entry[0] for entry in projected])
    low, high = points[:, :2].min(axis=0), points[:, :2].max(axis=0)
    center = (low+high)*0.5
    scale = min((width-100)/(high[0]-low[0]), (height-100)/(high[1]-low[1]))
    background = np.linspace([21, 31, 48], [12, 19, 33], height)
    canvas = np.tile(background[:, None, :], (1, width, 1))
    depth = np.full((height, width), -np.inf)
    light = np.array([-0.4, 1.0, -0.6])
    light /= np.linalg.norm(light)
    triangles = []
    for points, uv, normal, _name in projected:
        # Our UV-oriented winding is inward. Select the front-facing side,
        # including the correct UV on coincident two-sided fin planes, instead
        # of allowing the back side's texture to overwrite it at equal depth.
        if np.dot(normal, eye) >= -1e-8:
            continue
        points = points.copy()
        points[:, 0] = (points[:, 0]-center[0])*scale+width/2
        points[:, 1] = -(points[:, 1]-center[1])*scale+height/2
        # Ambient fill avoids obscuring the palette.
        shade = 0.70+0.30*abs(np.dot(normal, light))
        for selection in ([0, 1, 2], [0, 2, 3]):
            triangles.append((points[selection], uv[selection], shade))
    for p, uv, shade in triangles:
        raster_triangle(canvas, depth, p, uv, texture, shade, False)
    for p, uv, shade in sorted(triangles, key=lambda entry: entry[0][:, 2].mean()):
        raster_triangle(canvas, depth, p, uv, texture, shade, True)
    return Image.fromarray(canvas.astype(np.uint8), "RGB")


def font(size):
    for path in ("C:/Windows/Fonts/segoeui.ttf", "C:/Windows/Fonts/arial.ttf"):
        if Path(path).exists():
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--texture", required=True, help="RGBA atlas, or jar:assets/... for a source reference")
    parser.add_argument("--out", required=True, type=Path)
    parser.add_argument("--jar", type=Path, default=DEFAULT_JAR)
    parser.add_argument("--view", choices=["both", *VIEWS], default="both")
    parser.add_argument("--pose", choices=["bind", "spread-wings"], default="bind")
    parser.add_argument("--body", choices=["center", "north", "all"], default="center",
                        help="Apply only the body's idle visibility, without animation transforms")
    parser.add_argument("--width", type=int, default=1800, help="Final image width")
    args = parser.parse_args()
    with zipfile.ZipFile(args.jar) as source:
        geometry_bytes = source.read(GEOMETRY_ENTRY)
        geometry = json.loads(geometry_bytes)["minecraft:geometry"][0]
        texture_bytes = source.read(args.texture[4:]) if args.texture.startswith("jar:") else Path(args.texture).read_bytes()
        hidden_bones = set()
        visibility_entry = None
        if args.body != "all":
            visibility_entry = f"assets/dragonsurvival/animations/dragon_{args.body}.json"
            idle = json.loads(source.read(visibility_entry))["animations"]["idle"]["bones"]
            hidden_bones = {name for name, values in idle.items()
                            if values.get("scale") in (0, [0, 0, 0])}
            while True:
                descendants = hidden_bones | {bone["name"] for bone in geometry["bones"]
                                              if bone.get("parent") in hidden_bones}
                if descendants == hidden_bones:
                    break
                hidden_bones = descendants
    texture = np.array(Image.open(io.BytesIO(texture_bytes)).convert("RGBA"))
    faces, pose_changes = geometry_faces(geometry, texture, args.pose)
    faces = [face for face in faces if face[3] not in hidden_bones]
    if not faces:
        raise ValueError("No visible textured faces in the supplied atlas")
    views = ["side", "threequarter"] if args.view == "both" else [args.view]
    panel_width = args.width // len(views)
    panel_height = round(panel_width * 0.77)
    canvas = Image.new("RGB", (args.width, panel_height+156), (12, 19, 33))
    for index, view in enumerate(views):
        # Supersampling concerns this review PNG only; texture uses nearest sampling.
        panel = render(faces, texture, view, panel_width*2, panel_height*2)
        panel = panel.resize((panel_width, panel_height), Image.Resampling.LANCZOS)
        canvas.paste(panel, (index*panel_width, 92))
    draw = ImageDraw.Draw(canvas)
    draw.text((30, 18), "ENTROPY ICE DRAGON  /  SKIN UV REVIEW", font=font(25), fill=(205, 235, 250))
    draw.text((30, 53), f"DS 2.0.51 | {args.pose} pose | {args.body} idle visibility only | {texture.shape[1]} x {texture.shape[0]} RGBA", font=font(17), fill=(132, 166, 193))
    for index, view in enumerate(views):
        draw.text((index*panel_width+30, 104), view.upper(), font=font(16), fill=(139, 176, 202))
    draw.text((30, panel_height+108), "OFFLINE STATIC ART PREVIEW - not Minecraft lighting, animation, or in-game acceptance", font=font(17), fill=(171, 184, 198))
    draw.text((30, panel_height+134), "Alpha-masked original cubes; no substitute geometry. See adjacent JSON for provenance and limitations.", font=font(13), fill=(110, 138, 159))
    args.out.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(args.out)
    metadata = {
        "source_jar": str(args.jar), "source_entry": GEOMETRY_ENTRY,
        "geometry_sha256": hashlib.sha256(geometry_bytes).hexdigest(),
        "texture": args.texture, "texture_sha256": hashlib.sha256(texture_bytes).hexdigest(),
        "texture_dimensions": [texture.shape[1], texture.shape[0]],
        "geometry_uv_dimensions": [geometry["description"]["texture_width"], geometry["description"]["texture_height"]],
        "views": views, "pose": args.pose, "preview_only_bone_rotation_overrides": pose_changes,
        "body_idle_visibility": args.body, "visibility_source_entry": visibility_entry,
        "hidden_bones": sorted(hidden_bones),
        "visible_faces": len(faces),
        "limitations": ["Offline orthographic image; not a game runtime check.",
                        "Only static body idle visibility; no Molang, age-dependent scale, animation transforms, glow pass, or game lighting.",
                        "Transparent atlas pixels hide cubes; semitransparent fragments use approximate sorted blending.",
                        "Spread-wings pose, if selected, only zeros original wing joint rotations for atlas inspection."],
    }
    args.out.with_suffix(".json").write_text(json.dumps(metadata, ensure_ascii=False, indent=2)+"\n", encoding="utf-8")
    print(json.dumps({"output": str(args.out), "visible_faces": len(faces), "pose": args.pose, "views": views}))


if __name__ == "__main__":
    main()
