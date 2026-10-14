# Sapphirus · 熵冰鳞

以批准的 Sapphirus 深钴蓝皮肤、南海设定图和桐屿像素名片为设计证据。填实的深蓝鳞片用重叠V形纹理和一块低浮雕覆片表达护甲层次；冰青中脊分三段收窄且不贯穿两端，小紫晶 lens 与两条短刻痕嵌在鳞面中。两点局部金色只用于鳞片接点；本件没有透明材质或珠宝包边。

- 目标预算：16.5 × 21.5 × 2.7 Blockbench units；16 units = 1 block。实际旋转范围 -0.25, -2.75, 7.3 → 16.25, 18.75, 9.075。
- 18 个可编辑 cuboid；主轴 +Y；pivot [8, 8, 8]；先 X 后 Y 后 Z 旋转。
- 独立材料：edge、core、scale、gold，全部 32²，UUID 面绑定、相对文件路径与嵌入 PNG 同时保存。冰体主岛 u8..24、暗侧 u0..8；紫芯/刃脊使用中央亮岛；鳞面按模型范围取样，旋转晶面独立排纹；不保证跨旋转面的严格连续或无拉伸。核心、刃脊与刻痕分别进入对应材质主岛，避免依赖没有进入面 UV 的装饰标记。
- 保留 renderer 元数据 {"extra_scale":1,"owner_scale":"lowGrowthModelRelativeTo(owner, SCALE_AT_GROWTH_70)","item_fixed_scale":1.35,"item_fixed_rotation":[0,180,0]}，未烘入额外缩放。薄晶片可以小于旧厚度预算。
- 背面采用同族切面，深度与背侧为从平面参考合理推断；只供候选挑选。未运行 Blockbench GUI、Minecraft、Gradle、测试或验证器；未导出 runtime JSON/Java，未改 src。实体 Java 几何/atlas 在选定后需重新布局，不能套旧 Java UV。
- 保持现有 fixed / renderer / 龙龄缩放；候选仅调整几何与美术。
