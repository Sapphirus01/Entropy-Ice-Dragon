"""Offline composition of packaged UI pixels; not a Minecraft render."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
TEX = ROOT / "src/main/resources/assets/entropy_ice_dragon/textures"
canvas = Image.new("RGB", (1100, 910), (20, 27, 42))
draw = ImageDraw.Draw(canvas)
font = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 21)
small = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 17)
title = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 28)


def text(x, y, value, large=False):
    draw.text((x, y), value, font=title if large else font, fill=(210, 226, 248))


def sprite(image, x, y, scale=6, checker=True):
    if checker:
        for row in range(image.height):
            for col in range(image.width):
                shade = 45 if (row // 2 + col // 2) % 2 else 55
                draw.rectangle((x + col * scale, y + row * scale,
                                x + (col + 1) * scale - 1, y + (row + 1) * scale - 1),
                               fill=(shade, shade + 4, shade + 10))
    enlarged = image.resize((image.width * scale, image.height * scale), Image.Resampling.NEAREST)
    canvas.paste(enlarged, (x, y), enlarged)


text(28, 20, "熵冰龙 · 界面素材补充", True)
draw.text((28, 62), "离线资源预览 · 原像素整数倍放大 · 非游戏截图", font=small, fill=(143, 164, 192))
text(28, 109, "体型小龙（五种体型共用）")
sprite(Image.open(TEX / "gui/custom/body/entropy_ice_dragon.png").convert("RGBA").crop((0, 0, 25, 25)), 28, 151, 5)
text(390, 109, "缺陷栏 · 熵蚀冰核")
sprite(Image.open(TEX / "gui/sprites/penalties/entropy_corroded_core.png").convert("RGBA"), 390, 151, 4)
text(28, 306, "饥饿值与饱和度")
atlas = Image.open(TEX / "gui/custom/food_icons/entropy_ice_food_icons.png").convert("RGBA")
cells = [(36, "整格饥饿"), (45, "半格饥饿"), (0, "空格"),
         (27, "整格饱和"), (9, "半格饱和"), (18, "少量饱和")]
for i, (offset, label) in enumerate(cells):
    x = 28 + i * 175
    sprite(atlas.crop((offset, 0, offset + 9, 9)), x, 355, 8)
    draw.text((x, 437), label, font=small, fill=(191, 210, 236))

text(28, 483, "魔力条 · 按实际熵值切换")
for col, label in enumerate(("完整", "预留", "恢复", "耗尽")):
    draw.text((282 + col * 105, 533), label, font=small, fill=(191, 210, 236))
for row, (phase, label) in enumerate((("low", "低熵 < 8 · 蓝白"), ("medium", "中熵 8–<14 · 蓝"), ("high", "高熵 ≥14 · 紫"))):
    y = 566 + row * 104
    text(28, y + 14, label)
    phase_root = TEX / "gui/custom/mana_icons/entropy_phases" / phase
    images = {state: Image.open(phase_root / (state + ".png")).convert("RGBA")
              for state in ("full", "reserved", "recovery", "empty")}
    for col, state in enumerate(images):
        sprite(images[state], 282 + col * 105, y, 6)
    for i, state in enumerate(("full",) * 5 + ("reserved", "recovery", "empty", "empty")):
        sprite(images[state], 740 + i * 36, y + 12, 4, False)
draw.text((28, 882), "空饥饿格由整格原图降低透明度得到；其余素材保留原色。", font=small, fill=(143, 164, 192))
canvas.save(HERE / "preview.png")
print(HERE / "preview.png")
