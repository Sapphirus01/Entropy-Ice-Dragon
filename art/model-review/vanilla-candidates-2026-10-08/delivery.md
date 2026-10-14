# 本次交付与验证交接

日期：2026-10-08。

## 已推送

- [970ead9 — 0.20.15 美术与版本改动](https://github.com/Sapphirus01/Entropy-Ice-Dragon/commit/970ead9)：提交工作区已有的模型、纹理、15 个食物图标、版本号和 Blockbench 源文件。
- [c292539 — 文档归档](https://github.com/Sapphirus01/Entropy-Ice-Dragon/commit/c292539)：除种族介绍外的 53 个 doc 文件迁至 archive/doc/0.20.15/，保持原有子目录；新增索引与迁移前 SHA-256 清单。

推送目标为 origin/master，无强制推送或新标签。

## 本次新编辑与迁移

- 根 README.md：补上当前种族介绍和历史归档入口。
- archive/doc/0.20.15/README.md、archive-manifest.json：新增归档索引和迁移清单。
- archive/doc/0.20.15/hud-art-backup/README.md：修正 2 个 src 链接。
- archive/doc/0.20.15/熵冰龙-画师UI素材对应关系.md：修正 43 个 art 链接。
- 其他 51 个归档文件保持字节一致；种族介绍留在原位，SHA-256 一致。完整迁移文件清单见 [archive-manifest.json](../../../archive/doc/0.20.15/archive-manifest.json)。
- 本目录：三套新模型候选、plan、像素材质、可旋转预览与对照图。候选未接入 src，未包含在上述推送中。候选具体文件见 [manifest.json](manifest.json)。

## 已有 0.20.15 提交文件

- `README.md`
- `art/model-review/v0.20.15/README.md`
- `art/model-review/v0.20.15/entropy_chaos_icicle/model.bbmodel`
- `art/model-review/v0.20.15/entropy_chaos_icicle/notes.md`
- `art/model-review/v0.20.15/entropy_chaos_icicle/plan.json`
- `art/model-review/v0.20.15/entropy_chaos_icicle/textures/material.png`
- `art/model-review/v0.20.15/entropy_ice_scale/model.bbmodel`
- `art/model-review/v0.20.15/entropy_ice_scale/notes.md`
- `art/model-review/v0.20.15/entropy_ice_scale/plan.json`
- `art/model-review/v0.20.15/entropy_ice_scale/textures/material.png`
- `art/model-review/v0.20.15/entropy_icicle/model.bbmodel`
- `art/model-review/v0.20.15/entropy_icicle/notes.md`
- `art/model-review/v0.20.15/entropy_icicle/plan.json`
- `art/model-review/v0.20.15/entropy_icicle/textures/material.png`
- `art/model-review/v0.20.15/food-generation.json`
- `art/model-review/v0.20.15/food-icons-preview.png`
- `art/model-review/v0.20.15/inspect-models.ps1`
- `art/model-review/v0.20.15/material-generation.json`
- `art/model-review/v0.20.15/models-preview.png`
- `art/model-review/v0.20.15/prepare-food-icons.ps1`
- `art/model-review/v0.20.15/prepare-materials.ps1`
- `art/model-review/v0.20.15/prompts.md`
- `art/model-review/v0.20.15/static-check-report.json`
- `art/model-review/v0.20.15/validate-assets.ps1`
- `gradle.properties`
- `src/main/java/by/sapphirus/entropy_ice_dragon/entity/client/EntropyIcicleModel.java`
- `src/main/java/by/sapphirus/entropy_ice_dragon/entity/client/EntropyIcicleRenderer.java`
- `src/main/resources/assets/entropy_ice_dragon/models/item/entropy_chaos_icicle.json`
- `src/main/resources/assets/entropy_ice_dragon/models/item/entropy_ice_scale.json`
- `src/main/resources/assets/entropy_ice_dragon/models/item/entropy_icicle.json`
- `src/main/resources/assets/entropy_ice_dragon/textures/entity/entropy_icicle/entropy_chaos_icicle.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/entity/entropy_icicle/entropy_icicle.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/absolute_zero_platter.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/arcane_ice_pudding.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/chaos_crystal_candy.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/condensed_mana_ice_crystal.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/core_stabilizer_tart.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/crystalline_mint_cake.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/entropy_chaos_icicle.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/entropy_frost_berry.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/entropy_ice_dragon_treat.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/entropy_ice_scale.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/entropy_icicle.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/mana_frost_cookie.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/ordered_snow_jelly.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/rift_pepper_skewer.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/thermal_seal_jelly.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/timeline_sorbet.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/unstable_core_feast.png`
- `src/main/resources/assets/entropy_ice_dragon/textures/item/void_berry_pie.png`

## 保留的附件同步改动

下列用户已有文件保持字节一致并留在工作区，未暂存或推送：

- `src/main/java/by/sapphirus/entropy_ice_dragon/Entropy_ice_dragon.java`
- `src/main/java/by/sapphirus/entropy_ice_dragon/attachment/EIDAttachments.java`
- `src/main/java/by/sapphirus/entropy_ice_dragon/event/AttachmentLifecycleEvent.java`
- `src/main/java/by/sapphirus/entropy_ice_dragon/event/EntropyIceRevivalEvent.java`
- `src/main/java/by/sapphirus/entropy_ice_dragon/compat/NeoForgeAttachmentCompat.java`
- `src/main/java/by/sapphirus/entropy_ice_dragon/network/PlayerAttachmentSyncPayload.java`
- `src/main/java/by/sapphirus/entropy_ice_dragon/service/LegacyAttachmentSyncService.java`

## 在 IntelliJ IDEA 中验证

本次未运行 Gradle、Java、Minecraft、构建、测试、Minecraft 数据生成或模型验证脚本。只执行文件读取、Git 差异与状态审阅、保存哈希、授权的提交和推送，以及候选资源创作。

1. 对 0.20.15 执行 Gradle 同步与构建，确认现有项目可以编译。
2. 启动客户端检查 15 个食物图标、两种冰锥和鳞片的纹理加载；对比物品、绕转展示和飞行实体的朝向、长度及成长缩放。
3. 新候选先用 Blockbench 打开观察。选定后再安排正式物品 JSON、实体 Java 模型与 atlas 的接入；当前 HTML/SVG 只是候选几何与贴图预览，不代表游戏内光照、透明排序或最终尺寸验收。
