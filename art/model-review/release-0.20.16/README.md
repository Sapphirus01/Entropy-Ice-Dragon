# 0.20.16 模型美术交付

[正式导出资源总览](preview.png) · [可旋转预览](preview.html) · [资源清单](manifest.json) · [旧版备份](backup-0.20.15.zip)

**2026-10-22 材质修订：** 当前 `selected/`、正式贴图和预览已应用轻度降色度与花纹简化，重点减少四款鳞片的多重亮框和星点。几何和四款随机规则保持原样。修改前后对照、备份及纹理制作入口见 [本次修订说明](../softened-materials-2026-10-22/README.md)。本目录沿用历史名称，本次没有调整项目版本。

预览直接读取正式 OBJ 顶点、UV 和 PNG 材质。它是离线美术预览；没有运行 Gradle、Java、Minecraft、测试或构建，也未在 Blockbench GUI 中验收。HTML 交互未在浏览器实测。

## 已选资源

| 模型 | 采用方案 | 可编辑源文件 |
| --- | --- | --- |
| 熵冰锥 | 浅霜白冰蓝 | [model.bbmodel](selected/entropy_icicle/model.bbmodel) |
| 熵乱冰锥 | 深靛蓝紫晶 | [model.bbmodel](selected/entropy_chaos_icicle/model.bbmodel) |
| 熵序冰弹 | 第一版蓝晶金纹方案的蓝晶冰弹 | [model.bbmodel](selected/entropy_order_missile/model.bbmodel) |
| 熵冰碎片 | 与蓝晶冰弹配套的宝蓝、冰青、紫粉材质 | [model.bbmodel](selected/entropy_order_fragment/model.bbmodel) |
| 熵冰鳞 | 蓝晶金纹 | [model.bbmodel](selected/entropy_ice_scale/model.bbmodel) |
| 熵冰鳞 | 霜银虹彩 | [model.bbmodel](selected/entropy_ice_scale_opal/model.bbmodel) |
| 熵冰鳞 | 紫晶星辉 | [model.bbmodel](selected/entropy_ice_scale_astral/model.bbmodel) |
| 熵冰鳞 | 青碧极光 | [model.bbmodel](selected/entropy_ice_scale_aurora/model.bbmodel) |

各目录附有原生 32×32 像素材质。正式模型把这些材质无损拼入 128×128 图集，几何尺寸沿用已确认的候选；龙龄缩放与物品显示变换在运行时应用。冰弹与碎片采用第一套的蓝晶配色，金色装饰集中在鳞片。

## 鳞片随机规则

- 每次成功建立熵逆冰鳞锚点时，由服务端等概率选取一款，每款概率 25%；连续两次允许抽到相同款式。
- 同一次技能生成的全部鳞片使用同一款。效果层数调整、重登录、服务端重启和跨维度补建沿用本次款式。
- 第二次施法回溯时不重新抽取；下次重新建立锚点才重新随机。旧存档缺少款式记录时沿用蓝晶金纹。
- 熵冰坚韧与熵冰回魂的碎鳞粒子，各在触发时选一款；不会改变当前逆鳞的款式。
- 外观通过已有展示实体的 ItemStack 同步；没有新增伤害、消耗、冷却或效果数值。

`entropy_icicle` 物品模型的 CustomModelData 路由为：1 蓝晶金纹鳞片、2 熵冰碎片、3 霜银虹彩鳞片、4 紫晶星辉鳞片、5 青碧极光鳞片。

## 运行资源与修改文件

所有资源路径以仓库根目录为基准，完整逐文件索引见 [manifest.json](manifest.json) 的 `runtime` 字段。

- `gradle.properties`：版本改为 `0.20.16`。
- `README.md`：增加更新内容与交付入口。
- `entity/client/EntropyProjectileModels.java`（新增）：注册独立模型，并按不透明/透明通道渲染。
- `entity/client/EntropyIcicleRenderer.java`、`EntropyOrderMissileRenderer.java`：接入已选正式资源，保持已有运动、旋转和龙龄缩放逻辑。
- `utils/EntropyIceScaleAppearance.java`（新增）：服务端随机选择、保存款式、复制非死亡 Clone 外观。
- `service/EntropyReverseScaleService.java`：成功建立新锚点后抽取款式。
- `entity/custom/OrbitingEntropyIceScaleItemDisplayManager.java`：生成与补建鳞片时使用保存的款式。
- `event/ItemDisplayEntityManageEvent.java`：在展示实体重建前复制非死亡 Clone 的款式。
- `event/EntropyIceTenacityEvent.java`、`EntropyIceRevivalEvent.java`：每次碎鳞爆发使用同一随机款式。
- `assets/entropy_ice_dragon/models/item/`：替换四个原有物品模型，增加三款鳞片模型。
- `assets/entropy_ice_dragon/models/entity/`、`models/mesh/`：增加三个独立实体模型及八套 OBJ/MTL。
- `assets/entropy_ice_dragon/textures/item/`、`textures/entity/`：替换已选模型图集，附加各模型的完整粒子纹理，避免粒子抽到图集空白处。
- 本交付目录：可编辑模型、像素材质、导出工具、预览和备份。早前候选目录继续保留。

Java 路径前缀为 `src/main/java/by/sapphirus/entropy_ice_dragon/`；资源路径前缀为 `src/main/resources/`。原有附件兼容改动保留；旧 Java 模型与图层注册没有进行无关清理。

正式 JSON 使用 NeoForge 现有 `obj` 与 `composite` 加载器，保留候选的任意晶面角度和局部透明晶窗。`source/selected/` 保存 0.20.16 选中的原始输入，当前材质在 `selected/`。历史全量导出器 `export-runtime.mjs` 会在发现后续材质修订时停止写入，避免回退旧资源；当前纹理制作入口见上方修订说明。`render-release.mjs` 从正式资源制作预览。

## 备份与发布状态

本地 [backup-0.20.15.zip](backup-0.20.15.zip) 来自 Git 提交 `970ead9`，包含替换前的模型、材质、实体渲染代码、版本与 README。此前只读核对 GitHub `master` 为 `c29253909743b27ca4e4ded404cb9b33b2e49fc9`，包含该资源提交；详见 [backup-info.json](backup-info.json)。

本目录随 0.20.16 正式资源发布；具体提交与推送状态以仓库历史为准。未选中的候选目录不属于本次发布。

## 请在 IntelliJ IDEA 中验证

1. 同步并构建项目，确认 Java API 与资源加载无错误。
2. 启动客户端，检查普通/熵乱冰锥、飞行与落地冰弹、环绕碎片和四款鳞片；确认朝向、尺寸、像素清晰度和透明晶窗排序。
3. 多次结束并重新施放熵逆冰鳞，确认能看到四款且同次全部一致；重登录、重启服务端、跨维度和鳞片补建后款式不跳变。
4. 触发熵冰坚韧的碎鳞反馈与熵冰回魂，查看粒子有正确颜色且没有大面积空白；多人观察同一施法者时款式一致。
5. 重载资源后检查投射物仍正常显示，确认伤害、消耗、冷却与回溯流程无变化。
