# 0.20.23 模型资源

版本日期：2026-10-24。本版应用最终选定的八件组合：普通熵冰锥、熵序冰弹、熵冰碎片使用重建版；熵乱冰锥与四款熵冰鳞沿用 0.20.22 中的上一版。

- [组合预览 PNG](preview.png) / [SVG](preview.svg)
- [可旋转预览](preview.html)：内嵌实际 OBJ 几何与贴图；正面、背面和侧面可分别查看。
- [资源及源文件清单](manifest.json)
- [静态交付检查](inspection.json)
- [提交说明](COMMIT_MESSAGE.txt)

| 模型 | 本版选择 | 可编辑文件 |
| --- | --- | --- |
| 普通熵冰锥 | 新版：浅冰刃面、蓝色主体、短金颈和冰晶尾帽 | [model.bbmodel](models/entropy_icicle/model.bbmodel) |
| 熵乱冰锥 | 保留上一版的深靛紫晶片与青蓝刃口 | [model.bbmodel](models/entropy_chaos_icicle/model.bbmodel) |
| 熵序冰弹 | 新版：三角枪锋、后掠肩片与短紫晶内芯 | [model.bbmodel](models/entropy_order_missile/model.bbmodel) |
| 熵冰碎片 | 新版：削薄锋片、不对称断口 | [model.bbmodel](models/entropy_order_fragment/model.bbmodel) |
| 熵冰鳞 · 蓝晶金纹 | 保留上一版 | [model.bbmodel](models/entropy_ice_scale/model.bbmodel) |
| 熵冰鳞 · 霜银虹彩 | 保留上一版 | [model.bbmodel](models/entropy_ice_scale_opal/model.bbmodel) |
| 熵冰鳞 · 紫晶星辉 | 保留上一版 | [model.bbmodel](models/entropy_ice_scale_astral/model.bbmodel) |
| 熵冰鳞 · 青碧极光 | 保留上一版 | [model.bbmodel](models/entropy_ice_scale_aurora/model.bbmodel) |

每个模型目录包含 `.bbmodel`、`plan.json`、原生 `materials/*.png` 和来源说明。`.bbmodel` 中也内嵌相同的 PNG。旧版和新版模型均直接复制选定源文件，没有为发布重新生成几何或改变颜色。

相对 0.20.22，本版正式美术资源改变 11 个文件：普通冰锥、冰弹、碎片的 3 个 OBJ，6 张物品／粒子贴图，以及普通冰锥和冰弹的 2 张实体兼容贴图。其余五件的模型、材质和资源映射保持不变。

四款鳞片继续使用 CustomModelData `1 / 3 / 4 / 5`，碎片为 `2`；每次成功施放随机选款、同次保持一致等逻辑沿用现有实现。模型尺寸包络、枢轴、朝向和显示变换保持原约定。本次提交不修改 Java 或技能伤害、消耗、冷却。

本目录保留选定源与静态预览；正式运行时资源仍位于 `src/main/resources/assets/entropy_ice_dragon/`。在仓库内执行 `render-models.mjs` 可刷新预览，执行前会核对运行时文件是否仍匹配本版哈希。`inspect-release.mjs` 只核对文件、贴图与引用。预览脚本使用 Node 内置模块及本目录的辅助文件，不需要安装依赖。

已经核对八个模型源文件、45 个运行时文件、内嵌与外置材质、图集像素及本目录预览链接。没有运行 Gradle、构建、项目测试、Minecraft 或 Blockbench GUI；离线预览不等同于游戏效果验收。

请在 IntelliJ IDEA 中确认：模型正常加载；冰锥与冰弹的飞行朝向和不同龙龄下的大小正确；碎片在旋转时可辨识；四款鳞片随机显示正常；日间、暗处与蓄力阶段的颜色符合预期。多人和大量技能实体同时出现时的表现仍需游戏验收。
