"""User-authorized, deterministic pixel-art revision; no resampling of the artwork."""

from __future__ import annotations

import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path

from PIL import Image, ImageDraw


HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
RUNTIME = ROOT / 'src/main/resources/assets/entropy_ice_dragon/textures/gui/custom/altar/entropy_ice/altar_icon.png'
ORIGINAL_HASH = 'f7518690b6c15ef74e2a749c7ef839d656ca0a41df030ee7818f0f5136e8c124'


def digest(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def rgb(value: str) -> tuple[int, int, int]:
    return tuple(bytes.fromhex(value.lstrip('#')))


RAMPS = {
    'blue': ['111C3B', '1B2B5E', '233B7F', '2B4A99', '345BB4', '487AC9', '74ACDF'],
    'gold': ['5C3C4F', '81524D', 'A36E4F', 'BD8A52', 'D6AB64', 'E7C77F', 'F1DEA8'],
    'energy': ['17294E', '263B78', '354C9F', '4D5CB4', '7268C2', '9B85D4', 'C0B0E5'],
    'seam': ['3D244F', '583165', '743F7B', '8E528E', 'A5689F', 'BE87B1'],
    'ice': ['214F72', '2E7D9E', '3CACCA', '65D6E0', '9FE7E8', 'D0F3F0'],
    'mist': ['254567', '345D88', '4E7BAB', '76A6CC', 'A4D3E5', 'DAF4F5'],
    'beam': ['244669', '386F95', '66AFC4', '98DCE7', 'C6F4F4', 'EDFEFB'],
}
RAMPS = {key: [rgb(color) for color in colors] for key, colors in RAMPS.items()}


def color_at(role: str, value: float) -> tuple[int, int, int]:
    colors = RAMPS[role]
    index = max(0, min(len(colors) - 1, round(value * (len(colors) - 1))))
    return colors[index]


def energy_boundary(y: int) -> float:
    nodes = [(80, 10), (88, 20), (94, 26), (102, 27), (112, 27), (122, 25), (130, 20), (140, 24), (147, 28)]
    for (y0, x0), (y1, x1) in zip(nodes, nodes[1:]):
        if y0 <= y <= y1:
            return x0 + (x1 - x0) * (y - y0) / (y1 - y0)
    return 10


def material(x: int, y: int, pixel: tuple[int, ...]) -> tuple[str | None, float]:
    r, g, b = pixel[:3]
    if y < 43 or (r < 23 and g < 80 and b < 120):
        return None, 0
    purple = r > 65 and r > g * 1.4 and b > g * 1.2
    cyan = g > 40 and g > r * 1.18 and g >= b * .72 and b >= g * .95
    gold = r > 90 and r > b * 1.4 and g > b * 1.25
    blue = b > r * 1.25 and b > g * 1.12

    if purple:
        if y >= 81 and x <= energy_boundary(y):
            return 'energy', max(0, min(1, (r - 90) / 140))
        return 'seam', max(0, min(1, (r - 85) / 140))
    if gold:
        return 'gold', max(0, min(1, (r - 125) / 140))
    if cyan or (min(r, g, b) >= 230 and y >= 74):
        # Existing ice-breath streak: retain its bright core and exact pixel path.
        if 74 <= y <= 120 and x < 33 and abs(x - .755 * (116 - y)) <= 4:
            return 'beam', max(0, min(1, (max(r, g, b) - 90) / 170))
        if y >= 89 or (60 <= y <= 86 and x <= 14):
            return 'mist', max(0, min(1, (max(r, g, b) - 60) / 200))
        if x >= 29 and 43 <= y <= 79:
            luminance = .2126 * r + .7152 * g + .0722 * b
            return 'ice', max(0, min(1, (luminance - 55) / 200))
    if blue:
        return 'blue', max(0, min(1, (b - 70) / 160))
    return None, 0


def render() -> dict:
    source = HERE / 'before/altar_icon.png'
    if digest(source) != ORIGINAL_HASH:
        raise RuntimeError('Original backup differs; do not repaint an unknown baseline.')
    original = Image.open(source).convert('RGBA')
    if original.size != (49, 294):
        raise RuntimeError('Unexpected atlas dimensions.')
    top = original.crop((0, 0, 49, 147))
    edited = top.copy()
    roles = Counter()
    for y in range(147):
        for x in range(49):
            role, value = material(x, y, top.getpixel((x, y)))
            if role:
                edited.putpixel((x, y), (*color_at(role, value), 255))
                roles[role] += 1

    # Keep a one-pixel icy edge alongside the existing breath core.
    beam_edge_pixels = 0
    for y in range(74, 121):
        xs = [x for x in range(49) if material(x, y, top.getpixel((x, y)))[0] == 'beam']
        if xs:
            edited.putpixel((min(xs), y), (*rgb('98DCE7'), 255))
            beam_edge_pixels += 1

    # Eye: small violet iris, forward/lower dark pupil and a readable upper brow.
    details = {
        (26, 68): '182345', (27, 68): '182345', (28, 68): '223568',
        (26, 69): 'BD82DD', (27, 69): '151D38', (28, 69): 'D4B0EA',
        (26, 70): '744F91', (27, 70): '151D38', (28, 70): '9A65B3',
        (27, 71): '223568',
        (15, 83): '182345', (16, 83): '182345', (15, 84): '223568',
    }
    # Sparse gold edges follow the existing neck-scale terraces, not a new motif.
    for x, y in [(45, 101), (46, 102), (44, 111), (45, 112), (43, 121), (44, 122), (45, 132), (46, 133), (47, 141)]:
        if material(x, y, top.getpixel((x, y)))[0] == 'blue':
            details[(x, y)] = 'C3A16B' if y % 2 else 'A78459'
    for point, color in details.items():
        edited.putpixel(point, (*rgb(color), 255))

    atlas = Image.new('RGBA', (49, 294))
    atlas.paste(edited, (0, 0))
    grayscale = edited.convert('L').convert('RGBA')
    atlas.paste(grayscale, (0, 147))
    edited.save(HERE / 'portrait-color.png')
    atlas.save(HERE / 'altar_icon-refined.png')

    # Nearest-neighbor views only: do not smooth or rescale the runtime pixels.
    scale = 6
    canvas = Image.new('RGB', (49 * scale * 2 + 52, 147 * scale + 72), '#19202D')
    draw = ImageDraw.Draw(canvas)
    draw.text((16, 14), 'BEFORE', fill='#D7E2F1')
    draw.text((49 * scale + 36, 14), 'REFINED', fill='#D7E2F1')
    canvas.paste(top.resize((49 * scale, 147 * scale), Image.Resampling.NEAREST), (16, 42))
    canvas.paste(edited.resize((49 * scale, 147 * scale), Image.Resampling.NEAREST), (49 * scale + 36, 42))
    canvas.save(HERE / 'comparison.png')
    atlas.resize((49 * 4, 294 * 4), Image.Resampling.NEAREST).save(HERE / 'atlas-preview.png')

    changed = sum(a != b for a, b in zip(top.get_flattened_data(), edited.get_flattened_data()))
    protected = all(top.getpixel((x, y)) == edited.getpixel((x, y)) for y in range(43) for x in range(49))
    candidate_hash = digest(HERE / 'altar_icon-refined.png')
    background_points = [(x, y) for y in range(147) for x in range(49)
                         if (lambda p: p[0] < 23 and p[1] < 80 and p[2] < 120)(top.getpixel((x, y)))]
    background_unchanged = all(top.getpixel(point) == edited.getpixel(point) for point in background_points)
    grayscale_aligned = all(atlas.getpixel((x, y + 147)) == grayscale.getpixel((x, y))
                            for y in range(147) for x in range(49))
    report = {
        'method': 'User-authorized local pixel refinement; no AI image generation and no interpolation of runtime artwork.',
        'original_sha256': ORIGINAL_HASH,
        'candidate_sha256': candidate_hash,
        'atlas_size': list(atlas.size),
        'top_pixels_changed': changed,
        'protected_top_rows': 43,
        'protected_top_unchanged': protected,
        'protected_dark_background_pixels': len(background_points),
        'protected_dark_background_unchanged': background_unchanged,
        'material_pixel_counts': dict(roles),
        'detail_pixels': len(details),
        'breath_edge_pixels': beam_edge_pixels,
        'grayscale_derived_from_same_color_pixels': grayscale_aligned,
        'alpha_extrema': list(atlas.getchannel('A').getextrema()),
        'game_validated': False,
        'installed': digest(RUNTIME) == candidate_hash,
    }
    if not (protected and background_unchanged and grayscale_aligned):
        raise RuntimeError('Protected background or state-pair contract changed.')
    (HERE / 'inspection.json').write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    return report


def install(report: dict) -> None:
    current = digest(RUNTIME)
    if current not in (ORIGINAL_HASH, report['candidate_sha256']):
        raise RuntimeError('Runtime resource changed outside this revision; stop without overwriting.')
    RUNTIME.write_bytes((HERE / 'altar_icon-refined.png').read_bytes())
    report['installed'] = True
    report['runtime_sha256'] = digest(RUNTIME)
    (HERE / 'inspection.json').write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--install', action='store_true')
    args = parser.parse_args()
    result = render()
    if args.install:
        install(result)
    print(json.dumps(result, ensure_ascii=False, indent=2))
