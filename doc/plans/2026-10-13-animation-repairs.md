# 冰弹、时线与风暴动画修复

> 执行方式：executing-plans，按三个阶段顺序实施；设计依据为本次对话中已批准的调查方案。

## 约束与验证边界

- Minecraft 1.21.1 / NeoForge 21.1.218 / Dragon Survival 2.0.51；以实际依赖源码为 API 依据。
- 保留当前工作区修改。只编辑源码和本记录，不运行 Java、Gradle、测试或游戏，不修改版本、依赖和生成文件，不执行 Git 写操作。
- AGENTS.md 的执行限制优先于技能的构建、TDD、工作树和提交步骤。此处记录静态检查与 IDEA 验收，不将其写成运行验证通过。
- 保留伤害、速度、攻击冷却与风暴 30 tick 准备时长；渲染采样不推进实体状态。
- 修改前源码快照：`%TEMP%/entropy-animation-fix-20261013-220419`。

## 顺序与接口

- [x] 1. 冰弹：加入世界前初始化运动；碎片出生在轨道上，缓存主弹引用并隔离 Display 网络位置更新；逐帧采样同一轨道。
- [x] 2. 时线：独立的发光透明 RenderType，写深度并接入 Fabulous 的实体透明目标；仅时线虚影选用。
- [x] 3. 风暴：统一绕转位置、真实 partial tick 与朝向；准备曲线覆盖完整时间窗，平滑接入飞行；保留服务端命中权威。
- [x] 4. 独立源码审查、仅本次增量的 diff 检查、记录待验证项。

阶段 1 与阶段 3 可共用客户端展示姿态辅助函数；阶段 2 不依赖运动接口。

## IntelliJ IDEA 验收（待用户执行）

1. 编译并启动客户端；冰弹第一/第三人称连续发射，低/高熵、近墙/远目标，观察出生速度和碎片初始轨道。
2. 时线在 Fast/Fancy/Fabulous 下分别对照石头、普通冰、水和玻璃；检查水在前/在后/相交、单只/多只重叠、墙体遮挡。
3. 风暴静止、走动、飞行时绕转；准备期第 0/6/30 tick 衔接，急转头/反向瞄准，补槽缩放，联机观察者。
4. 检查伤害、冷却、发射时刻、投射物清理与存档恢复；用帧时间曲线区分运动断续和真实掉帧。

## 执行记录

- 已复核：冰弹首包初始化顺序、Display 网络插值、lookAt 旧角覆盖、renderInner 参数语义，以及透明层深度/合成顺序。
- 冰弹审查修正：主弹/玩家在客户端跟踪范围外时，展示实体仍回退到网络位置绘制；不会因父实体缺失消失。
- 时线审查：仅时线注入新 RenderType；范围投影、放逐投影和加速残像仍沿用原渲染层。Fast/Fancy 的后方透明地形遮挡取舍仍需实测。
- 风暴设计：曲线入口使用半径乘角速度的真实相对速度；出口扣除玩家位移以匹配世界发射速度。保持 30 次准备更新，第 30 次落在终点，下一次更新按原逻辑发射。独立同步实际发射状态，不丢弃准备期收到的运动包。
- 新增 EntryVelocity 存档字段；旧存档缺字段时以零入口速度恢复，避免把旧单位切线误当速度。恢复到准备中途时从已完成进度继续。
- 风暴交叉审查修正：远距离网络回退路径仍应用补槽缩放；显示阶段和飞行补偿在同一客户端 tick 切换，避免 metadata 提前到达暴露未补偿帧。
- 静态结果：实际依赖 API 核对和独立源码审查完成；本次修改文件的 `git diff --check` 无输出。已对比修改前快照，保留原有用户改动。
- 构建、测试、游戏与视觉验收：未运行。

## 修改文件清单

以下 Java 路径均相对于 `src/main/java/by/sapphirus/entropy_ice_dragon/`。

| 文件 | 本次修改 |
| --- | --- |
| `entity/EIDEntities.java` | 冰弹同步间隔设为 1 tick |
| `entity/custom/EntropyOrderMissileEntity.java` | 出生同步前准备速度和轨道时间，处理未初始化时间 |
| `entity/custom/OrbitingEntropyOrderMissileItemDisplayEntity.java` | 缓存主弹、统一轨道公式、出生位置与逐帧采样、网络回退 |
| `entity/custom/OrbitingEntropyOrderMissileItemDisplayManager.java` | 在加入世界前初始化碎片轨道位置和朝向 |
| `entity/client/OrbitingEntropyOrderMissileItemDisplayRenderer.java` | 使用真实帧时间修正轨道位置与切向 |
| `entity/client/OrbitingDisplayRenderTransforms.java`（新增） | 冰弹碎片和风暴绕转共用的纯渲染姿态修正 |
| `entity/client/TemporalDragonProjectionRenderer.java` | 可选择投影 RenderType，默认路径保持原设置 |
| `entity/client/TimelineProjectionRenderTypes.java`（新增） | 时线专用透明发光、深度和 Fabulous 合成设置 |
| `entity/client/OrbitingMirrorImageItemDisplayRenderer.java` | 仅时线选择新的渲染层 |
| `entity/custom/OrbitingEntropyIcicleItemDisplayEntity.java` | 解析绕转、真实入轨速度、插值历史与网络回退 |
| `entity/client/OrbitingEntropyIcicleItemDisplayRenderer.java` | 逐帧轨道和补槽缩放，保留远距离回退 |
| `entity/custom/EntropyIcicleEntity.java` | 完整准备曲线、同步发射状态、视觉交接、方向插值和存档兼容 |
| `entity/client/EntropyIcicleRenderer.java` | 应用准备轨迹和飞行补偿，使用平滑方向与显示阶段 |
| `utils/EntropyIciclePreparationMotion.java`（新增） | 有界端点速度曲线、包含反向情形的最短弧方向插值 |
| `doc/plans/2026-10-13-animation-repairs.md`（仓库相对路径，新增） | 实施记录、完整清单和 IDEA 验收步骤 |
