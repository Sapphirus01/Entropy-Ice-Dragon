# Sapphirus · 熵序冰弹

以批准的 Sapphirus 深钴蓝皮肤、南海设定图和桐屿像素名片为设计证据。压缩的钴蓝冰核外有四瓣相向收束的立体冰壳；只有靠局部 -Y 的前瓣透明，内含小紫晶核。由另一侧看，紫核会被完整蓝冰瓣正确遮挡，候选不会通过发光或整体变透明掩盖这一结构。

- 目标预算：8 × 8 × 18.5 Blockbench units；16 units = 1 block。实际旋转范围 -3.409095, -3.30894, -7.44 → 3.409095, 3.30894, 10.738613。
- 15 个可编辑 cuboid；主轴 +Z；pivot [0, 0, 0]；先 X 后 Y 后 Z 旋转。
- 独立材料：ice、edge、core、glass，全部 32²，UUID 面绑定、相对文件路径与嵌入 PNG 同时保存。冰体主岛 u8..24、暗侧 u0..8；紫芯/刃脊使用中央亮岛；鳞面按模型范围取样，旋转晶面独立排纹；不保证跨旋转面的严格连续或无拉伸。核心、刃脊与刻痕分别进入对应材质主岛，避免依赖没有进入面 UV 的装饰标记。
- 保留 renderer 元数据 {"extra_scale":1.7,"owner_scale":"modelRelativeTo(owner, SCALE_AT_GROWTH_50)","crystal_tint":"0xE6FFFFFF"}，未烘入额外缩放。薄晶片可以小于旧厚度预算。
- 背面采用同族切面，深度与背侧为从平面参考合理推断；只供候选挑选。未运行 Blockbench GUI、Minecraft、Gradle、测试或验证器；未导出 runtime JSON/Java，未改 src。实体 Java 几何/atlas 在选定后需重新布局，不能套旧 Java UV。
- 保持现有 fixed / renderer / 龙龄缩放；候选仅调整几何与美术。
