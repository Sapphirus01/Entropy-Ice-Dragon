"""Repaint Sea Dragon UV artwork into blue/gold/cyan/violet species skin.

Offline artwork utility, not Minecraft datagen. Reads only the pinned original
Dragon Survival jar; never reads Sapphirus or personal OC artwork. Pillow/numpy
preserve exact UV alpha. Generated outer-wing artwork supplies only local
material shading, never its repainted atlas boundaries or other body pixels.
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
OUTER_WING_SOURCE = HERE / "outer-wing-material-source.png"
PAW_BONES = {"FrontLegRightHand", "FrontLegLeftHand", "BackLegRightFoot", "BackLegLeftFoot"}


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


def sheathed_swept_horns(source, geo):
    """Paint the outward-curving pair, with a fitted pale-gold root sheath."""
    pair={"HornLeft6","HornRight6"}
    out=clipped(ramp(source,["#234875","#247FA9","#50CFE1","#B4F4ED"]),
                uv_mask(geo,lambda n:n in pair))
    pixels=np.asarray(out).copy()
    gold=np.asarray(ramp(source,["#786579","#B6A17E","#DDC99A","#F1E2B8"]))
    for bone in geo["bones"]:
        if bone["name"] not in pair: continue
        # Measure along all three segments: gold:cyan is approximately 3:4
        # in length, rather than in UV area (the base is thicker than the tip).
        gold_length=sum(cube["size"][2] for cube in bone["cubes"])*3/7
        offset=0.
        for cube in bone["cubes"]:
            length=cube["size"][2]
            for side,face in cube["uv"].items():
                x0,y0,x1,y1=face_box(face)
                if x1<=x0 or y1<=y0: continue
                yy,xx=np.mgrid[y0:y1,x0:x1]
                u=(xx+.5-face["uv"][0]*2)/(face["uv_size"][0]*2)
                v=(yy+.5-face["uv"][1]*2)/(face["uv_size"][1]*2)
                # Same GeckoLib face/UV convention used by the offline renderer.
                along={"north":np.zeros_like(u),"south":np.ones_like(u),
                       "east":1-u,"west":u,"up":1-v,"down":v}[side]
                distance=offset+along*length
                local=pixels[y0:y1,x0:x1]
                sleeve=(distance<gold_length)&(local[...,3]>0)
                local[sleeve,:3]=gold[y0:y1,x0:x1][sleeve,:3]
                # One pixel of lighter metal at the sheath mouth emphasizes its lip.
                lip=sleeve&(distance>=gold_length-.5)
                local[lip,:3]=np.rint(local[lip,:3]*.72+np.array(rgb("#F0DEAC"))*.28).astype(np.uint8)
            offset+=length
    return Image.fromarray(pixels)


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


def membrane_fields(geo, sides=("up", "down"), include_claws=False):
    """Continuous wing-space fields shared by mirrored UV panels and sides."""
    span=np.zeros((SIZE,SIZE)); chord=np.zeros((SIZE,SIZE)); active=np.zeros((SIZE,SIZE),bool)
    for bone in geo["bones"]:
        if not bone["name"].startswith("Wing") or (bone["name"].endswith("Claw") and not include_claws):
            continue
        for cube in bone.get("cubes",[]):
            if cube["size"][1]!=0 or not isinstance(cube.get("uv"),dict):
                continue
            for side in sides:
                face=cube["uv"].get(side)
                if not face: continue
                x0,y0,x1,y1=face_box(face)
                if x1<=x0 or y1<=y0: continue
                yy,xx=np.mgrid[y0:y1,x0:x1]
                u=(xx+.5-face["uv"][0]*2)/(face["uv_size"][0]*2)
                v=(yy+.5-face["uv"][1]*2)/(face["uv_size"][1]*2)
                world_x=cube["origin"][0]+u*cube["size"][0]
                # GeckoLib VertexSet.quadUp/quadDown + GeoQuad.build UV order.
                world_z=cube["origin"][2]+(1-v if side=="up" else v)*cube["size"][2]
                span[y0:y1,x0:x1]=np.abs(world_x)
                chord[y0:y1,x0:x1]=world_z
                active[y0:y1,x0:x1]=True
    return span,chord,active


def outer_membrane(source, material, region, palette):
    """Use generated material within exact original outer-face UV/alpha."""
    pixels = np.asarray(source).copy()
    active = region & (pixels[..., 3] > 0)
    lum = pixels[..., :3] @ np.array([.2126, .7152, .0722])
    low, high = np.percentile(lum[active], [2, 98])
    shade = np.clip((lum-low)/max(high-low, 1), 0, 1)
    reference = np.asarray(material.resize(source.size, Image.Resampling.NEAREST))
    ref_lum = reference[..., :3] @ np.array([.2126, .7152, .0722])
    ref_active = active & (reference[..., 3] > 128)
    low, high = np.percentile(ref_lum[ref_active], [2, 98])
    ref_shade = np.clip((ref_lum-low)/max(high-low, 1), 0, 1)
    # Preserve original folds and pixel edges; the generated atlas is not UV-exact.
    shade[ref_active] = .8*shade[ref_active] + .2*ref_shade[ref_active]
    colors = np.asarray([rgb(c) for c in palette]) * np.array([.90, .92, .94])
    stops = np.linspace(0, 1, len(colors))
    for channel in range(3):
        pixels[active, channel] = np.interp(shade[active], stops, colors[:, channel]).round().astype(np.uint8)
    return Image.fromarray(pixels)


def forward_eyes(source, iris):
    """A vertically centered pupil, mirrored anatomically toward the muzzle."""
    pixels = np.asarray(source).copy()
    colors = {"D": rgb("#070405"), "P": rgb("#100B1C"),
              "S": rgb("#59406F" if iris == "#B48AE0" else "#356A83"),
              "I": rgb(iris), "H": rgb("#DED1F0" if iris == "#B48AE0" else "#D0F3F2")}
    pattern = ["DDDDDDDD", "DDDSSSDD", "DDSIIISD", "DDSIPISD",
               "DDSIPISD", "DDSIPISD", "DDDSISDD", "DDDDDDDD"]
    patch = np.asarray([[colors[p] for p in row] for row in pattern], dtype=np.uint8)
    for x, y, mirrored in [(66, 66, False), (14, 168, True)]:
        pixels[y:y+8, x:x+8, :3] = patch[:, ::-1] if mirrored else patch
    # Keep a small highlight beside, rather than above, the pupil.
    pixels[69, 69, :3] = colors["H"]
    pixels[171, 18, :3] = colors["H"]
    return Image.fromarray(pixels)


def blue_digits_gold_tips(source):
    """The original claw atlas includes blue digits as well as nail tips."""
    raw = np.asarray(source)
    blue = np.asarray(ramp(source, ["#27366F", "#3D62AE", "#6391CF", "#A1C4E5"])).copy()
    gold = np.asarray(ramp(source, ["#6F614B", "#A28E6B", "#D5C29B", "#EEE1BF"]))
    tips = (raw[..., 3] > 0) & (raw[..., 0] > raw[..., 2])
    blue[tips, :3] = gold[tips, :3]
    return Image.fromarray(blue)


def paint_membrane(source,fields,dusk=False):
    """Large warm/cold color fields retain the original membrane pixel detail."""
    a=np.asarray(source).copy(); span,chord,region=fields
    active=region & (a[...,3]>0)
    phase=np.clip(.32*(span-8)/87+.68*(chord+16)/47,0,1)
    phase=np.clip(phase+.035*np.sin(span*.24+chord*.14),0,1)
    colors=["#E5D1A6","#D9C9AA","#B59CB3","#8F9CCC","#66C9DE","#A2ECEA"]
    if dusk: colors=["#C9B795","#CEBDA0","#AB86BE","#8E8AC7","#69BBD8","#A4DFE8"]
    stops=[0,.28,.46,.60,.76,1]
    palette=np.array([rgb(c) for c in colors])
    field=np.stack([np.interp(phase,stops,palette[:,i]) for i in range(3)],axis=-1)
    lum=a[...,:3]@np.array([.2126,.7152,.0722])
    lo,hi=np.percentile(lum[active],[2,98]); t=np.clip((lum-lo)/(hi-lo),0,1)
    field*= (.68+.38*t)[...,None]
    dark=np.clip((.22-t)/.22,0,1)*.72
    field=field*(1-dark[...,None])+np.array(rgb("#303D79"))*dark[...,None]
    a[active,:3]=np.clip(field[active],0,255).astype(np.uint8)
    return Image.fromarray(a)


def belly_plates(source,geo,dusk=False):
    palette=["#604881","#B7A187","#D9C69B","#EEE1BD"] if not dusk else ["#563D83","#AA9589","#CDB998","#E4D3B1"]
    out=ramp(source,palette); layer=Image.new("RGBA",source.size);d=ImageDraw.Draw(layer)
    for bone in geo["bones"]:
        if bone["name"] not in {"Torso","Pelvis_s","Neck4_s","Neck3_s","Neck2_s","Neck1_s","Tail5_s","Tail4_s","Tail3_s","Tail2_s"}:
            continue
        for cube in bone.get("cubes",[]):
            if min(cube["size"])<=0 or not isinstance(cube.get("uv"),dict):continue
            for side in ("north","down"):
                face=cube["uv"].get(side)
                if not face:continue
                x0,y0,x1,y1=face_box(face)
                for y in range(y0+4,y1-1,6):
                    d.line([(x0,y),(x1-1,y)],fill=(101,66,140,150),width=1)
                    d.line([(x0+1,y+1),(x1-2,y+1)],fill=(241,229,194,100),width=1)
    out=Image.alpha_composite(out,clipped(layer,source.getchannel("A")))
    # Only remove belly paint from the solid lower jaw's exterior. The blue
    # base then supplies the age-appropriate body color; mouth/teeth stay intact.
    keep=Image.new("L",source.size,255); kd=ImageDraw.Draw(keep)
    jaw=next(b for b in geo["bones"] if b["name"]=="BlendHandlerJaw")["cubes"][0]
    for side in ("north","east","south","west","down"):
        x0,y0,x1,y1=face_box(jaw["uv"][side])
        if x1>x0 and y1>y0: kd.rectangle((x0,y0,x1-1,y1-1),fill=0)
    # Palms and soles are blue scales, not extensions of the gold belly plates.
    paws = uv_mask(geo, lambda n: n in PAW_BONES, lambda c: min(c["size"]) > 0)
    keep = Image.fromarray(np.minimum(np.asarray(keep), 255-np.asarray(paws)))
    return clipped(out,keep)


def wing_detail(source, mask, dusk=False):
    """Angular branching ice traces instead of the OC's personal scrollwork."""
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
        # Broken contour and short crystal forks; no personal emblem.
        line=.60+.11*np.sin(u*5)+.025*np.sin(u*24)
        contour=(np.abs(v-line)<.014)&(u>.1)&(u<.91)
        veins=np.zeros((h,w),bool)
        for i in range(3):
            curve=.18+i*.27+(v-.5)*(.36 if i%2==0 else -.3)
            veins |= (np.abs(u-curve)<.012)&(v>.55)&(v<.82-i*.025)
        select=(contour|veins)&m[y0:y1,x0:x1]
        local=layer[y0:y1,x0:x1]
        local[select,:3]=rgb("#CBC4EE" if dusk else "#C5F0EA")
        local[select,3]=np.where(contour[select],120,155)
    return Image.fromarray(layer)


def flank_detail(base, geo):
    layer=Image.new("RGBA",base.size); d=ImageDraw.Draw(layer)
    for bone in geo["bones"]:
        if bone["name"] not in {"Torso","Pelvis_s"}:
            continue
        cube=bone["cubes"][0]
        for side in ("east","west"):
            x0,y0,x1,y1=face_box(cube["uv"][side])
            # Only three accents per side, not every scale edged in gold.
            for i in range(3):
                x=x0+4+i*max(3,(x1-x0-8)//3)
                y=y0+4+(i%2)*3
                d.line([(x,y),(x+2,y+2),(x+4,y)],fill=(221,186,104,215),width=1)
                d.point((x+2,y+3),fill=(118,72,170,165))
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
        wing_mask=uv_mask(geo,lambda n:n.startswith("Wing") and not n.endswith("Claw"),lambda c:c["size"][1]==0)
        # Retain the previous luminance range so inner-face colors stay exact.
        fields=membrane_fields(geo,include_claws=True)
        outside=membrane_fields(geo,("up",))[2]
        generated_material=Image.open(OUTER_WING_SOURCE).convert("RGBA")
        # The north body uses Front/BackFlipper as its four limbs. Only hide
        # optional SmallWing sails; other bodies hide the flippers in animation.
        fin_mask=uv_mask(geo,lambda n:n.startswith("SmallWing"))
        tail_fins=uv_mask(geo,lambda n:n.startswith("Tail") or n=="MolangHandlerTail1",
                          lambda c:c["size"][1]==0)
        tail_tip_fins=uv_mask(geo,lambda n:n=="MolangHandlerTail1",lambda c:0 in c["size"])
        fin_mask=Image.fromarray(np.maximum.reduce([np.asarray(fin_mask),np.asarray(tail_fins),np.asarray(tail_tip_fins)]))
        base_source=source("sea_base_4")
        # The plain Sea membrane retains natural folds without the scale pattern
        # used on the body. Optional entropy marks are separate editor layers.
        wing_source=source("sea_base_2")
        body_palettes={
            "rime":["#263873","#3B67BB","#6599DE","#96C5EE"],
            "cobalt":["#20265D","#3155A9","#4D7FD0","#86B5EA"],
            "indigo":["#29204F","#3C4597","#636CC6","#9CB2E7"],
        }
        for variant,palette in body_palettes.items():
            body=ramp(base_source,palette)
            wing=paint_membrane(wing_source,fields,variant=="indigo")
            exterior=outer_membrane(wing_source,generated_material,outside,palette)
            wing.paste(exterior,(0,0),Image.fromarray((outside*255).astype(np.uint8)))
            body.paste(wing,(0,0),wing_mask)
            # Preserve the ordinary mouth interior as muted blue-grey rose.
            a=np.asarray(base_source); warm=(a[...,0]>a[...,2]*1.3)&(a[...,0]>a[...,1]*1.3)&(a[...,3]>0)
            mouth=ramp(base_source,["#30204F","#684087","#A073B0","#CCA3D4"])
            body.paste(mouth,(0,0),Image.fromarray((warm*255).astype(np.uint8)))
            assets[f"entropy_base_{variant}"]=scale_details(body,geo,.10 if variant=="rime" else .16)
        for variant in ("frost","slate"):
            assets[f"entropy_bottom_{variant}"]=belly_plates(source("sea_bottom_2"),geo,variant=="slate")
        horn_mask=uv_mask(geo,lambda n:n in {"HornLeft1","HornRight1"})
        short_horn_mask=uv_mask(geo,lambda n:n in {"HornLeft1","HornRight1"},
                                lambda c:c["size"][0]>=2)
        assets["entropy_horns_short"]=clipped(ramp(source("horns_45"),["#234875","#247FA9","#50CFE1","#B4F4ED"]),short_horn_mask)
        assets["entropy_horns_swept"]=sheathed_swept_horns(source("horns_4"),geo)
        # Four tapered segments: the longest near-straight paired horn option.
        # The original texture also paints head ornaments, excluded by this mask.
        long_horn_mask=uv_mask(geo,lambda n:n in {"HornLeft2","HornRight2"})
        assets["entropy_horns_long_straight"]=clipped(ramp(source("horns_5"),["#234875","#247FA9","#50CFE1","#B4F4ED"]),long_horn_mask)
        neck_plane_mask=uv_mask(geo,lambda n:n in {"Neck1_s","Neck2_s","Neck3_s","Neck4_s"},lambda c:c["size"][0]==0)
        spike_keep=Image.fromarray(255-np.asarray(neck_plane_mask))
        for variant,palette in {
            "frost":["#403369","#327EB5","#56C9DF","#AFF0E8"],
            "slate":["#49316D","#7860AD","#889FE0","#C4DDF1"]}.items():
            assets[f"entropy_spikes_{variant}"]=clipped(ramp(source("sea_spikes_1"),palette),spike_keep)
        assets["entropy_claws_frost"]=blue_digits_gold_tips(source("claw_3_sea_3"))
        assets["entropy_teeth_ivory"]=ramp(source("teeth_3"),["#607B91","#9EB7C6","#C7D9E1","#EDF2F0"])
        eyes=source("sea_eyes_12")
        for variant,iris in [("cyan","#8BD9E2"),("amethyst","#B48AE0")]:
            assets[f"entropy_eyes_{variant}"]=forward_eyes(eyes,iris)
        assets["entropy_magic_quiet"]=ramp(source("sea_magic_3"),["#344971","#6484AE","#94C5D9","#DAE9EB"])
        assets["entropy_wings_rime"]=wing_detail(base_source,wing_mask)
        assets["entropy_wings_dusk"]=wing_detail(base_source,wing_mask,True)
        assets["entropy_flank_rime"]=flank_detail(base_source,geo)
        keep_mask=Image.fromarray(255-np.asarray(fin_mask))
        assets={key:clipped(im,keep_mask) for key,im in assets.items()}
        # The selected existing Dragon Eye component is not one of our 18 assets.
        stage_assets={**assets,"eyes_1":source("forest_eyes_1")}
    manifest={"source":"Dragon Survival 2.0.51 / CurseMaven 7296733", "source_sha256":provenance,
              "private_oc_textures_used":False,"size":[512,512],
              "outer_wing_material":{"path":OUTER_WING_SOURCE.relative_to(ROOT).as_posix(),
                                     "sha256":hashlib.sha256(OUTER_WING_SOURCE.read_bytes()).hexdigest(),
                                     "use":"20 percent local luminance; original UV, alpha and inner wing preserved"},
              "surface_fixes":{"outer_wing":"up faces: age-matched blue; down faces retain existing gradient",
                               "eyes":"symmetric forward pupils; original alpha retained",
                               "paws":"blue palms, soles and digit roots; gold nail tips without purple",
                               "north":"retain four FrontFlipper/BackFlipper limbs; hide SmallWing only"},
              "default_eyes":{"key":"eyes_1","texture":"dragonsurvival:textures/dragon/custom/forest_eyes_1.png",
                              "use":"existing Dragon Eye component, unchanged; custom eyes remain optional"},
              "horn_sheath":{"gold_to_cyan_length_ratio":[3,4],"gold_length":12*3/7,"total_segment_length":12,"units":"model units; pixel-quantized boundary"},
              "components":{},"stages":{}}
    for key,im in assets.items():
        path=OUT/"components"/f"{key}.png"; im.save(path)
        manifest["components"][key]={"path":path.relative_to(ROOT).as_posix(),"sha256":hashlib.sha256(path.read_bytes()).hexdigest(),"visible_pixels":int(np.count_nonzero(np.asarray(im)[...,3]))}
    for stage in ("newborn","young","adult","ancient"):
        definition=json.loads((RES/f"assets/dragonsurvival/skin/default_parts/test_cave_dragon/{stage}.json").read_text(encoding="utf-8"))
        full=Image.new("RGBA",(SIZE,SIZE));glow=Image.new("RGBA",(SIZE,SIZE))
        for key in definition["parts"].values():
            full=Image.alpha_composite(full,stage_assets[key])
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
