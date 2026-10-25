# 化身与时线：独立晶体模型

**历史初稿：**本目录保留最初模型与动作预览。当前运行模型、前后对照及化身第一人称修订见[最新美术修订](../skill-style-refinement-2026-10-24/README.md)；不要运行本目录旧作者脚本覆盖当前五件模型。

这组资源用于已确认的化身、时线演出。原化身朦胧摆动虚影没有替换，时线龙形虚影也继续使用玩家当前 Dragon Survival 外观。

- [可拖动时间的离线动作预览](preview.html)：四组演出、播放速度和镜头方位控制，材质全部内嵌。
- [16 格分镜](sequence.png)：准备、展开、维持、消耗、合拢；化身汇聚、开口菱形、承伤和结算。
- [实施与 IDEA 验收清单](../../../docs/superpowers/plans/2026-10-24-avatar-timeline-delivery.md)。

预览仅展示实际独立模型与其主要局部变换，放大了部件以便观察；不包含龙体、游戏摄像机、网络延迟、原虚影、实际光照和完整渲染层关系。它不等同于游戏录像或实机验收。

| 部件 | 可编辑文件 | 方块数 | 用途 |
|---|---|---:|---|
| 短棱晶 | [model.bbmodel](entropy_timeline_core/model.bbmodel) | 23 | 时线中央主体，短厚蓝晶、细紫缝、冰青尖端和小金根 |
| 分岔侧晶 | [model.bbmodel](entropy_timeline_prong/model.bbmodel) | 39 | 两份装配，反面也有冰青断口与紫色细节，转向时保持一致 |
| 承伤裂晶 | [model.bbmodel](entropy_avatar_crack/model.bbmodel) | 31 | 短暂、浅厚度、分叉裂痕，方向随实际伤害来源 |

每件使用 16 单位一方块的约定，中心为 `(8,8,8)`，长度沿 `+Y`、正面朝 `+Z`。运行时随龙体型缩放；时线常态组装也在 16³ 包络内，破裂位移可以超出包络。几何由 [author_parts.py](author_parts.py) 创作，各目录 `plan.json` 保留尺寸和材质安排。

纹理直接复用正式资源 `textures/item/entropy_order_fragment.png`，没有新绘制或修改位图。Blockbench 内嵌纹理与运行时原纹理逐字节一致。化身晶印使用既有 `item/entropy_order_fragment`，预览读取 `release-0.20.23/models/entropy_order_fragment/model.bbmodel`；没有引入个人龙皮肤、AI候选图或其他候选模型。

[resource-inspection.json](resource-inspection.json) 记录静态检查结果：三款模型的几何与 UV 对应、16 单位边界、重复包围盒、贴图引用和哈希。模型注册通过 `EntropySkillModels`，运行时使用已有资源重载安全的模型读取路径。

`render-preview.mjs` 复用仓库既有离线栅格器，读取上述实际模型生成分镜和内嵌页面。原生 Blockbench 打开及游戏动画、多人同步、性能仍须在用户环境验收。
