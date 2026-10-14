# B · 霜鳞 · 熵序碎片

较厚的冰与冷白霜层：肩部更钝、鳞片更像薄甲片，霜只占少数面。

- 目标尺寸：7.778175 × 11 × 7.778175 Blockbench units（16 units = 1 block）；旋转后实际范围 4.110913, 2.5, 4.110913 → 11.889087, 13.5, 11.889087，尺寸 7.778174 × 11 × 7.778174。
- 坐标：主轴 +Y；基准 pivot [8, 8, 8]。所有方块有正厚度，背面与侧面完整。
- 构成：5 个可编辑 cuboid。低熵主体对称；错位只用于熵乱冰锥，碎片的小不规则来自断面。普通六面尖晶与熵乱八面尖晶以 Minecraft 阶梯棱面近似，未用高面数网格。
- 纹理：独立 32 × 32 PNG，最多 5 个克制颜色；固定坐标的 1–2 像素冰裂与离散高光，最近邻像素。冰面 alpha=232/255，侧面颜色略深；不使用噪点或贴图渐变。
- 本体尺寸没有烘入额外 renderer scale；现有缩放 {"extra_scale":1.05,"owner_scale":"modelRelativeTo(owner, SCALE_AT_GROWTH_50)","item_fixed_scale":1.15,"item_fixed_rotation":[90,0,0]}。
- 候选不接入 src；后续选择后需分别对接 src/main/resources/assets/entropy_ice_dragon/models/item/entropy_order_fragment.json、src/main/resources/assets/entropy_ice_dragon/textures/item/entropy_order_fragment.png。
- UV 是近 1 像素/Blockbench unit 的面窗口，32²只作少量冰面的工作 atlas，不把长薄面塞进整张图。实体 Java 导出时应重新安排统一 atlas，不能直接套当前 Java 模型旧 UV。
- 工作文件是 generic/free 格式 .bbmodel；打开后可编辑所有方块与 UV，PNG 同时存在文件路径与嵌入 source。未执行 Blockbench GUI 检查、导出、Gradle、测试或 Minecraft 运行。
- 像素源与几何源：../../generate-candidates.mjs。
