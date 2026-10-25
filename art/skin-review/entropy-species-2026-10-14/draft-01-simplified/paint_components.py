"""Repaint original Sea Dragon UV artwork into a restrained species skin.

Offline artwork utility, not Minecraft datagen. Reads only the pinned original
Dragon Survival jar; never reads Sapphirus or personal OC artwork. Pillow/numpy
are used to preserve exact UV alpha while painting palettes and local details.
"""
from __future__ import annotations

import argparse
import hashlib
import json
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile

import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[3]
HERE = Path(__file__).resolve().parent
RES = ROOT / "src/main/resources"
OUT = RES / "assets/entropy_ice_dragon/textures/dragon"
DEFAULT_JAR = Path("D:/DevCache/Gradle/caches/modules-2/files-2.1/curse.maven/dragons-survival-420799/7296733/996ecb9bfaed07eca7d8ac8cc74a98a1fcd5cdef/dragons-survival-420799-7296733.jar")
SIZE = 512


def rgb(hex_color):
    return tuple(bytes.fromhex(hex_color.lstrip("#")))


def ramp(source, colors):
    """Keep authored shading, normalize its range, then paint a new palette."""
    a = np.asarray(source).copy()
    lum = a[..., :3] @ np.array([.2126, .7152, .0722])
    active = a[..., 3] > 0
    lo, hi = np.percentile(lum[active], [1, 99])
    t = np.clip((lum - lo) / max(hi - lo, 1), 0, 1)
    stops = np.linspace(0, 1, len(colors))
    palette = np.asarray([rgb(c) for c in colors])
    for c in range(3):
        a[..., c] = np.interp(t, stops, palette[:, c]).round().astype(np.uint8)
    a[~active] = 0
    return Image.fromarray(a)


def face_box(face):
    u, v = face["uv"]
    w, h = face.get("uv_size", [0, 0])
    return (round(min(u, u+w)*2), round(min(v, v+h)*2),
            round(max(u, u+w)*2), round(max(v, v+h)*2))


def uv_mask(geo, predicate, cube_predicate=lambda c: True):
    mask = Image.new("L", (SIZE, SIZE))
    draw = ImageDraw.Draw(mask)
    for bone in geo["bones"]:
        if not predicate(bone["name"]):
            continue
        for cube in bone.get("cubes", []):
            if not cube_predicate(cube) or not isinstance(cube.get("uv"), dict):
                continue
            for face in cube["uv"].values():
                x0, y0, x1, y1 = face_box(face)
                if x1 > x0 and y1 > y0:
                    draw.rectangle((x0, y0, x1-1, y1-1), fill=255)
    return mask


def clipped(image, mask):
    a = np.asarray(image).copy()
    a[..., 3] = np.minimum(a[..., 3], np.asarray(mask))
    a[a[..., 3] == 0] = 0
    return Image.fromarray(a)


def scale_details(image, geo, strength=0.13):
    """Small staggered plate lips within individual solid body UV faces."""
    layer = Image.new("RGBA", image.size)
    draw = ImageDraw.Draw(layer)
    for bone in geo["bones"]:
        if bone["name"] not in {"Torso", "Pelvis_s", "Neck4_s", "Neck3_s", "Tail5_s", "Tail4_s"}:
            continue
        for cube in bone.get("cubes", []):
            if min(cube["size"]) <= 0 or not isinstance(cube.get("uv"), dict):
                continue
            for direction in ("east", "west", "up"):
                face = cube["uv"].get(direction)
                if not face:
                    continue
                x0,y0,x1,y1 = face_box(face)
                if x1-x0 < 10 or y1-y0 < 10:
                    continue
                for row,y in enumerate(range(y0+4,y1-3,6)):
                    for x in range(x0+3+(row%2)*3,x1-4,7):
                        draw.line([(x,y),(x+1,y+1),(x+3,y+1),(x+4,y)],
                                  fill=(154,198,217,round(255*strength)), width=1)
                        draw.line([(x+1,y+2),(x+3,y+2)], fill=(19,40,66,20))
    return Image.alpha_composite(image, clipped(layer, image.getchannel("A")))


def wing_detail(source, mask, dusk=False):
    """New sparse membrane ribs and irregular rime, no heraldic symbols."""
    a = np.asarray(source)
    m = (np.asarray(mask)>0) & (a[...,3]>0)
    layer = np.zeros_like(a)
    # Wing UV panels: preserve the source silhouette, paint inside its alpha.
    panels = [(94,296,150,390),(150,296,206,390),
              (296,296,358,390),(358,296,420,390),
              (94,390,160,500),(160,390,226,500)]
    for x0,y0,x1,y1 in panels:
        h,w = y1-y0,x1-x0
        yy,xx = np.mgrid[0:h,0:w]
        u=xx/max(w-1,1); v=yy/max(h-1,1)
        # A soft basal band and three fine, uneven rime traces. Quantized pixels.
        lip=(v>.74) & (v<(.79+.025*np.sin(u*22)))
        veins=np.zeros((h,w),bool)
        for i in range(3):
            curve=.16+i*.23+.13*v*v
            veins |= (np.abs(u-curve)<.012) & (v>.20+i*.08) & (v<.85-i*.04)
        select=(lip|veins)&m[y0:y1,x0:x1]
        local=layer[y0:y1,x0:x1]
        local[select,:3]=rgb("#9C9CBD" if dusk else "#A6C9D6")
        local[select,3]=np.where(lip[select],48,64)
    return Image.fromarray(layer)


def flank_detail(base, geo):
    layer=Image.new("RGBA",base.size); d=ImageDraw.Draw(layer)
    for bone in geo["bones"]:
        if bone["name"] not in {"Torso","Pelvis_s"}:
            continue
        cube=bone["cubes"][0]
        for side in ("east","west"):
            x0,y0,x1,y1=face_box(cube["uv"][side])
            # Four unconnected frosted scale tips, not a crest or jewelry.
            for i in range(4):
                x=x0+4+i*max(3,(x1-x0-8)//4)
                y=y0+5+(i%2)*3
                d.line([(x,y),(x+2,y+1),(x+3,y)],fill=(166,205,218,108),width=1)
                d.point((x+2,y+2),fill=(130,139,184,80))
    return clipped(layer,base.getchannel("A"))


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jar",type=Path,default=DEFAULT_JAR)
    args=parser.parse_args()
    (OUT/"components").mkdir(parents=True,exist_ok=True)
    (OUT/"defaults").mkdir(parents=True,exist_ok=True)
    assets={}; provenance={}
    with ZipFile(args.jar) as archive:
        geo=json.loads(archive.read("assets/dragonsurvival/geo/dragon_model.geo.json"))["minecraft:geometry"][0]
        def source(name):
            path=f"assets/dragonsurvival/textures/dragon/custom/{name}.png"
            data=archive.read(path)
            provenance[path]=hashlib.sha256(data).hexdigest()
            return Image.open(BytesIO(data)).convert("RGBA")
        wing_mask=uv_mask(geo,lambda n:n.startswith("Wing"),lambda c:0 in c["size"])
        # Optional Sea Dragon side fins have disjoint UVs from body and wings.
        # Remove these showy sails from the species silhouette, across all layers.
        fin_mask=uv_mask(geo,lambda n:n.startswith(("FrontFlipper","SmallWing","BackFlipper")))
        tail_fins=uv_mask(geo,lambda n:n.startswith("Tail") or n=="MolangHandlerTail1",
                          lambda c:c["size"][1]==0)
        tail_tip_fins=uv_mask(geo,lambda n:n=="MolangHandlerTail1",lambda c:0 in c["size"])
        fin_mask=Image.fromarray(np.maximum.reduce([np.asarray(fin_mask),np.asarray(tail_fins),np.asarray(tail_tip_fins)]))
        base_source=source("sea_base_2")
        body_palettes={
            "rime":["#243F66","#416799","#608FBA","#9EC7DB"],
            "cobalt":["#172D50","#345B91","#527FB3","#87B8D1"],
            "indigo":["#1B294A","#364B7E","#566BA0","#8AACC9"],
        }
        for variant,palette in body_palettes.items():
            body=ramp(base_source,palette)
            wing=ramp(base_source,["#273B54","#4B6C88","#7499B0","#ACC9D5"] if variant!="indigo" else ["#2A304C","#505D7B","#7D8DA9","#B3BED2"])
            body.paste(wing,(0,0),wing_mask)
            # Preserve the ordinary mouth interior as muted blue-grey rose.
            a=np.asarray(base_source); warm=(a[...,0]>a[...,2]*1.3)&(a[...,0]>a[...,1]*1.3)&(a[...,3]>0)
            mouth=ramp(base_source,["#30304A","#665D77","#9C8CA3","#C1AEBD"])
            body.paste(mouth,(0,0),Image.fromarray((warm*255).astype(np.uint8)))
            assets[f"entropy_base_{variant}"]=scale_details(body,geo,.10 if variant=="rime" else .16)
        for variant,palette in {
            "frost":["#688BA5","#93B3C7","#BBD4DF","#E1EBED"],
            "slate":["#586A8A","#879EB8","#AFBFCE","#D6DFE7"]}.items():
            assets[f"entropy_bottom_{variant}"]=ramp(source("sea_bottom_2"),palette)
        horn_mask=uv_mask(geo,lambda n:n in {"HornLeft1","HornRight1"})
        short_horn_mask=uv_mask(geo,lambda n:n in {"HornLeft1","HornRight1"},
                                lambda c:c["size"][0]>=2)
        for variant,src in [("short","horns_45"),("swept","horns_17")]:
            assets[f"entropy_horns_{variant}"]=clipped(ramp(source(src),["#40546E","#829EAF","#BBCFD7","#E0EBEC"]),short_horn_mask if variant=="short" else horn_mask)
        for variant,palette in {
            "frost":["#304E73","#608CAA","#92BCCF","#CFDFE4"],
            "slate":["#343C62","#626F99","#95ACC6","#CAD7E3"]}.items():
            assets[f"entropy_spikes_{variant}"]=ramp(source("sea_spikes_1"),palette)
        assets["entropy_claws_frost"]=ramp(source("claw_3_sea_3"),["#354E66","#6F90A7","#B2CCD7","#D9E6E9"])
        assets["entropy_teeth_ivory"]=ramp(source("teeth_3"),["#607B91","#9EB7C6","#C7D9E1","#EDF2F0"])
        eyes=source("sea_eyes_12")
        for variant,iris in [("cyan","#8BD9E2"),("amethyst","#B1A8DB")]:
            a=np.asarray(eyes).copy(); saturation=a[...,:3].max(2)-a[...,:3].min(2)
            selected=(saturation>18)&(a[...,3]>0)
            a[selected,:3]=rgb(iris)
            assets[f"entropy_eyes_{variant}"]=Image.fromarray(a)
        assets["entropy_magic_quiet"]=ramp(source("sea_magic_3"),["#344971","#6484AE","#94C5D9","#DAE9EB"])
        assets["entropy_wings_rime"]=wing_detail(base_source,wing_mask)
        assets["entropy_wings_dusk"]=wing_detail(base_source,wing_mask,True)
        assets["entropy_flank_rime"]=flank_detail(base_source,geo)
        keep_mask=Image.fromarray(255-np.asarray(fin_mask))
        assets={key:clipped(im,keep_mask) for key,im in assets.items()}
    manifest={"source":"Dragon Survival 2.0.51 / CurseMaven 7296733", "source_sha256":provenance,
              "private_oc_textures_used":False,"size":[512,512],"components":{},"stages":{}}
    for key,im in assets.items():
        path=OUT/"components"/f"{key}.png"; im.save(path)
        manifest["components"][key]={"path":path.relative_to(ROOT).as_posix(),"sha256":hashlib.sha256(path.read_bytes()).hexdigest(),"visible_pixels":int(np.count_nonzero(np.asarray(im)[...,3]))}
    for stage in ("newborn","young","adult","ancient"):
        definition=json.loads((RES/f"assets/dragonsurvival/skin/default_parts/test_cave_dragon/{stage}.json").read_text(encoding="utf-8"))
        full=Image.new("RGBA",(SIZE,SIZE));glow=Image.new("RGBA",(SIZE,SIZE))
        for key in definition["parts"].values():
            full=Image.alpha_composite(full,assets[key])
        full.save(OUT/"defaults"/f"{stage}.png")
        glow.save(OUT/"defaults"/f"{stage}_glow.png")
        manifest["stages"][stage]={"parts":definition["parts"],"glow":"transparent; all new component definitions are non-emissive"}
    (HERE/"artwork-manifest.json").write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    sheet=Image.new("RGB",(1536,6*300),(25,34,49)); d=ImageDraw.Draw(sheet)
    font=ImageFont.truetype("C:/Windows/Fonts/consola.ttf",15)
    for i,(key,im) in enumerate(assets.items()):
        x=(i%3)*512;y=(i//3)*300
        d.text((x+12,y+10),key,font=font,fill=(203,222,235))
        bounds=im.getbbox()
        if bounds:
            crop=im.crop(bounds);crop.thumbnail((484,252),Image.Resampling.NEAREST)
            sheet.paste(crop,(x+(512-crop.width)//2,y+38),crop)
    sheet.save(HERE/"components-contact-sheet.png")
    print(json.dumps({"components":len(assets),"stage_textures":8,"output":str(OUT)},ensure_ascii=False))


if __name__=="__main__":
    main()
