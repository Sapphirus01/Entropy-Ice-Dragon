# 熵冰龙 · 原版风格模型候选

三套候选各含五个实际、可编辑的三维模型：熵冰锥、熵乱冰锥、熵序冰弹、熵序碎片、熵冰鳞。A 蓝冰侧重完整棱晶；B 霜鳞侧重钝肩、霜面与薄甲；C 裂隙侧重有序的交叉棱面与高熵的少量错位。

候选沿用当前本体尺寸和坐标轴；没有把物品 fixed / renderer 的缩放再烘入几何。15 个 .bbmodel 各配 cube plan、独立像素 PNG、说明。纹理都是脚本中明确像素坐标生成，无噪点与概念图。

在 Blockbench 打开任一 model.bbmodel 即可旋转、检查背面和编辑；纹理同时内嵌与保存在 textures 子目录。manifest.json 提供范围、尺寸、颜色、现有资源映射和 renderer 缩放。generate-candidates.mjs 是可复现的源文件，仅使用 Node 内置模块。

本次版本推送与文档归档记录见 [delivery.md](delivery.md)。

本目录是待挑选的美术工作文件。未替换运行资源，未执行 Blockbench GUI、Gradle、测试或 Minecraft 验证；选定后应在 IntelliJ IDEA 启动游戏，检查物品栏、手持、轨道旋转、飞行方向、半透明排序和不同龙龄的缩放。

## 浏览与挑选

打开 [三维旋转预览](preview.html) 或 [静态候选总览](preview.svg)，版本推送与归档见 [交付记录](delivery.md)。

| 资源 | A 蓝冰 | B 霜鳞 | C 裂隙 |
|---|---|---|---|
| 熵冰锥 | [打开模型](a-blue-ice/entropy_icicle/model.bbmodel) | [打开模型](b-frost-scale/entropy_icicle/model.bbmodel) | [打开模型](c-rift-ice/entropy_icicle/model.bbmodel) |
| 熵乱冰锥 | [打开模型](a-blue-ice/entropy_chaos_icicle/model.bbmodel) | [打开模型](b-frost-scale/entropy_chaos_icicle/model.bbmodel) | [打开模型](c-rift-ice/entropy_chaos_icicle/model.bbmodel) |
| 熵序冰弹 | [打开模型](a-blue-ice/entropy_order_missile/model.bbmodel) | [打开模型](b-frost-scale/entropy_order_missile/model.bbmodel) | [打开模型](c-rift-ice/entropy_order_missile/model.bbmodel) |
| 熵序碎片 | [打开模型](a-blue-ice/entropy_order_fragment/model.bbmodel) | [打开模型](b-frost-scale/entropy_order_fragment/model.bbmodel) | [打开模型](c-rift-ice/entropy_order_fragment/model.bbmodel) |
| 熵冰鳞 | [打开模型](a-blue-ice/entropy_ice_scale/model.bbmodel) | [打开模型](b-frost-scale/entropy_ice_scale/model.bbmodel) | [打开模型](c-rift-ice/entropy_ice_scale/model.bbmodel) |
