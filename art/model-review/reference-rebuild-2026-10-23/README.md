# 参考图重建版 · 2026-10-23

按用户选定的 Balanced Design 图重建八件模型，已将本版模型和贴图写入正式资源。当前工作源为本目录的 `models/`。原有批准尺寸包络、模型朝向、枢轴和资源映射继续沿用。

- [参考图与实际导出模型逐件对照](reference-comparison.html) / [对照 PNG](reference-comparison.png)
- [可旋转的实际模型](preview.html) / [实际模型总览 PNG](preview.png)
- [唯一参考图](approved-reference.png)
- [上一版源文件与预览](../reference-refinement-2026-10-23/README.md)

对照图右侧读取正式 OBJ 顶点、逐顶点 UV 和 PNG 图集。左侧为原图局部，仅等比缩放和平移；裁切坐标、取景与文件哈希记录在 [refs/provenance.json](refs/provenance.json)。离线预览采用较充足的环境光和方向光，没有光泽或泛光；这不是 Minecraft 光照模拟。

## 本版造型

| 资源 | 调整 |
| --- | --- |
| 熵冰锥 | 重建蓝色长刃、浅冰切削面、短金颈和十字冰晶尾帽；拓宽浅色刃面，尖端逐级收细。 |
| 熵乱冰锥 | 前后收尖，侧脊错落，短紫裂隙；主体为较深的靛紫，保留少量青蓝锋刃。 |
| 熵序冰弹 | 三角枪锋、后掠肩片、较宽的青蓝前刃、短紫晶内芯及金色尾颈。 |
| 熵冰碎片 | 单向锋刃和不对称断口，削薄厚度，紫色集中在裂隙与断根。 |
| 四款熵冰鳞 | 共用宽中央折脊、四块肩甲及下尖；上甲提高形成短叠边，下半逐渐收窄；短金肩饰、中央紫芯，分别使用蓝晶、霜银、紫晶、青碧色区。 |

先以命名的实体晶面定义轮廓和叠压，再用较少的厚度层级构成可编辑长方体。最终版保留方块晶片；连续斜面方案作为中间比较稿保存在 `drafts/planar-planes/`，初始粗格稿保存在 `drafts/coarse-lattice/`。两者都不是当前正式模型。

当前仍能看到与参考图不同的细节，尤其是鳞片肩部轮廓、冰弹肩片角度和亮刃比例。参考图未确定的背面与深度按原尺寸包络补全；不声明逐像素或 100% 复刻，也不提供还原度百分比。

## 文件与备份

正式资源实际改变 **27 个文件**：

1. `src/main/resources/assets/entropy_ice_dragon/models/mesh/` 的八个 `<asset>_solid.obj`。
2. `textures/item/` 的八张模型图集及八张粒子贴图。
3. `textures/entity/` 的普通冰锥、熵乱冰锥和熵序冰弹三张兼容贴图。

八个资源名：`entropy_icicle`、`entropy_chaos_icicle`、`entropy_order_missile`、`entropy_order_fragment`、`entropy_ice_scale`、`entropy_ice_scale_opal`、`entropy_ice_scale_astral`、`entropy_ice_scale_aurora`。

导出共核对 45 个目标；另 18 个文件保持字节相同，包括八份 MTL、七份 item JSON 和三份 entity JSON。[before/](before/) 保存全部目标的替换前内容，[manifest.json](manifest.json) 记录替换前后 SHA-256。历史候选及上一版完整保留。

可编辑文件为 `models/<asset>/model.bbmodel`，同目录含 `materials/*.png`、`plan.json` 与 `notes.md`。程序化源为 `author-models.mjs`、`scale-parts.mjs`、`projectile-parts.mjs`、`voxelize-planes.mjs`；运行 `author-models.mjs` 会重新生成本目录的模型，因此手工修改前应另存。

复现顺序为 `author-models.mjs` → `export-runtime.mjs --stage` → `reference-comparison.mjs --stage`。确认后运行 `export-runtime.mjs` 应用；它会保护备份并检查目标是否出现后续改动。已有 Blockbench 手工修改时可直接导出，避免重新运行作者脚本。应用后运行 `inspect-artwork.mjs`、`render-views.mjs` 和 `reference-comparison.mjs` 更新检查与预览。这些是美术资源脚本，不运行 Gradle 或 Minecraft。

## 静态检查

- 八个 `.bbmodel` 文件结构检查：零错误、零警告。
- 1,011 个可编辑长方体，导出 3,026 个外表面四边形；八件都是单一面连通实体，细尖端已连接，无重叠单元、缺失面、重复面或内部面。
- 顶点、朝外法线、UV、图集原生像素、粒子贴图和资源绑定均已核对；每件均位于批准尺寸包络内。
- 先前版本有 8,679 个外表面四边形。当前几何数量更少，但未进行游戏帧率或加载性能测量。
- 早期候选使用的六视角明度分区指标本版最小值为 **0%**，未达到当时的 20% 门槛；该指标忽略蓝／紫／青的色相差异。本轮以用户后来明确选定的参考图为配色目标，不通过额外改色追逐旧指标，也不宣称达到该门槛。原始结果保留在 `inspection.json`。

对应报告：[文件结构](blockbench-schema-check.json)、[实体与外表面](cuboid-surface-inspection.json)、[独立导出检查](staged-export-inspection.json)、[正式资源检查](inspection.json)、[最终交付哈希](delivery-inspection.json)。

## 工作区与 IDEA 验收

本任务没有修改 Java、技能数值、版本或皮肤，没有提交或推送。当前项目版本仍为 **0.20.22**。工作期间另外 11 个既有 Java／README 文件被并行操作更新；已记录并保留在 [external-workspace-changes.json](external-workspace-changes.json)，不能把整个工作区变化都归因于本任务。

未启动 Blockbench GUI、浏览器或 Minecraft，也未运行 Gradle、构建或项目测试。请在 IntelliJ IDEA 启动客户端后检查：

1. 普通／熵乱冰锥和冰弹的飞行方向、尖端与大小；碎片是否过薄或过小。
2. 日间、背光和暗处的颜色，尤其是普通冰锥亮刃与熵乱冰锥深紫主体。
3. 四款鳞片的正面、背面与侧面，以及同次技能保持同款、下次施放随机选款。
4. 多个技能实体同时出现时的遮挡与帧率。原有 `FULL_BRIGHT` 蓄力显示逻辑未在本任务修改。
