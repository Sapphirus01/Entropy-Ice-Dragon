"""Import supplied UI artwork; only lossless canvas fitting where required.

This is an asset copy/adaptation tool, not Minecraft datagen. Original art stays
outside the repository unchanged. Runtime writes have a fixed allowlist below.
"""
from pathlib import Path
from io import BytesIO
import hashlib
import json
import shutil

from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
SOURCE = Path('C:/Users/Administrator/Desktop/Assets/Entropy Ice Dragon')
ASSETS = Path('src/main/resources/assets/entropy_ice_dragon')
STAGE = ASSETS / 'textures/gui/custom/stage/entropy_ice'
EFFECTS = {
    '时序加速 Buff.png': 'time_acceleration',
    '风暴 Buff.png': 'entropy_ice_storm',
    '冰鳞 Buff.png': 'entropy_ice_scale',
    '化身 Buff.png': 'entropy_ice_avatar',
    '时线 Buff.png': 'timeline',
    '熵增领域 buff.png': 'entropy_increase_area',
    '熵减领域 buff.png': 'entropy_reduction_area',
    '熵冰 buff.png': 'entropy_ice',
    '熵冰之力 Buff.png': 'entropy_ice_power',
    '坚韧 Buff.png': 'entropy_ice_tenacity',
    '法伤盾 Buff.png': 'magic_resistance',
    '回魂 buff.png': 'entropy_ice_revival',
    '熵变 buff.png': 'entropy_change',
    '火抗 Buff.png': 'low_entropy_resistance',
    '熵恒  buff.png': 'entropy_balance_law',
}


def sha(data):
    return hashlib.sha256(data).hexdigest()


def formatted(data):
    return (json.dumps(data, ensure_ascii=False, indent=2) + '\n').encode('utf-8')


def main():
    inventory = json.loads((HERE / 'inventory.json').read_text(encoding='utf-8'))
    loose = {x['path']: x for x in inventory['records'] if x['source_kind'] == 'file'}
    previous_file = HERE / 'integration.json'
    previous = json.loads(previous_file.read_text(encoding='utf-8')) if previous_file.exists() else None
    if previous:
        for item in previous['files']:
            target = ROOT / item['target']
            if not target.exists() or sha(target.read_bytes()) != item['sha256']:
                raise RuntimeError('Runtime edited since this import: ' + item['target'])

    pending = []

    def imported(source_name, target, operation='copy'):
        source_name = source_name.replace('\\', '/')
        record = loose.get(source_name)
        if record is None:
            raise RuntimeError('Not in loose-file inventory: ' + source_name)
        raw = (SOURCE / source_name).read_bytes()
        if sha(raw) != record['sha256']:
            raise RuntimeError('Source changed since inventory: ' + source_name)
        image = Image.open(BytesIO(raw)).convert('RGBA')
        if operation == 'cast_canvas':
            if image.size != (197, 46) or image.getchannel('A').crop((0, 0, 1, 46)).getbbox():
                raise RuntimeError('Cast crop would lose visible artwork')
            adapted = Image.new('RGBA', (196, 47))
            adapted.paste(image.crop((1, 0, 197, 46)), (0, 1))
        elif operation == 'growth_canvas':
            if image.size != (7, 16):
                raise RuntimeError('Unexpected growth crystal dimensions')
            adapted = Image.new('RGBA', (8, 16))
            adapted.paste(image, (0, 0))
        elif operation == 'arrow_canvas':
            if image.size != (9, 14):
                raise RuntimeError('Unexpected growth arrow dimensions')
            adapted = Image.new('RGBA', (12, 16))
            adapted.paste(image, (2 if target.name.startswith('right_') else 1, 1))
        else:
            adapted = image
        output = raw
        if operation != 'copy':
            buffer = BytesIO()
            adapted.save(buffer, format='PNG')
            output = buffer.getvalue()
        pending.append((target, output, {
            'source': source_name, 'source_id': record['id'], 'source_sha256': sha(raw),
            'operation': operation, 'source_size': list(image.size), 'size': list(adapted.size),
        }))

    for filename, stage in [('一级 改.png', 'newborn'), ('二级 改.png', 'young'),
                            ('三级 改.png', 'adult'), ('四级 改.png', 'ancient')]:
        imported(filename, STAGE / f'{stage}_stage.png')
    imported('灵魂容器.png', ASSETS / 'textures/item/entropy_ice_dragon_soul.png')
    imported('法条.png', ASSETS / 'textures/gui/custom/casting_bars/entropy_ice/cast_bar.png', 'cast_canvas')
    imported('抉择…….png', ASSETS / 'textures/gui/custom/altar/entropy_ice/altar_icon.png')
    for filename, effect in EFFECTS.items():
        imported('Buff图标/' + filename, ASSETS / f'textures/mob_effect/{effect}.png')
    for filename, target, operation in [
        ('成长条 灰.png', 'point_main.png', 'growth_canvas'),
        ('成长条 (1).png', 'point_hover.png', 'growth_canvas'),
        ('成长条 左 灰.png', 'left_arrow_main.png', 'arrow_canvas'),
        ('成长条 左.png', 'left_arrow_hover.png', 'arrow_canvas'),
        ('成长条 右 灰.png', 'right_arrow_main.png', 'arrow_canvas'),
        ('成长条 右.png', 'right_arrow_hover.png', 'arrow_canvas'),
    ]:
        imported('魔力条 成长条/' + filename, STAGE / target, operation)

    soul_map = {'species': 'dragonsurvival:entropy_ice_dragon',
                'model': 'entropy_ice_dragon:item/entropy_ice_dragon_soul'}
    soul_model = {'parent': 'minecraft:item/generated',
                  'textures': {'layer0': 'entropy_ice_dragon:item/entropy_ice_dragon_soul'}}
    pending.append((ASSETS / 'custom_soul_icons/entropy_ice_dragon.json', formatted(soul_map), {'operation': 'new_soul_mapping'}))
    pending.append((ASSETS / 'models/item/entropy_ice_dragon_soul.json', formatted(soul_model), {'operation': 'new_soul_model'}))

    # Keep existing JSON formatting and unrelated fields byte-for-byte.
    species_path = Path('src/main/resources/data/dragonsurvival/dragonsurvival/dragon_species/entropy_ice_dragon.json')
    species = (ROOT / species_path).read_bytes()
    species = species.replace(b'dragonsurvival:textures/gui/custom/casting_bars/cave/cast_bar.png',
                              b'entropy_ice_dragon:textures/gui/custom/casting_bars/entropy_ice/cast_bar.png')
    species = species.replace(b'dragonsurvival:textures/gui/custom/altar/cave/altar_icon.png',
                              b'entropy_ice_dragon:textures/gui/custom/altar/entropy_ice/altar_icon.png')
    assert json.loads(species)['misc_resources']['ability_bar'] == 'entropy_ice_dragon:textures/gui/custom/casting_bars/entropy_ice/cast_bar.png'
    assert json.loads(species)['misc_resources']['altar_banner'] == 'entropy_ice_dragon:textures/gui/custom/altar/entropy_ice/altar_icon.png'
    pending.append((species_path, species, {'operation': 'species_cast_bar_and_portrait_references'}))
    stage_path = Path('src/main/resources/data/dragonsurvival/data_maps/dragonsurvival/dragon_species/stage_resources.json')
    stages = (ROOT / stage_path).read_bytes()
    for stage in ['newborn', 'young', 'adult', 'ancient']:
        for state in ['main', 'hover']:
            stages = stages.replace(f'dragonsurvival:textures/gui/custom/stage/cave/{stage}_stage_{state}.png'.encode(),
                                    f'entropy_ice_dragon:textures/gui/custom/stage/entropy_ice/{stage}_stage.png'.encode())
    json.loads(stages)
    pending.append((stage_path, stages, {'operation': 'four_stage_head_references'}))

    # All source/hash checks above finish before any runtime asset is replaced.
    manifest = []
    for relative, output, metadata in pending:
        target = ROOT / relative
        backup = HERE / 'before' / relative
        prior = next((x for x in previous['files'] if x['target'] == relative.as_posix()), None) if previous else None
        old_hash = prior['previous_sha256'] if prior else sha(target.read_bytes()) if target.exists() else None
        if target.exists() and not backup.exists() and not previous:
            backup.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(target, backup)
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(output)
        manifest.append({'target': relative.as_posix(), 'sha256': sha(output),
                         'previous_sha256': old_hash, **metadata})
    (HERE / 'integration.json').write_bytes(formatted({
        'source_root': str(SOURCE), 'date': '2026-11-01',
        'files': manifest, 'portrait': 'Supplied by user after initial inventory: 抉择…….png, 49x294, upper hover / lower idle.',
        'scope': '28 supplied images; 32 runtime files. No skill icon, mana, gameplay, version or Java changes.',
    }))
    print(json.dumps({'runtime_files': len(manifest), 'imported_images': sum('source' in x for x in manifest)}, ensure_ascii=False))


if __name__ == '__main__':
    main()
