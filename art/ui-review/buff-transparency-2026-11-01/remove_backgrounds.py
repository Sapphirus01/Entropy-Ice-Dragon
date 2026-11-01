"""User-authorized, deterministic alpha-only cleanup of existing 18px icons.

Exact palette masks are reviewed per artwork; no global brightness threshold,
resampling, RGB changes, or modification of the fifteen supplied replacement icons.
"""
from pathlib import Path
from collections import Counter
import hashlib
import json
import re
import zipfile

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
ICONS = ROOT / 'src/main/resources/assets/entropy_ice_dragon/textures/mob_effect'
BACKUP = HERE / 'before'
GROUPS = [
    (['chaos_pulse', 'entropy_chaos', 'entropy_time'],
     '1e1671 342b9b 4036af 4a3fbe 564bcf 6e62f0 211c4c'),
    (['core_strain', 'penalty'], '1e1671 2b1fb0 382ad8 3225c6'),
    (['entropy_exile_breath_control', 'exile'],
     '1e1671 342b9b 4036af 564bcf 4a3fbe 211c4c'),
    (['entropy_ice_area_cast', 'time_slow'], '1e1671 2b1fb0 3225c6 382ad8'),
    (['entropy_order_missile', 'time_stop'], '1e1671 2b1fb0 382ad8 3225c6 3e2eed'),
    (['entropy_ice_avatar_cast'], '241b80 342b9b 4036af 695ee0 5b50d3 4c42c3'),
    (['entropy_ice_condensation'], '1e1671 342b9b 4036af 564bcf 6358e0 211c4c 5c1671 812b9b 9336af'),
    (['entropy_ice_timeline_cast'], '1e1671 342b9b 4036af 695ee0 5b50d3'),
    (['entropy_reverse_scale_cast'], '1e1671 342b9b 4036af 5b50d3 695ee0 4c42c3 564bcf'),
    (['entropy_rift_leap_cast'], '1e1671 342b9b 4036af 5b50d3 4c42c3'),
]


def sha(data):
    return hashlib.sha256(data).hexdigest()


def save_json(path, value):
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')


def preview(files, path, both):
    language = json.loads((ROOT / 'src/main/resources/assets/entropy_ice_dragon/lang/zh_cn.json').read_text(encoding='utf-8'))
    font = ImageFont.truetype('C:/Windows/Fonts/msyh.ttc', 17)
    small = ImageFont.truetype('C:/Windows/Fonts/consola.ttf', 12)
    cell_w, cell_h, columns = (280, 220, 4) if both else (240, 238, 4)
    sheet = Image.new('RGB', (cell_w * columns, 58 + ((len(files) + columns - 1) // columns) * cell_h), '#202733')
    draw = ImageDraw.Draw(sheet)
    draw.text((18, 15), 'Buff 图标透明底 · 左原图 / 右修改后' if both else '本次修改的 16 个 Buff 图标 · 棋盘格仅用于展示透明区域', font=font, fill='white')
    for i, name in enumerate(files):
        x, y = (i % columns) * cell_w, 58 + (i // columns) * cell_h
        chinese = re.sub(r'§.', '', language.get('effect.entropy_ice_dragon.' + name, name))
        draw.text((x + 12, y + 7), chinese, font=font, fill='#e1f4ff')
        draw.text((x + 12, y + cell_h - 37), name, font=small, fill='#b6cddd')
        draw.text((x + 12, y + cell_h - 20), '18 x 18 RGBA', font=small, fill='#a9bbc8')
        for j, image in enumerate([BACKUP / (name + '.png'), ICONS / (name + '.png')] if both else [ICONS / (name + '.png')]):
            size = 108 if both else 144
            bx = x + 18 + j * 134 if both else x + 48
            by = y + 37
            for yy in range(0, size, 9):
                for xx in range(0, size, 9):
                    shade = 75 if (xx // 9 + yy // 9) % 2 else 104
                    draw.rectangle((bx + xx, by + yy, bx + xx + 8, by + yy + 8), fill=(shade, shade, shade))
            enlarged = Image.open(image).convert('RGBA').resize((size, size), Image.Resampling.NEAREST)
            sheet.paste(enlarged, (bx, by), enlarged)
    sheet.save(path)


def main():
    backup_manifest = HERE / 'backup-manifest.json'
    prior_path = HERE / 'changes.json'
    prior = json.loads(prior_path.read_text(encoding='utf-8')) if prior_path.exists() else None
    if not backup_manifest.exists():
        BACKUP.mkdir(parents=True, exist_ok=True)
        snapshot = []
        for source in sorted(ICONS.glob('*.png')):
            target = BACKUP / source.name
            data = source.read_bytes()
            if target.exists() and target.read_bytes() != data:
                raise RuntimeError('Refuse to overwrite an existing backup: ' + source.name)
            target.write_bytes(data)
            snapshot.append({'file': source.name, 'sha256': sha(data), 'bytes': len(data)})
        save_json(backup_manifest, {'date': '2026-11-01', 'scope': 'Entire mob_effect directory before alpha cleanup', 'files': snapshot})
        with zipfile.ZipFile(HERE / 'buff-icons-before.zip', 'w', zipfile.ZIP_DEFLATED) as archive:
            for entry in snapshot:
                archive.write(BACKUP / entry['file'], entry['file'])
            archive.write(backup_manifest, 'backup-manifest.json')
    snapshot = json.loads(backup_manifest.read_text(encoding='utf-8'))['files']
    if len(snapshot) != 35:
        raise RuntimeError('Unexpected backup inventory; inspect before modifying')
    for entry in snapshot:
        original = (BACKUP / entry['file']).read_bytes()
        assert sha(original) == entry['sha256']
        old_result = next((x for x in prior['changed'] if x['file'] == entry['file']), None) if prior else None
        expected = old_result['after_sha256'] if old_result else entry['sha256']
        if sha((ICONS / entry['file']).read_bytes()) != expected:
            raise RuntimeError('Icon changed outside this revision: ' + entry['file'])

    integration = json.loads((HERE.parent / 'entropy-ui-2026-11-01/integration.json').read_text(encoding='utf-8'))
    protected = {Path(x['target']).name for x in integration['files'] if '/mob_effect/' in x['target']}
    changed = []
    for names, colors in GROUPS:
        palette = {tuple(bytes.fromhex(c)) for c in colors.split()}
        assert len({sha((BACKUP / (name + '.png')).read_bytes()) for name in names}) == 1
        for name in names:
            filename = name + '.png'
            assert filename not in protected
            source = Image.open(BACKUP / filename).convert('RGBA')
            assert source.size == (18, 18) and source.getchannel('A').getextrema() == (255, 255)
            result = source.copy()
            removed = 0
            for y in range(source.height):
                for x in range(source.width):
                    rgba = source.getpixel((x, y))
                    if rgba[:3] in palette:
                        result.putpixel((x, y), (*rgba[:3], 0))
                        removed += 1
            assert 0 < removed < 324
            result.save(ICONS / filename)
            changed.append({'file': filename, 'before_sha256': sha((BACKUP / filename).read_bytes()),
                            'after_sha256': sha((ICONS / filename).read_bytes()),
                            'transparent_pixels_added': removed, 'size': [18, 18],
                            'background_palette': colors.split(), 'rgb_unchanged': True})
    all_changed = {x['file'] for x in changed}
    unchanged = [x['file'] for x in snapshot if x['file'] not in all_changed]
    for filename in unchanged:
        assert (ICONS / filename).read_bytes() == (BACKUP / filename).read_bytes()
    save_json(prior_path, {'method': 'User-authorized alpha-only exact per-artwork palette masks; all RGB and dimensions preserved.',
                          'changed': changed, 'unchanged': unchanged,
                          'backup_zip_sha256': sha((HERE / 'buff-icons-before.zip').read_bytes()),
                          'game_validation': 'Not run; IDEA owns build and Minecraft verification.'})
    files = [x['file'][:-4] for x in changed]
    preview(files, HERE / 'after.png', False)
    preview(files, HERE / 'comparison.png', True)
    print(json.dumps({'backed_up': len(snapshot), 'modified': len(changed), 'unchanged': len(unchanged)}, ensure_ascii=False))


if __name__ == '__main__':
    main()
