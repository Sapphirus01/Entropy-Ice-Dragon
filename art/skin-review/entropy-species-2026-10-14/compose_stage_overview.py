"""Compose the four existing bind-pose PNGs, without re-rendering geometry."""

import hashlib
import json
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


def main():
    base = Path(__file__).resolve().parent
    canvas = Image.new("RGB", (2300, 2100), (12, 19, 33))
    draw = ImageDraw.Draw(canvas)

    def font(size):
        return ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", size)

    draw.text((36, 22), "熵冰龙 · 四阶段种族皮肤", font=font(48), fill=(213, 236, 250))
    draw.text((38, 88), "同一共享模型上的皮肤对照 · 不模拟不同年龄的游戏体型比例",
              font=font(27), fill=(151, 181, 207))
    records = []
    stages = [("newborn", "初生 / NEWBORN"), ("young", "青年 / YOUNG"),
              ("adult", "成年 / ADULT"), ("ancient", "远古 / ANCIENT")]
    for index, (stage, label) in enumerate(stages):
        x, y = 25 + index % 2 * 1150, 180 + index // 2 * 940
        image_path = base / f"{stage}-bind-preview.png"
        source = Image.open(image_path).convert("RGB")
        # The source pair is 2200 px wide, with the three-quarter view right.
        canvas.paste(source.crop((1100, 92, 2200, 939)), (x, y))
        draw.text((x + 15, y - 49), label, font=font(31), fill=(199, 218, 238))
        metadata = json.loads(image_path.with_suffix(".json").read_text(encoding="utf-8"))
        records.append({"stage": stage, "preview": image_path.name,
                        "preview_sha256": hashlib.sha256(image_path.read_bytes()).hexdigest(),
                        "texture_sha256": metadata["texture_sha256"]})
    draw.text((38, 2010), "离线静态 UV 美术预览：不代表游戏内灯光、发光层、动作或最终运行效果。",
              font=font(27), fill=(183, 198, 218))
    draw.text((38, 2052), "模型来源：Dragon Survival 2.0.51；皮肤：金鞘流线长角 / 无装饰翼膜 / 龙瞳 / 淡金。",
              font=font(23), fill=(134, 160, 187))
    canvas.save(base / "stage-overview.png")
    (base / "stage-overview.json").write_text(json.dumps(
        {"kind": "offline skin comparison, not age-size simulation", "images": records},
        ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(records, indent=2))


if __name__ == "__main__":
    main()
