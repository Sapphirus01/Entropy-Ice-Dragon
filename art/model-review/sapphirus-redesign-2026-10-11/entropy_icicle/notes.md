# Sapphirus · 熵冰锥

以批准的 Sapphirus 深钴蓝皮肤、南海设定图和桐屿像素名片为设计证据。长向六棱感的钴蓝晶面形成长短不等的双尖；两条冰青切刃属于实际立体几何。中央小紫晶 lens 藏在晶面围出的窗口内，前方只有一层局部透明冰面。

- 目标预算：4.4 × 24 × 4.4 Blockbench units；16 units = 1 block。实际旋转范围 6.225206, -3.694003, 6.411059 → 9.774794, 19.93, 9.572753。
- 15 个可编辑 cuboid；主轴 +Y；pivot [8, 8, 8]；先 X 后 Y 后 Z 旋转。
- 独立材料：ice、edge、core、glass，全部 32²，UUID 面绑定、相对文件路径与嵌入 PNG 同时保存。冰体主岛 u8..24、暗侧 u0..8；紫芯/刃脊使用中央亮岛；鳞面按模型范围取样，旋转晶面独立排纹；不保证跨旋转面的严格连续或无拉伸。核心、刃脊与刻痕分别进入对应材质主岛，避免依赖没有进入面 UV 的装饰标记。
- 保留 renderer 元数据 {"extra_scale":1.44,"owner_scale":"icicleModelScale(owner)","item_fixed_scale":1.15,"item_fixed_rotation":[90,0,0]}，未烘入额外缩放。薄晶片可以小于旧厚度预算。
- 背面采用同族切面，深度与背侧为从平面参考合理推断；只供候选挑选。未运行 Blockbench GUI、Minecraft、Gradle、测试或验证器；未导出 runtime JSON/Java，未改 src。实体 Java 几何/atlas 在选定后需重新布局，不能套旧 Java UV。
- 保持现有 fixed / renderer / 龙龄缩放；候选仅调整几何与美术。
