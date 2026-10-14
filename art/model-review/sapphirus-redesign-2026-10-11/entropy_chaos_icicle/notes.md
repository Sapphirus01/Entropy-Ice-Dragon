# Sapphirus · 熵乱冰锥

以批准的 Sapphirus 深钴蓝皮肤、南海设定图和桐屿像素名片为设计证据。八面感的斜晶面中有两片45°中段切面，前晶刃上下略错开，露出更大的紫晶 lens；局部透明窗口封住紫芯，主体钴蓝冰保持不透明，没有武器式额外长刺。

- 目标预算：3.608 × 28 × 3.608 Blockbench units；16 units = 1 block。实际旋转范围 6.63029, -5.699787, 6.61106 → 9.719476, 21.95, 9.248469。
- 16 个可编辑 cuboid；主轴 +Y；pivot [8, 8, 8]；先 X 后 Y 后 Z 旋转。
- 独立材料：ice、edge、core、glass，全部 32²，UUID 面绑定、相对文件路径与嵌入 PNG 同时保存。冰体主岛 u8..24、暗侧 u0..8；紫芯/刃脊使用中央亮岛；鳞面按模型范围取样，旋转晶面独立排纹；不保证跨旋转面的严格连续或无拉伸。核心、刃脊与刻痕分别进入对应材质主岛，避免依赖没有进入面 UV 的装饰标记。
- 保留 renderer 元数据 {"extra_scale":1.44,"owner_scale":"icicleModelScale(owner)","item_fixed_scale":1.15,"item_fixed_rotation":[90,0,0],"shared_entity_width_scale":0.82,"shared_entity_length_scale":1.1666666666666667}，未烘入额外缩放。薄晶片可以小于旧厚度预算。
- 背面采用同族切面，深度与背侧为从平面参考合理推断；只供候选挑选。未运行 Blockbench GUI、Minecraft、Gradle、测试或验证器；未导出 runtime JSON/Java，未改 src。实体 Java 几何/atlas 在选定后需重新布局，不能套旧 Java UV。
- 投射物仍共用普通 24 单位层；chaos renderer 已乘 0.82 与 28/24，对接实体时必须取消候选尺寸内已包含的对应变换，避免双重缩放。
