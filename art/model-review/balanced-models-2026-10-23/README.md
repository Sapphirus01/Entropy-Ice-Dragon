# 熵冰龙技能模型 · 已选折中方案落地

2026-10-23。八件可编辑模型与像素材质已经制作，并替换当前工作区中的对应正式资源。项目版本仍为 0.20.22；没有提交或推送 Git。

[实际模型总览](preview.png) · [可拖动旋转的本地预览](preview.html) · [用户选定的概念图](approved-reference.png) · [完整资源清单](manifest.json)

总览、交互预览和转台图读取本轮导出的 OBJ 顶点、逐顶点 UV 与正式 PNG，使用离线面光照。它们不是概念图再生成，也不是 Minecraft 截图。交互 HTML 已生成，当前环境没有可连接的浏览器，尚未做浏览器操作验收。

## 采用的设计与必要的三维解释

以用户最后附上的**初版折中图**为准，而非随后去掉金根的修订图。因此普通冰锥保留淡金根部，冰弹保留短尾与淡金接点。两种冰锥保持浅、深分工；冰弹与碎片共享蓝青冰面和紫裂隙；四款鳞片共用折脊、有限肩部叠层和根部标记。

主体重建为闭合的刃状冰体。长主尖承担攻击方向，根部和后掠肩承担层次；紫色短裂隙直接绘制在主体表面。原有玻璃壳、悬空宝石和多层支架不进入新资源定义。表面使用离散像素色阶，避免连续渐变和镜面高光。

概念图的多个小视图没有共享真实几何，也不符合每件原有尺寸的严格比例。实际制作优先保持用户此前确认的尺寸预算、轴向、枢轴和连续厚度，因此隐藏背面、肩部厚度及细节位置作了统一的三维解释。实际效果应以本目录的模型预览为准。

## 可编辑模型

所有项目为 Blockbench **Free / Generic Model**，纹理同时内嵌并保存于各模型旁的 `materials/`。`plan.json` 记录网格计划、UV、尺寸和轴向；`notes.md` 记录各件的假设。

| 模型 | 文件 | 实际尺寸（BB 单位） | 主要可编辑部分 |
| --- | --- | --- | ---: |
| 熵冰锥 | [model.bbmodel](models/entropy_icicle/model.bbmodel) | 4.30 × 24 × 2.13 | 5 |
| 熵乱冰锥 | [model.bbmodel](models/entropy_chaos_icicle/model.bbmodel) | 3.32 × 28 × 1.60 | 3 |
| 熵序冰弹 | [model.bbmodel](models/entropy_order_missile/model.bbmodel) | 7.80 × 2.60 × 18.50 | 7 |
| 熵冰碎片 | [model.bbmodel](models/entropy_order_fragment/model.bbmodel) | 4.20 × 11 × 1.26 | 2 |
| 蓝晶金纹鳞片 | [model.bbmodel](models/entropy_ice_scale/model.bbmodel) | 16.50 × 21.50 × 2.15 | 7 |
| 霜银虹彩鳞片 | [model.bbmodel](models/entropy_ice_scale_opal/model.bbmodel) | 同上 | 7 |
| 紫晶星辉鳞片 | [model.bbmodel](models/entropy_ice_scale_astral/model.bbmodel) | 同上 | 7 |
| 青碧极光鳞片 | [model.bbmodel](models/entropy_ice_scale_aurora/model.bbmodel) | 同上 | 7 |

采用少量封闭网格构成主刃、折脊和肩部，以便在原有狭窄尺寸中保持真正尖端和实体截面。可编辑模型需要 Free 格式，不能直接转成仅支持 cuboid 的原版 `elements` JSON。运行时继续使用项目已有的 NeoForge OBJ/composite 加载器。

原生材料共 40 张：投射物为 32×64，鳞片为 32×32。每个模型使用五张材质，颜色来自有限离散色阶；并非提高整件细节精度的高清纹理。图集只是对原生贴图进行带边缘填充的无损打包。

## 正式文件修改范围

以下路径均以 `src/main/resources/assets/entropy_ice_dragon/` 为根，共替换 **45 个文件**。逐文件 SHA-256 与备份路径见 [manifest.json](manifest.json)。

| 文件组 | 数量 | 内容 |
| --- | ---: | --- |
| `models/mesh/<asset>_solid.obj` | 8 | 新的实体几何及 UV |
| `models/mesh/<asset>.mtl` | 8 | 原资源名对应的材质绑定 |
| `models/item/<asset>.json` | 7 | 新的不透明模型通道；原展示变换和覆盖规则保留 |
| `models/entity/<asset>.json` | 3 | 两种冰锥与冰弹的实体模型 |
| `textures/item/<asset>.png` | 8 | 正式材质图集 |
| `textures/item/<asset>_particle.png` | 8 | 独立完整不透明粒子贴图 |
| `textures/entity/.../*.png` | 3 | 现有实体纹理路径的同步副本 |

四款鳞片继续使用 CustomModelData `1、3、4、5`，碎片为 `2`。原物品展示变换、鳞片随机逻辑、龙龄缩放、碰撞、伤害、施法时序与版本配置均未改动。旧的未引用玻璃 OBJ 没有清理，但新模型定义只加载 `solid`。

## 检查证据与实际限制

[inspection.json](inspection.json) 记录本轮资源检查：

- 八件模型在既有尺寸预算内；45 个网格均为闭合实体，顶点/法线/UV 有效。
- 逐顶点比较原生模型与导出 OBJ；逐像素比较原生 PNG、模型内嵌 PNG 与图集对应区域。
- 45 个正式输出和备份的哈希相符；其余 2,547 个基线文件哈希未变。
- 七个物品模型的 `display`、`overrides`、`gui_light` 与备份一致。
- 正轴向、近轴向和侧面均能看到实际模型；不是整件依赖交叉薄片。
- 四款鳞片沿用此前的明暗布局指标，六视角同位置可见像素跨越 L* 35/65 档位且 |ΔL*|≥15 才计入。两两最低 **35.75%**，达到原定 20% 门槛。这是项目的明暗布局量化指标，不是通用美感或人眼相似度评分。

八份整周转台和十六份小尺寸图位于 [views/](views/)。每件转台前十二格按 30° 绕模型纵轴旋转，最后两格补轴向/近轴向或鳞片侧面。转台取景固定，避免在端面视角单独放大；具体参数在 [view-settings.json](views/view-settings.json)。

[Blockbench 结构检查记录](blockbench-schema-check.json) 无基础格式错误，但技能附带检查器只深入检查 cuboid；本轮网格的闭合性、UV 和体积由另一个检查脚本覆盖。当前工具没有可连接的 Blockbench 界面，因此尚未完成原生打开/重新保存验收。辅助审阅代理中途不可用，最终检查由主代理完成，不声称独立审阅已通过。

没有运行 Gradle、Java、测试、构建或 Minecraft。现有蓄力渲染仍使用 `FULL_BRIGHT`，本轮没有修改 Java 光照逻辑；暗处的蓄力模型可能比飞行阶段亮，需在游戏中确认是否进一步调整。

## 备份与后续编辑

替换前的 45 个实际工作区文件保存在 [before/](before/)，保留完整仓库相对路径。它们来自本次改动前的状态，包含此前材质修订，不假定 GitHub 上存在同一份未提交内容。此前的可编辑资产与历史候选目录也保留原样。

当前编辑入口是本目录 `models/`，不要用 `release-0.20.16/selected/` 覆盖新稿。

- `author-models.mjs`：从参数重新制作本轮原生模型与像素材料。会重写本目录的可编辑模型，手工编辑后不要随意重跑。
- `export-runtime.mjs --stage`：只导出到 `stage/`，不改正式资源。
- `render-models.mjs --stage`：查看暂存导出；正式导出后省略参数，读取正式资源。
- `export-runtime.mjs`：读取当前可编辑模型，保存首次备份后写入正式资源。若发现上次导出后还有外部修改，会停止而不覆盖。
- `inspect-artwork.mjs`：检查资源并更新检查记录与总览。
- `render-views.mjs`：制作整周转台和小尺寸图。

这些是本项目已有 Node/Python 工具支持的素材制作脚本，不是 Gradle 任务。若在 Blockbench 手工修改，应保存 `.bbmodel` 和材料，然后导出；无需先重新生成原生模型。

## 在 IntelliJ IDEA 中验证

1. 用现有客户端运行配置加载项目，确认没有模型加载异常或紫黑缺失材质；观察普通冰锥和熵乱冰锥方向、尺寸与尖端。
2. 分别在白天、室内和暗处施放熵序冰弹，观察蓄力主弹、环绕碎片、发射后的模型及光照差异。
3. 从正面和侧面观察飞行旋转，确认主冰体始终有厚度，肩部和根部没有闪烁或穿插。
4. 多次施放鳞片技能，确认四款出现，同次技能保持同款，粒子没有空白或图集拼块。
5. 如需进一步编辑，在 Blockbench 打开对应 `model.bbmodel`，确认所有分组和内嵌材质正常显示并保存。
