"""Author cuboid assets with the existing, unmodified shard atlas; no game datagen."""
from pathlib import Path
import base64
import hashlib
import json
import uuid

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
ASSETS = ROOT / 'src/main/resources/assets/entropy_ice_dragon'
TEXTURE = ASSETS / 'textures/item/entropy_order_fragment.png'
TILES = {'body': (2, 2), 'plate': (38, 2), 'edge': (74, 2),
         'dark': (110, 2), 'core': (182, 2), 'gold': (218, 2)}


def box(parts, name, x, y, z, w, h, d, material):
    parts.append(dict(name=name, from_=[x + 8, y + 8, z + 8],
                      to=[x + w + 8, y + h + 8, z + d + 8], material=material))


def core():
    p = []
    for i, width in enumerate([.5, 1.1, 1.7, 2, 1.8, 1.3, .7]):
        y = i - 3.5
        box(p, f'core_body_{i}', -width, y, -1.25, width * 2, 1, 2.5, 'body')
        box(p, f'raised_blue_{i}', -width * .64, y, 1.25, width * 1.28, 1, .4, 'plate')
        box(p, f'violet_seam_{i}', -.16, y, 1.65, .32, 1, .13, 'core')
    box(p, 'ice_tip', -.3, 3.5, -.5, .6, 1, 1, 'edge')
    box(p, 'small_root_binding', -.65, -3.7, -.9, 1.3, .5, 1.8, 'gold')
    return p


def prong():
    p = []
    # One right half. The renderer rotates a second copy by 180 degrees around Y.
    for i, (x, width) in enumerate([(0, 1.7), (.2, 2), (.5, 2.1), (.9, 1.8),
                                   (1.3, 1.3), (1.7, .8), (1.95, .35)]):
        y = i - 3.5
        box(p, f'fork_body_{i}', x, y, -.95, width, 1, 1.9, 'body')
        box(p, f'fork_face_{i}', x + .12, y, .95, max(.1, width - .24), 1, .28, 'plate')
        box(p, f'icy_cut_{i}', x, y, 1.23, min(.28, width), 1, .14, 'edge')
        # Both faces are finished: the opposite half is rotated, not negatively scaled.
        box(p, f'fork_back_{i}', x + .12, y, -1.23, max(.1, width - .24), 1, .28, 'plate')
        box(p, f'icy_back_cut_{i}', x, y, -1.37, min(.28, width), 1, .14, 'edge')
        if i in (1, 2):
            box(p, f'recess_{i}', x + .32, y, 1.24, .32, .85, .06, 'core')
            box(p, f'back_recess_{i}', x + .32, y, -1.30, .32, .85, .06, 'core')
    return p


def crack():
    p = []
    # Five asymmetric branches form one shallow raised frost scar, not a rectangular plate.
    for arm, (sx, sy, length) in enumerate([(1, 1, 5), (-1, 1, 4), (1, -1, 4),
                                          (-1, -1, 3), (0, 1, 3)]):
        for step in range(0 if arm == 0 else 1, length):
            x, y = sx * step * .8, sy * step
            width = max(.35, 1.6 - step * .25)
            box(p, f'fracture_{arm}_{step}', x - width / 2, y - .5, -.4,
                width, 1, .8, 'body')
            box(p, f'cut_{arm}_{step}', x - .12, y - .4, .4, .24, .8, .15, 'edge')
    box(p, 'sealed_violet_center', -.36, -.4, .56, .72, .8, .12, 'core')
    return p


def publish(name, parts):
    texture = TEXTURE.read_bytes()
    tid = str(uuid.uuid5(uuid.NAMESPACE_URL, name + '/texture'))
    elements, runtime = [], []
    for i, part in enumerate(parts):
        u, v = TILES[part['material']]
        uv = [u + 4, v + 8, u + 20, v + 40]
        faces = {face: dict(uv=uv, texture=tid)
                 for face in ['north', 'south', 'east', 'west', 'up', 'down']}
        element = dict(name=part['name'], type='cube', uuid=str(uuid.uuid5(uuid.NAMESPACE_URL, f'{name}/{i}')),
                       **{'from': part['from_'], 'to': part['to']}, origin=[8, 8, 8],
                       rotation=[0, 0, 0], box_uv=False, rescale=False, faces=faces)
        elements.append(element)
        runtime.append({'from': part['from_'], 'to': part['to'], 'shade': True,
                        'faces': {f: {'uv': [n / 16 for n in uv], 'texture': '#material'} for f in faces}})
    directory = HERE / name
    directory.mkdir(parents=True, exist_ok=True)
    model = dict(meta=dict(format_version='5.0', model_format='free', box_uv=False), name=name,
                 resolution=dict(width=256, height=256), elements=elements,
                 outliner=[e['uuid'] for e in elements], animations=[],
                 textures=[dict(uuid=tid, id='0', name=TEXTURE.name, width=256, height=256,
                                uv_width=256, uv_height=256, mode='bitmap',
                                source='data:image/png;base64,' + base64.b64encode(texture).decode())])
    plan = dict(name=name, target_size=dict(blockbench_units=[16, 16, 16]), pivot=[8, 8, 8],
                long_axis='+Y', front='+Z', texture=str(TEXTURE.relative_to(ROOT)).replace('\\', '/'),
                texture_sha256=hashlib.sha256(texture).hexdigest(), cubes=parts)
    resource = dict(ambientocclusion=False, render_type='minecraft:cutout',
                    textures=dict(material='entropy_ice_dragon:item/entropy_order_fragment',
                                  particle='entropy_ice_dragon:item/entropy_order_fragment_particle'), elements=runtime)
    for file, obj in [(directory / 'model.bbmodel', model), (directory / 'plan.json', plan),
                      (ASSETS / f'models/entity/{name}.json', resource)]:
        file.write_text(json.dumps(obj, indent=2) + '\n', encoding='utf-8')
    return dict(name=name, cuboids=len(parts), plan=plan)


if __name__ == '__main__':
    result = [publish('entropy_timeline_core', core()), publish('entropy_timeline_prong', prong()),
              publish('entropy_avatar_crack', crack())]
    (HERE / 'parts.json').write_text(json.dumps(result, indent=2) + '\n', encoding='utf-8')
    print(json.dumps([{'name': r['name'], 'cuboids': r['cuboids']} for r in result]))
