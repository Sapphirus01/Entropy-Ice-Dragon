# 熵冰龙 · 四套配色候选

本轮针对“配色单调”制作四套完整候选，每套都包含普通熵冰锥、熵乱冰锥、熵序冰弹、熵序碎片和熵冰鳞。沿用上一版的几何、UV、尺寸和缩放信息，重新绘制每套的像素晶面、明暗分区与强调色；金色仍只用于鳞片接点。

## 看图挑选

- [四套 × 五件 PNG 对照](preview.png)：横向看同套五件，纵向比较同件的四种配色。
- [可旋转预览](preview.html)：在浏览器打开本地文件，可切换四套对照或单套、拖动同步旋转、滚轮缩放，以及切换深浅背景。无需网络或本地服务器。
- [SVG 对照](preview.svg)
- [六组两两差异及计算口径](palette-differences.md) · [逐模型、逐视角完整数据](palette-differences.json)

| 方案 | 配色与分布重点 | 原生材质 |
| --- | --- | --- |
| A · 霜白冰蓝 | 霜白大晶面，天青过渡与钴蓝冰影，淡紫晶芯 | [材质板](frostwhite/materials/texture-sheet.png) |
| B · 靛蓝紫晶 | 靛蓝外壳与宝石蓝、紫晶面相接，青色切口、玫紫晶芯 | [材质板](amethyst/materials/texture-sheet.png) |
| C · 青碧冰川 | 青碧主面与深海蓝对切，局部霜白断面、紫色晶芯 | [材质板](glacier/materials/texture-sheet.png) |
| D · 月白堇紫 | 蓝紫、雾紫、珍珠色分层，深浅重心与 A 错开 | [材质板](moonstone/materials/texture-sheet.png) |

![四套实际模型对照](preview.png)

## Blockbench 模型入口

| 方案 | 普通熵冰锥 | 熵乱冰锥 | 熵序冰弹 | 熵序碎片 | 熵冰鳞 |
| --- | --- | --- | --- | --- | --- |
| A · 霜白冰蓝 | [模型](frostwhite/entropy_icicle/model.bbmodel) | [模型](frostwhite/entropy_chaos_icicle/model.bbmodel) | [模型](frostwhite/entropy_order_missile/model.bbmodel) | [模型](frostwhite/entropy_order_fragment/model.bbmodel) | [模型](frostwhite/entropy_ice_scale/model.bbmodel) |
| B · 靛蓝紫晶 | [模型](amethyst/entropy_icicle/model.bbmodel) | [模型](amethyst/entropy_chaos_icicle/model.bbmodel) | [模型](amethyst/entropy_order_missile/model.bbmodel) | [模型](amethyst/entropy_order_fragment/model.bbmodel) | [模型](amethyst/entropy_ice_scale/model.bbmodel) |
| C · 青碧冰川 | [模型](glacier/entropy_icicle/model.bbmodel) | [模型](glacier/entropy_chaos_icicle/model.bbmodel) | [模型](glacier/entropy_order_missile/model.bbmodel) | [模型](glacier/entropy_order_fragment/model.bbmodel) | [模型](glacier/entropy_ice_scale/model.bbmodel) |
| D · 月白堇紫 | [模型](moonstone/entropy_icicle/model.bbmodel) | [模型](moonstone/entropy_chaos_icicle/model.bbmodel) | [模型](moonstone/entropy_order_missile/model.bbmodel) | [模型](moonstone/entropy_order_fragment/model.bbmodel) | [模型](moonstone/entropy_ice_scale/model.bbmodel) |

每个 `.bbmodel` 都含可编辑 cuboid、逐面 UV 和内嵌 PNG，并保留外部材质相对路径。同目录的 `plan.json` 与 `notes.md` 记录尺寸、主轴、材质和接入说明。可按整套选择，也可以在预览中比较后混选单件。

## 20% 的具体含义

“配色结构差异”没有通用百分比标准，本轮采用明确、可复算的明暗布局口径：在相同模型表面位置，颜色由暗/中/浅中的一档换到另一档，且 CIELAB 明度差至少 15，才记作变化。单纯同明度换色相不计入。

背景不计分；六个固定视角下分别统计五件模型，每对方案取五件中最低比例，并要求六对均达到 20%。同时报告变亮、变暗面积，便于判断差异是否只来自整体亮度偏移。计算使用实际模型 UV 和 PNG、固定透明度与中灰底色、关闭光照；它不等于美感评价，也不替代游戏验收。

## 本轮新增文件

全部写入本目录，旧候选与正式资源未修改：

- `frostwhite/`、`amethyst/`、`glacier/`、`moonstone/`：各五组 `model.bbmodel` / `plan.json` / `notes.md`，各六张 32×32 材质、一张材质板、`manifest.json` 和方案 `notes.md`。
- `source/geometry.json`、`source/glass-alpha.json`、`source/README.md`：冻结的共同几何/UV与透明度输入。独立重生成不需要旧候选目录。
- `generate-variants.mjs`、`variants.json`：四套像素绘制源与索引。
- `preview-core.mjs`、`render-palettes.mjs`、`preview.html`、`preview.png`、`preview.svg`：真实几何/材质的预览源与交付图。
- `measure-palette-structure.mjs`、`palette-differences.json`、`palette-differences.md`：本轮指定的配色差异测量源与结果。
- `README.md`：本文件。

重生成顺序为 `generate-variants.mjs` → `measure-palette-structure.mjs` → `render-palettes.mjs`。这些创作脚本会重写本目录对应候选；先保存手工修改。预览源读取当前 `.bbmodel`，直接在 Blockbench 调整后只重生成预览即可；若要重新比较差异，四套仍需使用相同几何、UV与透明度。

## 后续验收

已查看实际模型静态总览，并按上述口径计算配色差异。网页交互和 Blockbench 打开效果尚未人工实测。本轮没有运行 Gradle、Java、Minecraft、构建或项目测试，未接入正式资源、未提交或推送。

选定并接入后，请在 IntelliJ IDEA 中检查材质加载、透明排序、飞行方向、碎片绕转、手持显示及不同龙龄缩放。`.bbmodel` 是通用编辑格式，不能直接覆盖运行时 Java/JSON；尤其熵乱投射物已有宽度 ×0.82、长度 ×28/24 的变换，接入时应避免重复缩放。
