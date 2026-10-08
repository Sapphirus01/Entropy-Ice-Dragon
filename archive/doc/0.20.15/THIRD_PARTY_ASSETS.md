# 熵冰龙第三方资源与替换台账

本台账记录“临时美术与声音资源包第一阶段”实际随模组分发的外部文件、只在运行时引用的 Minecraft 资源，以及已拒绝或暂缓的候选。下载与审计日期均为 2026-08-20。

## 准入政策与技术基线

- 仅接纳能追溯到原作者发布页、明确允许复制、修改、公开发布、商业性使用及随模组重新分发的资源。
- 优先 CC0 1.0；本阶段没有导入 CC BY、自定义许可证、NC、SA、GPL 或来源链不清楚的媒体。
- 定位音效（以实体或世界坐标为声源、会随距离衰减的音效）只使用单声道 OGG。本阶段没有转码、重采样或再次有损压缩。
- Minecraft 官方内容只做运行时引用（游戏启动后从 Minecraft 自身资源中解析，不把官方文件复制进本模组）。
- 审计基线为 Minecraft 1.21.1、NeoForge 21.1.218、Java 21、Dragon Survival 2.0.51、数据包 `pack_format` 48。解析到的 Dragon Survival JAR SHA-256 为 `B16904B6F5CC4ACDD6BC96FEDF9FA3A1C88575C67305D7CF6898C322676305FD`。
- [CC0 1.0 法律文本](https://creativecommons.org/publicdomain/zero/1.0/legalcode)允许复制、修改和重新分发，也不限制商业性使用；CC0 不要求署名或相同方式共享。

## 实际导入资源

| 本地资源 ID | 本地文件 | 用途 | 作者 | 原始页面 | 直接下载 | 许可证 | 原始文件名 | 修改记录 | SHA-256 | 未来替换方式 |
|---|---|---|---|---|---|---|---|---|---|---|
| `entropy_ice_dragon:ice_shatter_3` | `assets/entropy_ice_dragon/sounds/ice_shatter_3.ogg` | 较长的重型冰裂与化身结算 | IgnasD | [Ice breaking/shattering](https://opengameart.org/content/ice-breakingshattering) | [IceShatters_0.zip](https://opengameart.org/sites/default/files/IceShatters_0.zip) | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/legalcode)；条件同上 | `IceShatters/LedasLuzta33.ogg` | 只解包、重命名；未转码、未重采样 | `FEDCD280FFAEA38C365647F131EAAE71CF2B9E1721C2FCE1B539884C9199074A` | 替换同名基础文件，不改技能代码 |
| `entropy_ice_dragon:textures/entity/entropy_order_missile/entropy_order_missile.png` | `assets/entropy_ice_dragon/textures/entity/entropy_order_missile/entropy_order_missile.png` | 熵序冰弹独立的 16×16 冰蓝核心纹理 | JoeEnderman | [Assorted Minecraft style textures - crystal.png](https://opengameart.org/content/assorted-minecraft-style-textures-crystalpng) | [crystal.png](https://opengameart.org/sites/default/files/oga-textures/154577/crystal.png) | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/legalcode)；可修改、可重新分发、可商业使用、无需署名、无 SA | `crystal.png` | 仅语义化重命名；未裁剪、未缩放、未改色 | `D150B24D0874984DC8F8D7CEC19A9255E7E5FFB12F45FB8BE46DC64F4FE0D733` | 保留模型层和纹理路径，替换 PNG |

下载归档本身未提交：`IceShatters_0.zip` SHA-256 `B84EA396FAC1AF183DD2CB205A01EDAA94B493FFB36965EAFE59912E41CF9EB7`；`PortalSFX.zip` SHA-256 `4FEFD079378C158895F3DF9A553E6A4ADD3CB883D9AC552A4A3CEF481E1240EF`。首轮提取前均已检查绝对路径和 `..` 路径穿越；本轮又移除了 Portal 音频及不再使用的冰裂片段，当前只保留上表的 `ice_shatter_3.ogg`。

## 声音事件与基础文件复用

声音事件 ID 是稳定替换边界。除化身结算继续使用已认可的 CC0 OGG 外，其余事件由 `sounds.json` 选定带字幕的原版主音，`EIDSoundscapes` 再叠加原版辅助层；没有复制 Minecraft 声音文件。

| 声音事件 | 基础文件/运行时事件 | 实际调用点 | 设计角色 |
|---|---|---|---|
| `entropy_icicle_generation` | 紫水晶钟鸣 + 晶簇放置/共鸣 | `EntropyIcicleEntity` 生成阶段 | 清脆冰晶凝聚 |
| `entropy_icicle_shoot` | 三叉戟投掷 + 雪球投掷 + 高音钟鸣 | `EntropyIcicleEntity` 发射阶段 | 锐利发射 |
| `entropy_icicle_hit` | 紫水晶轻击 + 玻璃/晶簇轻击 | `EntropyIcicleEntity` 命中/结束阶段 | 较轻、清脆的冰晶命中 |
| `entropy_order_missile_launch` | 潜影贝射击 + 紫水晶共鸣 + 信标启动 | `EntropyOrderMissileEntity.onAddedToLevel` | 不含三叉戟音色的规整冰核升压发射 |
| `entropy_order_missile_impact` | 监守者音爆 + 玻璃/晶簇破碎 | `EntropyOrderMissileEntity.finish` | 冰弹命中/射程终点爆裂 |
| `timeline_freeze` | 潮涌核心 + 信标 + 紫水晶共鸣 | `EntropyIceTimelineService.cast` 成功提交后 | 低音时线冻结 |
| `timeline_shatter` | 玻璃/晶簇破碎与轻击 | `EntropyIceTimelineService.spawnProjectionBreak` | 虚影破碎 |
| `rift_open` | 末影珍珠投掷 | `EntropyRiftLeapService` 起点 | 克制的裂隙开启 |
| `rift_close` | 末影珍珠投掷 | `EntropyRiftLeapService` 终点 | 克制的裂隙闭合/跃迁落点 |
| `entropy_ice_area_expand` | 信标 + 潮涌核心 + 紫水晶共鸣 | `EntropyIceAreaService.start` | 领域展开；增/减熵模式由播放音高区分 |
| `entropy_crystal_form` | 紫水晶钟鸣 + 晶簇放置/共鸣 | `EntropyIceCondensationService.cast` 成功产出后 | 普通/熵乱结晶由播放音高区分 |
| `entropy_ice_avatar_shell` | 潮涌核心 + 信标 + 晶簇放置 | `EntropyIceAvatarService.cast` 成功后 | 冰壳形成 |
| `entropy_ice_avatar_settle` | `ice_shatter_3` | `EntropyIceAvatarService.settle` | 冰壳结算/脱落 |
| `entropy_reverse_scale_record` / `entropy_reverse_scale_restore` | 磁石罗盘锁定/重生锚耗尽 + 低音量钟鸣与时序层 | `EntropyReverseScaleService` 成功记录/回溯后 | 克制的记录时间与倒放回溯感 |
| `entropy_chaos_breath_start` / `entropy_exile_breath_start` | 风弹迸发/潮涌核心短鸣 + 低音量晶体层 | 两种吐息的新引导会话 | 吐息开始反馈 |
| `entropy_ice_storm_start` | 风弹迸发 + 晶簇放置 | `EntropyIceStormService.cast` 首次成功施放 | 风暴成形反馈 |
| `entropy_state_shift` | 信标状态选择 + 低音量钟鸣 | `EntropyChaosBreathService` 跨越熵值区间时 | 状态改变反馈 |

## 技能、模型、纹理、粒子与声音映射

模型层（客户端把 Java 几何烘焙为可渲染模型的唯一键）必须与渲染器一一对应；重复键会让不同实体烘焙或读取同一几何。ItemDisplay（Minecraft 用于同步并展示物品模型的实体）只承担画面表现；CustomModelData（用同一物品选择不同资源模型的 Minecraft 物品组件）只在无存档的显示实体上设为 1，不新增玩法物品。本阶段只改表现层调用，不改技能判定、伤害、冷却、资源或存档。

| 技能/系统 | 模型与纹理 | 粒子 | 声音 | 实际调用点与本阶段结论 |
|---|---|---|---|---|
| 熵序冰弹 | 独立 `entropy_order_missile` 模型层；一组阶梯冰晶核心；独立 CC0 纹理；中心模型与环绕显示均按 1.5 倍渲染 | `END_ROD` 轨迹、`SNOWFLAKE` 命中 | 发射、命中 | `EntropyOrderMissileEntity`、`EntropyOrderMissileRenderer`、`OrbitingEntropyOrderMissileItemDisplayManager`；已消除复制粘贴造成的模型层、模型类和纹理错误复用 |
| 熵乱吐息 | Dragon Survival 2.0.51 吐息管线；无独立实体模型 | 自定义半透明粒子读取同步熵值，在 0–8–14–20 间连续呈现蓝白→冰蓝→深蓝→深紫；纹理帧仍运行时复用原版 `generic_0..7` | 开始音；跨熵区间状态音；重生锚、旋风、传送门、潮涌核心与紫水晶共鸣组成的持续声景 | 保留 Dragon Survival 的龙吻部定位与跟踪同步，颜色随实际熵值连续变化 |
| 放逐吐息 | 吐息仍走 Dragon Survival 2.0.51 管线；命中后由客户端直接复用目标当前生物模型/玩家龙模型，绘制三个前后错位的半透明冰蓝虚影 | 自定义半透明混色雪尘；三个虚影位置分别混入 `SNOWFLAKE`、`CLOUD` 与冰蓝 Dust 冰雾 | 专用开始音；潮涌核心、旋风、信标、传送门与晶体共鸣组成的持续声景 | `ExileRenderEvent` 只绘制对应生物本体模型并抑制装备、手持物和普通附加层；不复制目标实体、不增加外部模型或纹理 |
| 熵冰领域 | 熵减伤害脉冲生成无存档、无物理碰撞的施法者龙模型投影，从目标上方随机方向扑击并淡出；熵增加速目标复用其当前生物/玩家龙模型绘制移动残影 | 保留有上限的低/中/高熵背景粒子；扑击轨迹混入对应熵区间 Dust 与 `SNOWFLAKE` | `entropy_ice_area_expand` | `EntropyIceAreaService`、`EntropyAreaDragonProjectionEntity/Renderer`、`EntropyTemporalAfterimageLayer`；熵减伤害改在扑击淡出后由服务端权威结算，不创建生物克隆 |
| 熵逆冰鳞 | `entropy_icicle` 物品的 CustomModelData=1 指向稳定模型 `entropy_ice_scale`，运行时取 `minecraft:item/prismarine_shard` 纹理 | 客户端 `DRAGON_BREATH`，每 4 tick 单粒 | 记录、回溯混合音 | `OrbitingEntropyIceScaleItemDisplayManager/Entity`；已从普通冰锥外观分离，仍保留原实体生命周期 |
| 熵冰化身 | 复用玩家当前龙模型：保留主冰壳，并叠加两层高透明度、低/高熵差分配色的微振幅往复平移虚影 | 客户端低熵冰蓝 Dust+Snowflake，高熵蓝紫 Dust+Reverse Portal；计数受限 | 冰壳形成、结算 | `EntropyIceAvatarVisualEvent`、`EntropyIceAvatarService`；本地第一人称完全跳过三维冰壳/虚影，只保留 UI 遮罩，避免遮挡视线；没有循环音 |
| 熵冰时线 | 投影实体由专用客户端渲染器复用施法者当前 Dragon Survival 龙模型；以 0.55 倍渲染，按熵阈值使用更透明的冰蓝/蓝紫色，视觉位置下移 0.6 格，朝施法者水平视线方向并锁定俯仰/翻滚；实体包围盒为 0.25×0.5 格，`Display` 实体保持无物理碰撞 | 冰蓝/蓝紫 Dust、`SNOWFLAKE`、`END_ROD`、低熵电火花/高熵逆向传送门与逃生路径 | 冻结、每个虚影破碎 | 透明龙模型使用 Dragon Survival 同类的背面剔除透明渲染，避免双面透明几何的深度排序闪烁；下移只作用于客户端画面，服务端回溯落点不变 |
| 熵冰凝聚 | 产物继续使用普通/熵乱冰锥模型；熵乱物品覆盖为运行时 `minecraft:block/amethyst_block` 紫晶纹理；两种冰锥的实体与显示渲染均放大 6 倍 | 当前无独立凝聚粒子 | `entropy_crystal_form` | `EntropyIceCondensationService`；以音高区分普通/熵乱，不改产出和概率 |
| 熵冰风暴 | 复用普通/熵乱冰锥 ItemDisplay，多层轨道由既有实体管理 | 现有显示实体轨迹粒子 | 风暴开始音；潮涌核心、旋风、传送门、信标与晶体共鸣组成的持续声景 | `EntropyIceStormService` 与相关显示实体；第一阶段保留，后续可只替换冰锥基础模型/纹理并自然传播 |
| 熵隙跃迁 | 无实体模型 | 起点深蓝 Dust+Reverse Portal 收束，路径紫 Dust+Reverse Portal，终点蓝白 Dust+Snowflake+CLOUD | `rift_open`、`rift_close` | `EntropyRiftLeapService`；起点/终点分别播放一次，不引入需清理的循环音 |
| 熵冰坚韧 | 没有独立模型 | 三档分别以蓝白、深蓝、深紫 Dust 为主体，并混入雪花、幽匿爆点/逆向传送门；第三档额外迸出冰锥物品碎片 | 第一档提高盾牌格挡与高音晶簇响度，形成更清楚的清脆格挡；第二档降低铁砧音高并加入玄武岩钝击；第三档保持高响度玻璃/晶簇/深板岩碎裂 | `EntropyIceTenacityEvent` 按最终受击层级触发一次反馈，不改变伤害判定 |
| 熵冰层数/熵核/复苏/自然熵变 | 没有独立模型 | 只继承相关主动技能或现有效果反馈 | 没有专用声音 | 列为后续原创资源缺口，不为消警告改动逻辑 |
| `fade_in_snowflake` 自定义粒子 | `particles/fade_in_snowflake.json` 运行时引用 `minecraft:generic_0..7` | 已有 DeferredRegister 和客户端 provider；当前没有技能调用点 | 不适用 | 资源链闭合但暂未使用；放逐吐息另以 `generic_7..0` 实现细小的混色雪尘，不复制原版纹理文件 |

## Minecraft 1.21.1 运行时引用

以下 ID 已在项目解析出的 NeoForge 21.1.218/Minecraft 1.21.1 源码注册表中核对；不把对应官方文件随模组重新分发。

| 类型 | 精确 ID | 用途 |
|---|---|---|
| SoundEvent | `minecraft:block.amethyst_block.chime`、`minecraft:block.amethyst_block.resonate`、`minecraft:block.amethyst_cluster.place`、`minecraft:block.amethyst_cluster.break`、`minecraft:block.glass.break` | 凝聚、共鸣与冰裂层 |
| SoundEvent | `minecraft:item.trident.throw`、`minecraft:entity.snowball.throw`、`minecraft:entity.shulker.shoot`、`minecraft:entity.warden.sonic_boom` | 冰锥发射、熵序冰弹发射与冰弹冲击层；熵序冰弹发射不再使用三叉戟音色，冰锥命中不再使用监守者音爆 |
| SoundEvent | `minecraft:block.beacon.activate`、`minecraft:block.conduit.activate` | 领域、时线、化身的宏大低频层 |
| SoundEvent | `minecraft:entity.ender_pearl.throw` | 熵隙跃迁开启与闭合层 |
| SoundEvent | `minecraft:item.lodestone_compass.lock`、`minecraft:block.respawn_anchor.deplete`、`minecraft:block.beacon.power_select`、`minecraft:entity.breeze.wind_burst`、`minecraft:block.conduit.ambient.short` | 记录/回溯、熵状态改变和技能开始层 |
| SoundEvent | `minecraft:block.respawn_anchor.ambient`、`minecraft:entity.breeze.whirl`、`minecraft:block.portal.ambient`、`minecraft:block.conduit.ambient`、`minecraft:block.conduit.ambient.short`、`minecraft:block.beacon.ambient` | 两种吐息与风暴的持续低频、风压和空间共鸣层 |
| SoundEvent | `minecraft:item.shield.block`、`minecraft:block.anvil.land`、`minecraft:block.netherite_block.hit`、`minecraft:block.basalt.hit`、`minecraft:block.deepslate_tiles.break` | 熵冰坚韧三档格挡、钝击和重型碎裂层 |
| ParticleType | `minecraft:snowflake` | 普通冰、命中、领域、时线、裂隙终点 |
| ParticleType | `minecraft:reverse_portal` | 高熵、放逐、裂隙收束/路径 |
| ParticleType | `minecraft:portal` | 熵乱冰锥粒子 |
| ParticleType | `minecraft:end_rod` | 熵序冰弹规整轨迹 |
| ParticleType | `minecraft:dust` | `DustParticleOptions` 的熵区间颜色载体 |
| ParticleType | `minecraft:cloud` | 裂隙体积边缘与放逐三重虚影冰雾 |
| ParticleType | `minecraft:dragon_breath` | 鳞片/冰弹显示实体局部轨迹 |
| Particle atlas sprite | `minecraft:generic_7` 至 `minecraft:generic_0` | `entropy_exile_breath` 的细小混色雪尘动画帧；只做运行时引用 |
| ParticleType | `minecraft:electric_spark` | 低熵时线虚影破碎的锐亮碎片 |
| Item texture | `minecraft:item/prismarine_shard` | 临时熵冰鳞片模型 |
| Block texture | `minecraft:block/amethyst_block` | 熵乱冰锥物品/ItemDisplay 的紫晶表面 |
| Model parent | `minecraft:item/generated`、`minecraft:block/block` | 物品模型父级 |
| Particle atlas sprite | `minecraft:generic_0` 至 `minecraft:generic_7` | `fade_in_snowflake`、`entropy_chaos_breath` 与反向播放的 `entropy_exile_breath` 动画帧 |

## 本地资源修复与退役文件

- `assets/dragonsurvival/textures/item/entropy_ice_dragon.png` 与 `assets/entropy_ice_dragon/textures/item/test.png` 原先的 Git blob 实际签名为 Photoshop `8BPS`，只是误用了 `.png` 扩展名，因此 Minecraft 报 missing sprite。两处现均复制项目已完成的 `assets/entropy_ice_dragon/textures/item/entropy_ice_dragon.png` 原图字节；没有重画或改色。三处当前 SHA-256 均为 `06FB2C6FB0A0258C0CC8023959B39FBA94A8C5DDB0AFF6D751AEE5663114E4E9`。
- 已移除无法追溯作者和许可证的旧 `entropy_icicle_generation.ogg`（SHA-256 `34EE7E1145CAD65DD7232B5D4F4CE654C83E5C454ADF2F2284E4D9E52F96F29B`）与 `entropy_icicle_hit.ogg`（SHA-256 `437659AD9AABCE8CFB96FEB571078DCFFAB798350AA4C34759884FD7B1202725`）。事件 ID 保留，当前由 Minecraft 原版运行时事件和叠音供声。
- 第二轮听感返工后，`ice_crystal_form_1/2`、`ice_shatter_1/2` 与 `rift_fold` 已从分发资源中移除，改为原版运行时叠音；这些未提交文件不能从 Git 恢复，如确需恢复只能从上方记载的原始下载归档重新选择和提取。用户认可的化身结算仍使用 `ice_shatter_3.ogg`。

## 拒绝或暂缓的候选

| 候选 | 作者与原始页面 | 直接下载 | 许可证与权利 | 原始文件/下载审计 | 结论与理由 |
|---|---|---|---|---|---|
| Magic Spell SFX 1–7 | JaggedStone；[原始页面](https://opengameart.org/content/magic-spell-sfx) | [1](https://opengameart.org/sites/default/files/magical_1_0.ogg)、[2](https://opengameart.org/sites/default/files/magical_2.ogg)、[3](https://opengameart.org/sites/default/files/magical_3.ogg)、[4](https://opengameart.org/sites/default/files/magical_4.ogg)、[5](https://opengameart.org/sites/default/files/magical_5.ogg)、[6](https://opengameart.org/sites/default/files/magical_6_0.ogg)、[7](https://opengameart.org/sites/default/files/magical_7_0.ogg) | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/legalcode)；允许修改、重新分发、公开和商业使用；无需署名、无 SA | `magical_1.ogg` 至 `magical_7.ogg`；SHA-256 依次为 `119F9061A566C72C1C58444B03F8685B833079EF268DDA02FE742EB34D3BC68F`、`84A70F63F3F21E5BA4A48285B760A663D422AD3FEDDBA2F3CBADD94B76CDC52E`、`9FAC648A1DE869CF9CA2F4B3F1CD47F1766A3EE9D2FDEC45831234401D7B2392`、`B7862D109B4013DFB2A389A10F8917203BEB0EFC458444BC5A1B8ADA605CC118`、`69AAAAED729CACB518005A5D24074196DB3C5FFFC0ED2CD01AD864FBED4A62BE`、`0A18EE3460CF3FD79C3771BBF94C20C26D34B65AB60D0B0E15694FFCAD815955`、`2817DA4F5DF69FF993BAFFD6594A2F2A069F85EE2A02019F97DB2246E350A76B`；只读检测后临时文件已删除 | 拒绝导入：全部为 44.1 kHz 立体声；本阶段调用均为定位音效，本机没有现成 OGG 单声道转换工具，避免重复有损转码 |
| Pixel Art Spells / Ice Lance | DevWizard；[原始页面](https://opengameart.org/content/pixel-art-spells) | [pixelart_spells_1.zip](https://opengameart.org/sites/default/files/pixelart_spells_1.zip) | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/legalcode)；允许修改、重新分发、公开和商业使用；无需署名、无 SA | `Pixelart Spells/PNG Files/Ice Lance.png`；ZIP SHA-256 `BF6E751559942AAD40A50359AB5AE8F9750054546DE0B21B4519D39904E163CB`；选定 PNG SHA-256 `96368E4F3845FEA74C5439C634F04BB13DB660C9508B9948D6F39285B35C188A`；未修改，临时文件已删除 | 暂缓：64×16 横向动画条过细，不能直接作为现有 3D 实体纹理；ZIP 中的 `.ase` 源文件只列名、未使用 |
| Freeze Spell | artisticdude；[原始页面](https://opengameart.org/content/freeze-spell-0) | [freeze.wav](https://opengameart.org/sites/default/files/freeze.wav) | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/legalcode)；允许修改、重新分发、公开和商业使用；无需署名、无 SA | `freeze.wav`；未下载、未修改、无本地哈希 | 暂缓：只提供 WAV；Minecraft 资源需要 OGG，本机没有现成编码器 |
| Ice spells | bart；[原始页面](https://opengameart.org/content/ice-spells) | [icespells.zip](https://opengameart.org/sites/default/files/icespells.zip) | 页面标 [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/legalcode)，但作品说明其派生自外部 pdsounds 录音 | `icespells.zip`；未下载、未修改、无本地哈希 | 拒绝自动导入：未完成上游录音原始页面与权利链核验；已有权利链更清楚的 CC0 替代 |
| Ticking clock | bart；[原始页面](https://opengameart.org/content/ticking-clock) | [ticks.zip](https://opengameart.org/sites/default/files/ticks.zip) | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/legalcode)；允许修改、重新分发、公开和商业使用；无需署名、无 SA | `ticks.zip`；未下载、未修改、无本地哈希 | 暂缓：素材包含循环钟表声；当前技能没有可靠的开始/停止/死亡/换维度完整生命周期，不引入循环音 |
| Kenney Particle Pack | Kenney；[原始下载页](https://kenney.nl/assets/particle-pack) | 原始页内的 “Continue without donating” 下载入口 | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/legalcode)；允许修改、重新分发、公开和商业使用；无需署名、无 SA | 下载包未下载、未修改、无本地哈希 | 暂缓：现有原版粒子组合已覆盖第一阶段，高分辨率通用 VFX 会增加体积且没有不可替代角色 |

## 署名与许可证履行

实际导入文件全部为 CC0 1.0，不存在强制署名、许可证文本随附或相同方式共享义务。建议但不强制的项目致谢文本：

> Temporary avatar-settle ice sound by IgnasD (CC0 1.0, OpenGameArt). Temporary entropy order missile texture by JoeEnderman (CC0 1.0, OpenGameArt).

## 未来原创替换点

| 稳定入口 | 当前临时实现 | 原创替换时应保持 |
|---|---|---|
| `entropy_order_missile` 模型层 | 一组低多边形阶梯冰晶 | EntityType、模型层 ID、渲染器入口、碰撞箱和同步数据 |
| `textures/entity/entropy_order_missile/entropy_order_missile.png` | CC0 16×16 冰蓝纹理 | 路径以及与当前模型采样位置兼容的 16×16 布局 |
| `entropy_ice_scale` 物品模型 | CustomModelData=1 + 原版海晶碎片纹理 | CustomModelData 值与模型 ID；只换 JSON/纹理 |
| 时线投影显示实体 | 玩家当前龙模型的半透明缩小虚影 | 实体类型、owner UUID、projection index、服务端位置与 Dragon Survival 2.0.51 客户端适配边界 |
| 技能语义声音事件 | 原版运行时叠音；仅化身结算保留 `ice_shatter_3` | `sounds.json` 中的语义事件 ID 和 `EIDSoundscapes` Java 调用点 |
| 熵乱冰锥物品纹理映射 | 运行时紫晶方块纹理 | `entropy_chaos_icicle` 模型 ID；后续只换专用原创纹理 |
| 原版粒子组合 | Dust + Snowflake/Portal 系列 | 服务端/客户端边界、数量上限、熵区间颜色语义 |

背景音乐没有接入：当前没有明确的触发、停止、死亡、换维度和退出清理设计，短技能音效已覆盖本阶段的高价值反馈。
