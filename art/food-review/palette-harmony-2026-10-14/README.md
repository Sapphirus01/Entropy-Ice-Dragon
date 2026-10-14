# 食品与材料贴图配色统一（2026-10-14）

本轮仅修改 `EIDItems` 注册的 23 张食品、材料与种子 **item** 贴图。`EntropyFoodService` 中的食品条目用于交叉核对；冰锥、鳞片、弹丸、龙头、技能、UI 及浆果灌木 block 生长纹理均不在范围内。

规则：逐像素调整色相与饱和度，保持每张图的 16×16 尺寸、每一像素的 alpha、非透明掩码和最大 RGB 通道（明暗级别）。冰蓝、钴蓝、靛蓝贯穿全组；紫色留给浆果和高熵菜品；酥皮、碗、蜂蜜的暖色降饱和；薄荷、莓果与辣椒保留食材识别色。没有移动、重绘或生成像素。

- `backup/`：正式贴图修改前的原始 23 张 PNG。
- `before.png`、`after.png`、`comparison.png`：从备份与实际写入的正式贴图制作的最近邻放大图。
- `manifest.json`：逐图来源和结果 SHA-256、变更像素数、尺寸、alpha、掩码、明暗与写入后回读检查。
- `recolor.py`：可复现的确定性变换。需本地现有 Python 3 和 Pillow；执行 `python recolor.py --preview` 仅生成审查图及清单，执行 `python recolor.py --apply` 写入正式贴图。重复应用会确认正式图与目标像素一致；遇到其他改动则停止。

本轮只做素材静态检查与对照图人工查看；游戏内物品栏、GUI 缩放和各光照环境仍须在 IntelliJ IDEA 启动 Minecraft 后验收。
