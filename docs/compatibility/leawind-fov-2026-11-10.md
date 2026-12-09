# Leawind／Perspective API 缩放抖动调查与方案

调查日期：2026-11-10。实例为 `D:\.minecraft\versions\熵冰龙beta版本测试`。用户报告：视野中有其他玩家、望远镜或技能引发缩放时，画面及视角卡顿并轻微抖动；人类和龙形目标、第一人称均可触发。用户进一步将来源缩小到被标为 Leawind 前置的模组。

## 结论与证据等级

**已确认的代码交互：VanillaBackport 的定位条辅助 FOV 查询会写入 Perspective API 的主相机 FOV 缓存。** 它与“其他玩家位于前方＋缩放”条件相符，是优先处理的对象。它可造成投影／缩放阶梯感，但没有游戏对照或帧时间采样，尚不能将全部真实慢帧定案为这一原因。

**优先方案：保留 Leawind Third Person 2.3.0，停用 Perspective API 与 Perspective API Demo。** 该版本第三人称本体不依赖 API；没有必要连 Architectury 一起停用。若必须保留 API，则可先关闭 VanillaBackport 定位条作单变量规避；长期修复应隔离辅助 FOV 查询与主相机状态更新。

本次没有改动整合包配置、JAR、启用状态、依赖或游戏代码。没有运行 Java、Gradle、测试或 Minecraft。

## 实际版本与依赖

| 模组 | 当前文件／状态 | 核对结果 |
| --- | --- | --- |
| Leawind Third Person | `leawind_third_person-2.3.0-mc1.21-1.21.1-neoforge.jar.disabled` | 当前停用；对应源码提交 `acef9f429fc1e0339e60d07ada38a215d802f017` |
| Perspective API | `perspective_api-1.5.0-beta+neoforge-1.21.jar` | 当前启用，普通第一人称仍可接管 FOV |
| Perspective API Demo | `perspective_api_demo-1.5.0-beta-1+neoforge-1.21.jar` | 当前启用，声明依赖 API |
| VanillaBackport | `VanillaBackport-neoforge-1.2.21.1-1.2.2.jar` | 当前启用；`enable_locator_bar=true` |

本地 JAR 元数据与 [Leawind 2.3.0 官方依赖声明](https://github.com/Leawind/Third-Person/blob/acef9f429fc1e0339e60d07ada38a215d802f017/neoforge/src/main/resources/META-INF/neoforge.mods.toml)一致：必需 Minecraft、NeoForge、Architectury，Cloth Config 可选，**没有 Perspective API**。中文文件名中的“Leawind前置”标签不代表这个版本的实际依赖。

依赖扫描覆盖成功解析的 91 份 NeoForge／Forge TOML 和 8 份 Fabric 元数据；只发现 Demo 声明依赖 Perspective API。一份 Demo 备用 Forge TOML 严格解析失败，实际采用的 NeoForge 元数据已正常读取。这是声明依赖审查，不排除未声明的兼容调用。

2026-11-10 22:34 启动日志确认 API、Demo、VanillaBackport 加载，而第三人称本体未加载；日志只能证明本次启动状态，不证明这一局已复现问题。

## 调用链

1. VanillaBackport HUD 的 `LocatorBarRenderer.renderWaypoints` 遍历被跟踪的目标，跳过自己，并按相对朝向筛选前方约 ±60° 的标记。
2. 对相关标记计算高度方向，进入 `TrackedWaypoint.Vec3iWaypoint.pitchDirectionToCamera`，调用投影辅助方法。
3. `vb$projectPointToScreen` 和 `vb$projectHorizonToScreen` 查询主相机的 FOV，但插值参数固定为 **0.0**，`useFovSetting=true`。本地字节码分别在偏移 8 和 37 调用 `getFov`，前置常量为 `fconst_0` 和 `iconst_1`。
4. Perspective API 的全局 `getFov` 返回值注入会拦截这些调用。它只有 `useFovSetting` 门控，没有区分“世界正式渲染”与“HUD 只读投影查询”。
5. `PerspectiveManager.modifyFov` 把传入的合法值写入 `cachedVanillaFovDeg`，返回当前已算出的相机 FOV。额外的 HUD 查询因此产生了影响后续帧的副作用。
6. 下一帧的相机更新调用 `captureVanillaState`，读取这个缓存作为新的基础 FOV。普通第一人称也通过该流程，所以切到第一人称不会关闭影响。

核对的实际 NeoForge 21.1.250 客户端中，`GameRenderer.renderLevel` 先执行 `Camera.setup`，再做本帧正式 `getFov` 查询。因此上一帧 HUD 留下的值可以先进入相机更新，不能假定会被本帧的正式查询提前覆盖。原版 FOV 使用前后 tick 值按 partial tick 插值；固定传入 0 会取 tick 起点，缩放变化时可能失去逐帧平滑。

“有人在前方”引入额外查询，“正在缩放”使前后 tick 的 FOV 差异明显，两者结合符合报告的触发模式。若倍率稳定后仍持续出现真实慢帧，或没有定位目标也同样触发，则需要进一步采样，不能只靠本条链解释所有问题。

官方源码依据：

- [VanillaBackport 定位条筛选与 HUD 绘制](https://github.com/ItsBlackGear/VanillaBackport/blob/64570f0fe2e145ea2dce0a906c2fb6c0145f466c/common/src/main/java/com/blackgear/vanillabackport/client/api/modules/waypoints/LocatorBarRenderer.java)
- [VanillaBackport 辅助投影中的固定 0.0 FOV 查询](https://github.com/ItsBlackGear/VanillaBackport/blob/64570f0fe2e145ea2dce0a906c2fb6c0145f466c/common/src/main/java/com/blackgear/vanillabackport/core/mixin/client/waypoints/GameRendererMixin.java)
- [Perspective API 1.5.0-beta FOV 注入](https://github.com/Leawind/Perspective-API/blob/4dcf79dc898ee6696fed1c7f4f2ef0d0746e634d/src/main/java/io/github/leawind/perspectiveapi/internal/bridge/mixin/fov/GameRendererMixin.java)
- [PerspectiveManager 的 FOV 缓存与相机更新](https://github.com/Leawind/Perspective-API/blob/4dcf79dc898ee6696fed1c7f4f2ef0d0746e634d/src/main/java/io/github/leawind/perspectiveapi/internal/logic/PerspectiveManager.java)

## 方案 A：保留 2.3.0 第三人称，停用额外 API 组合

推荐优先使用，尤其是并不需要 API Demo 视角时：

1. 完全退出客户端。
2. 在该实例模组管理中同时停用 `perspective_api` 与 `perspective_api_demo`，或给两个 `.jar` 文件追加 `.disabled`。
3. 保留 Architectury 与所需其他依赖。重新启用原来的 Leawind 2.3.0 本体。
4. 启动后在同一场景看向其他玩家，分别测试第一人称望远镜、技能蓄力，以及第三人称。

这一步保留 Leawind 功能，同时从候选链中移除 API 的 FOV 接管。没有实际运行验证之前，应称为推荐规避和对照方案，不能宣称已修复。

更轻量的同局对照：如果能够打开 Perspective API 配置页，关闭其 **Enable Mod** 总开关，再观察症状。源码 `PerspectiveAPI.setEnabled(false)` 会使相机／FOV／投影监听返回；仅选择普通第一人称不是此操作。当前持久化文件没有该开关键，本次未确认关闭状态能否跨重启保持，因此长期使用优先采用明确的文件启停。

## 方案 B：保留 API，关闭玩家定位条

如果实际需要 API 提供的视角：

1. 退出客户端，仅修改该实例 `config/vanillabackport-client.toml`。
2. 在 `["Chase the Skies"]` 分组将 `enable_locator_bar = true` 改为 `false`，其余设置保持不变。
3. 重启，使用相同的其他玩家与缩放操作对照；恢复为 true 后确认是否复现。

若只关闭定位条便消失、恢复便重现，则有较强证据支持上述冲突链。该设置关闭客户端定位条显示，不需要停用整个 VanillaBackport。不能用 `locator_display_player_heads=false` 代替：它本来就是 false，标记投影流程仍会运行。

## 方案 C：保留全部功能的代码修复方向

这是待实现的客户端兼容补丁方案，本次没有编写或安装补丁：

- **API 侧：** 只有本帧正式的主世界渲染 FOV 采样可以更新主相机基础缓存；HUD 投影等辅助查询只能读取已解析的有效 FOV，不得写入下一帧状态。
- **定位条侧：** 使用与当前实际相机一致的投影／插值结果，取消固定 partial tick=0 的采样。仅把 0 换成当前 partial tick 是局部改善；它仍然会调用带全局副作用的查询，最完整的方案是隔离查询语义。
- 应通过明确的世界渲染调用点／上下文区分用途。仅检查是不是 `mainCamera` 无效，因为定位条本来就在查询主相机；也不应粗暴忽略所有 partial tick=0 的调用，因为正式渲染可以合法传入 0。
- 保留玩家基础 FOV、望远镜、技能与飞行缩放，不以取消全部 FOV 效果作为修复。
- 补丁应放在独立客户端兼容层或上游项目中，不必绑定到熵冰龙技能代码。

验收需同时覆盖第一／第三人称、有人／无人、望远镜／技能／飞行缩放、定位条开／关、API 开／关，以及视野边界进入／离开目标。用帧时间数据区分真实慢帧和 FOV 投影阶梯。

## GitHub 已有修复与升级判断

- 当前最新已发布 Perspective API 为 [1.5.0-beta](https://github.com/Leawind/Perspective-API/releases/tag/v1.5.0-beta)，与本地版本一致。其“忽略辅助相机更新”修复 `a83f2c6` 判断的是相机对象，不会排除定位条对主相机的辅助 FOV 查询。
- 已检查 API 主分支 `533815d998aa09e1641ced78f517eeadd7e629f7`，`modifyFov` 缓存核心行为仍在。提交 `b2280cd` 针对旧 Forge 手部 FOV 事件门控，不是当前 NeoForge 定位条冲突的现成修复。
- Leawind [问题 #218](https://github.com/Leawind/Third-Person/issues/218) 是多人望远镜自动切第一人称失效；[#174](https://github.com/Leawind/Third-Person/issues/174) 是缩放时模型遮挡，都不能直接当成本次整帧抖动的定论。
- 老问题 #78／#107 的修复 `7703fb0` 已包含在 2.3.0 的历史中，无需重复应用。
- Leawind [3.0.0-beta.1](https://github.com/Leawind/Third-Person/releases/tag/v3.0.0-beta.1) 才改为依赖 Perspective API；未找到它已修复本症状的依据，因此不把升级该测试版作为当前首选。

若 A／B 都不能改变症状，再调查第三人称专项预测路径。Leawind 当前 `enable_target_entity_predict=true`、`camera_ray_trace_length=512`；关闭预测或缩短射线可作专项对照，但其主要代码受第三人称条件限制，不能当作普通第一人称问题的已证实解决方案。

## 本次交付

仅新增此调查记录；原始只读审查摘要位于本地忽略目录 `other/diagnostics/leawind-2026-11-10/{github,local}/findings.md`。先前 `docs/publishing/` 草稿未修改。用户可以按方案 A 或 B 在自己的客户端做对照；若后续需要开发补丁，IDEA 负责构建与游戏验收。
