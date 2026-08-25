# 熵冰龙 Dragon Survival UI 资源审计

> 阶段：四套全量候选已完成并通过静态验收；第一阶段代表样张已归档；仍不接入正式资源。  
> 审计基线：`a87bcaea5e4842d52f15ada5cd0ef5f21f9a9d71`（`Complete Entropy and Entropy Ice buff's hud`）。  
> 目标环境：Minecraft 1.21.1、NeoForge 21.1.218、Java 21、Dragon Survival 2.0.51、`pack_format` 48。  
> Addon namespace：`entropy_ice_dragon`。

## 1. 结论摘要

- 基线审计时工作树干净；第一阶段代表样张已完整归档至 `art/ui-review/archive/phase1_initial_review_a87bcae_2026-08-25/`。当前审阅区已扩展为 A/B/C/D 四套全量候选、43 张联系表、manifest、schema 2 校验报告与生成工具；仍未修改正式游戏资源。
- 项目实际解析到的 Dragon Survival 构件是 `2.0.51`，缓存 JAR 的 SHA-256 为 `B16904B6F5CC4ACDD6BC96FEDF9FA3A1C88575C67305D7CF6898C322676305FD`。本地 Dragon Survival 源码仓库为 `2.0.61`，只能用于风格观察，不能决定 2.0.51 的资源契约。
- 当前有 23 个能力：10 个主动、13 个被动。所有能力只引用同一张 16×16 fallback；按 Dragon Survival 的“0 级未学习 + 已学习等级”映射，完整正式能力图标需要 94 张 32×32 PNG。
- 29 个自定义 MobEffect 中，目前静态确定至少 10 个会向玩家显示图标；6 个可沿用对应技能的正确像素设计，但仍需在 `textures/mob_effect` 下保存独立 PNG；4 个需要独立设计。
- 当前物种 JSON 的施法条、祭坛 Banner、食物图集、魔力四态、成长点、左右箭头以及主/副色全部复用洞穴龙资源；阶段图标与身体图标的数据映射也仍指向洞穴龙。
- 正式路径当前真正完成的专属 UI 只有两张 27×9 HUD 图集：`entropy.png` 与 `entropy_ice.png`。它们是本次调色与像素语言的首要锚点，不在本轮重绘或替换。
- 当前没有专属 Dragon Soul 的 loader JSON、物品模型与 16×16 灵魂纹理。现有 500×500 `entropy_ice_dragon.png` 是普通物品纹理，不能自动成为 Dragon Survival 龙魂。
- “熵蚀冰核”目前由代码直接施加隐藏的原版负面效果，并不是注册到 Dragon Survival 的 `DragonPenalty` 条目。第一阶段制作过一个明确标为“未接线”的代表样张，本轮四套全量候选也各保留一张未接线候选；正式接入仍需要用户另行批准数据/玩法入口。
- 不应覆盖 Dragon Survival 全局 UI，也不应直接替换上游 `fear` 或 `item_blacklist` 图标，否则会影响其他龙种。
- 本轮已完成每风格 128 张、四风格共 512 张候选 PNG：94 张能力、10 张可见效果、23 张物种级/杂项 UI，以及 1 张未接线的条件缺陷候选；另生成 43 张联系表。
- `validation-report.json` 的 schema 2 静态验收为通过：四风格各 71 组相邻等级差分全部通过，未发现风格内或跨风格重复哈希，也没有半透明像素；14 格食物图集合同与身份资产 6%–14% 金色硬门槛也全部通过。
- 以上资源全部位于 `art/ui-review` 审阅区；尚未接入 `src/main/resources`，正式路径、JSON 引用与玩法入口均保持原状。

## 2. 证据优先级与版本边界

### 2.1 权威来源

1. 当前项目解析到的 Dragon Survival 2.0.51 JAR及其字节码/资源。
2. 当前项目的物种、能力、标签、数据映射、MobEffect 注册与客户端显示逻辑。
3. `doc/熵冰龙-种族介绍.md`，仅用于补充设计意图；当它与代码或 JSON 不一致时，以实际实现为准。
4. Dragon Survival 2.0.61 本地源码，仅用于观察官方三种龙的美术组织与同类资源差异。
5. 当前熵值/熵冰 HUD、用户提供的最新五态熵序冰弹、OC 配色图与官方施法条截图。
6. 晶咒龙只提供像素密度、切面与明暗组织等抽象观察；其资源标注为 All Rights Reserved，不复制、描摹、裁切、改色或复合使用。

### 2.2 精确构件

```text
C:\Users\Administrator\.gradle\caches\modules-2\files-2.1\curse.maven\dragons-survival-420799\7296733\996ecb9bfaed07eca7d8ac8cc74a98a1fcd5cdef\dragons-survival-420799-7296733.jar
```

- Dragon Survival：2.0.51
- CurseMaven file id：7296733
- SHA-256：`B16904B6F5CC4ACDD6BC96FEDF9FA3A1C88575C67305D7CF6898C322676305FD`
- 本地官方仓库版本：2.0.61，存在版本差异，不得用其新增字段反推或修改 2.0.51 项目。

## 3. Dragon Survival 2.0.51 的真实资源契约

### 3.1 ID 与路径不能混用

| 类别 | JSON 中的值 | 实际 PNG/JSON 位置 | 关键点 |
|---|---|---|---|
| `DragonAbility.icon` | GUI sprite ID，例如 `entropy_ice_dragon:abilities/foo_0` | `assets/entropy_ice_dragon/textures/gui/sprites/abilities/foo_0.png` | ID 中不写 `textures/gui/sprites` 或 `.png` |
| `DragonPenalty.icon` | GUI sprite ID | `assets/<namespace>/textures/gui/sprites/penalties/...png` | 覆盖上游 ID 会影响其他物种 |
| `MiscResources` / `StageResources` | 完整 texture resource，例如 `entropy_ice_dragon:textures/gui/custom/...png` | 与值完全对应的 `assets/<namespace>/textures/...png` | 与 GUI sprite 规则不同 |
| MobEffect | 效果注册 ID | `assets/entropy_ice_dragon/textures/mob_effect/<effect_id>.png` | 原版/NeoForge effect atlas；每个路径需真实文件 |
| Custom Soul | `custom_soul_icons/*.json` 中的 standalone model ID | loader JSON → `models/item/*.json` → `textures/item/*.png` | 三层都要存在，不能用普通物品纹理代替 loader |

### 3.2 等级图标映射

- `texture_entries` 读取后按 `from_level` 从高到低匹配，取第一个 `from_level <= 当前等级` 的条目。
- 必须提供 `from_level: 0`；否则低等级可能错误回退到最高阈值条目。
- 0 级表示未学习/禁用状态。Dragon Survival 不保证另加稳定的禁用底板，因此 0 级图标本身必须清楚表达未学习。
- 已学习等级从 1 开始。`maximum_level: 4` 因而需要 0、1、2、3、4 共 5 个资源态，不是 4 张。
- 当前 23 个能力的 `texture_entries` 全部只有 `from_level: 0`，并指向同一张 fallback。

### 3.3 精确尺寸与绘制方式

| 家族 | 2.0.51 契约/官方惯例 | 状态与绘制 |
|---|---:|---|
| 能力图标 | 32×32 | 能力按钮约 34×34、热键/tooltip 16×16、施法条中央 36×36；原图必须在缩放后仍可读 |
| 缺陷图标 | 32×32 | 缺陷按钮约 35×35；允许 icon 为空，空 icon 不显示于对应界面 |
| 可见 MobEffect | 建议 18×18 | 原版/NeoForge HUD 与物品栏通常按 18×18 显示；DS 2.0.51 自带资源混有 16/18/20，但本项目统一用 18×18 |
| 施法条框 | 196×47 | 客户端固定 blit 196×47；中心图标位于 `(78,3)`，显示 36×36 |
| 施法进度 | 191×4 | 全局 fill 从框内 `(2,41)` 向右裁切，宽度 `int(191 × progress)`，并乘 `primary_color`；物种没有独立 fill 文件 |
| 魔力 | 9×9 ×4 | `full`、`reserved`、`recovery`、`empty`；四态必须共用锚点与外轮廓语言 |
| 成长点 | 8×16 ×2 | `empty`、`full`；full 由下向上 scissor，像素必须完全对齐 |
| 成长箭头 | 12×16 ×4 | 左/右各 `main`、`hover` |
| 阶段图标 | 20×20 ×8 | 新生/青年/成年/远古各 `main`、`hover`；官方 main 灰阶、hover 物种色 |
| 祭坛/物种 Banner | 49×294 | 上半 49×147 是彩色 hover，下半 49×147 是灰阶 normal；大龙预览是实体渲染，没有额外 portrait PNG Codec |
| 食物图集 | 256×256 | 2.0.51 消费固定格位，实际主要使用顶部 9px 行；不得重新发明格位布局 |
| 营养/饱和字形图 | 27×18 | 默认字体图为 3列×2行、每格 9×9；自定义时需同时提供 font JSON |
| Dragon Soul 纹理 | 16×16 | 透明背景物品图；另需 loader JSON 和 item model JSON |
| 现有熵 HUD | 27×9 ×2 | 每张水平排列 full/half/empty 三个 9×9 单元；已经完成，不替换 |

施法条的官方文件存在一个上游不一致：洞穴龙文件为 196×47，森林龙与海龙文件为 195×47，但 2.0.51 客户端仍固定按 196×47 绘制。本项目候选统一使用正确的 196×47 画布。

`bar_empty.png` / `bar_full.png` 8×68 在较新官方资源中存在，但没有找到当前消费者；本审计把它们列为遗留/未证实资源，不计入 2.0.51 必需生产数量。

## 4. 官方三种龙资源观察

以下路径为模式说明，不是允许复制的素材。

| 家族 | 洞穴龙 | 森林龙 | 海龙 | 观察 |
|---|---|---|---|---|
| 能力 | `textures/gui/sprites/abilities/cave/` | `.../forest/` | `.../sea/` | 32×32，0态后接连续等级；2.0.51 标签展开分别约 72/66/68 个状态 |
| 缺陷 | `textures/gui/sprites/penalties/cave/` | `.../forest/` | `.../sea/` | 32×32，近乎不透明；三者也复用全局 fear/item blacklist |
| 施法条 | `textures/gui/custom/casting_bars/cave/cast_bar.png` | `.../forest/cast_bar.png` | `.../sea/cast_bar.png` | 灰阶剪影框；进度使用全局 fill 与物种主色 |
| 魔力 | `textures/gui/custom/mana_icons/cave/` | `.../forest/` | `.../sea/` | 9×9 四态，三种龙 alpha 轮廓一致，主要换配色 |
| 成长 | `textures/gui/custom/stage/cave/` | `.../forest/` | `.../sea/` | 点、箭头、阶段图标按同一尺寸契约组织 |
| Banner | `textures/gui/custom/altar/cave/altar_icon.png` | `.../forest/altar_icon.png` | `.../sea/altar_icon.png` | 49×294 两态纵向图集 |
| 食物 | `textures/gui/custom/food_icons/cave_food_icons.png` | `.../forest_food_icons.png` | `.../sea_food_icons.png` | 256×256 固定格位 |
| 龙魂 | `custom_soul_icons/cave*.json` + model + texture | forest 对应链 | sea 对应链 | 纹理 16×16，loader/model/texture 三层绑定 |

原生风格共同点：1px 硬边、有限调色、清楚主体剪影、简单块面阴影、等级序列稳定锚点。熵冰龙风格 A 只继承这些抽象规则，不复制任何官方像素、轮廓或龙形剪影。

## 5. 正式项目资源状态与缺口（不含 `art/ui-review` 候选）

### 5.1 已完成且保留

| 文件 | 尺寸/模式 | 状态 |
|---|---|---|
| `assets/entropy_ice_dragon/textures/gui/custom/entropy.png` | 27×9 RGBA | full/half/empty；现有熵值 HUD，保留 |
| `assets/entropy_ice_dragon/textures/gui/custom/entropy_ice.png` | 27×9 RGBA | full/half/empty；现有熵冰 HUD，保留 |

HUD 每行 10 格、每格表达 2 点/层；熵值大于 17 时有代码抖动。当前没有数字、动态核心阈值线或技能特定阈值提示。本轮不改变 HUD 逻辑。

### 5.2 占位或复用

| 项目 | 当前引用 | 结论 |
|---|---|---|
| 23 个能力 | `entropy_ice_dragon:abilities/entropy_ice_fallback` | 同一张 16×16 fallback 覆盖全部等级；需要 94 个 32×32 正式状态 |
| `ability_bar` | `dragonsurvival:.../casting_bars/cave/cast_bar.png` | 复用洞穴龙；需要专属 196×47 |
| `altar_banner` | `dragonsurvival:.../altar/cave/altar_icon.png` | 复用洞穴龙；需要专属 49×294 |
| `food_sprites` | `dragonsurvival:.../cave_food_icons.png` | 复用洞穴龙；可选但建议专属化 |
| `food_tooltip` | 洞穴龙字形 `EA02` / `EA05` | 复用全局洞穴龙格位；若专属化需 27×18 图 + font JSON |
| `growth_crystal` | 洞穴龙 point main/hover | 复用；需要 8×16 empty/full |
| 左右成长箭头 | 洞穴龙四张 | 复用；需要 12×16 四态 |
| `mana_sprites` | 洞穴龙四张 | 复用；需要 9×9 四态 |
| 主/副色 | `#E84141` / `#730B0B` | 洞穴龙红色；应改为熵冰调色令牌，但本轮不改 JSON |
| 阶段图标 | 洞穴龙四阶段 main/hover | 数据映射可按物种专属化；需要 20×20 八态 |
| 身体方向图标 | 内置洞穴 body 的五向图 | 绑定的是共享 `DragonBody`；直接覆盖会影响别的物种，默认不生产 |

### 5.3 正式路径当前无资源

- `assets/entropy_ice_dragon/textures/mob_effect/` 下没有任何 PNG。
- `assets/entropy_ice_dragon/custom_soul_icons/` 下没有 loader JSON。
- 没有 `entropy_ice_dragon_soul` item model 或 16×16 soul texture。
- 没有熵冰龙专属缺陷数据与图标。
- 现有 500×500 `models/item/entropy_ice_dragon.json` / `textures/item/entropy_ice_dragon.png` 是普通物品链；`assets/dragonsurvival/textures/item/entropy_ice_dragon.png` 的重复图片也没有被 soul loader 引用。

## 6. 能力与等级审计

### 6.1 总量

- `dragon_ability` JSON：23
- 物种能力标签：23
- `order.json`：23
- 三者集合与排序一致
- 主动：10；被动：13
- 单级能力 10 个：每个需 0、1 两态，共 20 张
- 四级能力 11 个：每个需 0–4 五态，共 55 张
- 七级能力 1 个：0–7 八态，共 8 张
- 十级能力 1 个：0–10 十一态，共 11 张
- 正式能力 PNG 总数：`20 + 55 + 8 + 11 = 94`
- 若把每个能力的一张基础设计计为 23 个基础资源，额外等级/未学习差分为 `94 - 23 = 71` 张。

### 6.2 逐能力语义

| 能力 ID | 类型 | 最大等级/解锁 | 实际机制与熵差分 | 熵冰影响 | 公开效果/图标关系 | 正式状态数 |
|---|---|---|---|---|---|---:|
| `entropy_order_missile` | 主动 | 4；growth 0/25/40/60 | 伤害/时停随等级；熵 +2；固定 `<6 / [6,12) / >=12`，不读取动态熵核阈值 | 无直接层数倍率 | `time_stop` 可见；施法触发器隐藏 | 5 |
| `entropy_chaos_breath` | 主动引导 | 4；growth 0/25/40/60 | 每秒伤害随等级；熵 -0.3/秒；`<8 / [8,14) / >=14` 改伤害、范围和环境加速 | 无直接层数倍率 | 无目标 MobEffect；`entropy_time` 隐藏 | 5 |
| `entropy_exile_breath` | 主动引导 | 1；成年 growth≥40 | 放逐 20 秒；引导约 +2 熵/秒，无熵区间差分 | 无 | `exile` 与控制效果均隐藏图标 | 2 |
| `entropy_ice_area` | 主动 | 4；growth 0/25/40/60 | 站立熵减、潜行熵增；熵 +5；`<6 / [6,14) / >=14` 改伤害、减甲、加速、加甲 | 每 5 秒给自身 1 层 | reduction/increase、slow/acceleration 可见 | 5 |
| `entropy_reverse_scale` | 主动/回溯 | 4；growth 0/25/40/60 | 记录并恢复生命、食物、熵与安全效果；护甲/韧性随等级；无熵分段 | 记录/恢复相关状态 | `entropy_ice_scale` 可见；cast 隐藏 | 5 |
| `entropy_ice_avatar` | 主动 | 4；growth 0/25/40/60 | 延迟结算伤害；熵 `<13 / >=13` 改减伤收益与层数产出 | 周期 +1；高熵 +2 | `entropy_ice_avatar` 可见；cast 隐藏 | 5 |
| `entropy_ice_timeline` | 主动/时间 | 1；成年 growth≥40 | 清空熵冰、熵 +4；投影数量随消耗层数；熵 `>=15` 数量×1.5但改持续规则 | 全部消耗 | `timeline` 可见；cast 隐藏 | 2 |
| `entropy_ice_condensation` | 主动 | 4；growth 0/25/40/60 | 消耗 3 层、熵 -0.5；产量随等级；`<17 / >=17` 决定普通/熵乱冰锥 | 消耗 3 | 施法触发器隐藏 | 5 |
| `entropy_ice_storm` | 主动 | 1；成年 growth≥40 | 清空层数、熵 +10；施法前熵 `>=10` 进入混乱模式 | 全部消耗并影响发射量 | `entropy_ice_storm` 可见 | 2 |
| `entropy_rift_leap` | 主动/时间 | 4；growth 0/25/40/60 | 距离、裂隙、时停随等级；熵 -1；区间只改变目标高亮颜色，使用动态核心阈值 | 无 | `time_stop` 可见；cast 隐藏 | 5 |
| `natural_entropy_change` | 被动 | 1 | 环境每秒改变熵；寒冷/蓝冰降熵，下界/热环境升熵 | 负责熵蚀与归序周期 | 内部 `entropy_change` 隐藏 | 2 |
| `entropy_balance_law` | 被动 | 1 | 严格 `<7` 受伤×0.5；严格 `>15` 受伤×1.5、近战×2、魔力恢复+50% | 无 | 内部标记隐藏 | 2 |
| `entropy_ice_magic` | 被动 | 10；XP 36×等级 | 每级最大魔力+1；位于指定冰源时每级额外恢复 +0.03 | 无 | 属性修改，无 MobEffect | 11 |
| `entropy_ice_core` | 被动 | 7；XP 24×等级 | 动态阈值 `clamp(12 + 当前等级, 12, 19)`；满级周期给 regeneration I | 核心阈值影响高熵判定 | 原版 regeneration 可见 | 8 |
| `entropy_to_order` | 被动 | 4；XP 64×等级；青年 growth≥25 | 降低自然正向熵变；低端给抗性、高端给力量 | 无 | 原版效果以 `show_icon:false` 使用 | 5 |
| `entropy_ice_claw_and_teeth` | 被动 | 4；growth 0/25/40/60 | 每级攻击速度 +5%、移速 +2.5% | 无 | 属性修改 | 5 |
| `entropy_ice_wings` | 被动 | 1；起始可用 | Dragon Survival 内置飞行 | 无 | DS 内置表现 | 2 |
| `entropy_ice_spin` | 被动条件 | 1；条件授予 | `spin_was_granted` 条件授予，不是 growth/XP | 无 | DS 内置表现 | 2 |
| `entropy_ice_revival` | 被动 | 1 | 死亡取消、恢复状态、熵归零；实际计时器为 10 分钟 | 无直接层数倍率 | 原版吸收/抗性/恢复与 `time_stop` 可见 | 2 |
| `entropy_ice_power` | 被动 | 1 | 每层增最大生命/护甲/最大魔力并增伤；熵 `<4` 时周期增层 | 核心层数能力 | 标记隐藏；公开状态是 `entropy_ice` | 2 |
| `entropy_ice_tenacity` | 被动 | 1；青年 growth≥25 | 按体型对低/中伤害归零或封顶 | 无 | 内部标记隐藏 | 2 |
| `magic_resistance` | 被动 | 4；XP 36×等级 | 符合筛选的魔法/非原版伤害每级 -10%；未发现负面持续时间缩短实现 | 无 | 内部标记隐藏 | 5 |
| `low_entropy_resistance` | 被动 | 4；XP 36×等级 | 熵严格 `<2×等级` 时取消火焰标签伤害并灭火 | 无 | 内部标记隐藏 | 5 |

### 6.3 不能统一成一个阈值图例

全局熵范围是 0–20。通用分类为 `<6`、`6..动态核心阈值`、`>动态核心阈值`，动态阈值为 `clamp(12 + 熵冰核心等级, 12, 19)`。但各技能还使用固定的 10、12、13、14、15、17 等阈值。因此：

- HUD 可以表达全局熵与动态核心线；
- 技能图标只能用“秩序/混乱/时序/增减熵”的符号语义，不能假装所有技能共用一个三段阈值；
- 精确数字应继续由 tooltip/文本说明承载，不把文字或罗马数字塞进图标。

## 7. Buff、Debuff 与图标复用

### 7.1 当前明确可见：10 个

| MobEffect | 分类 | 设计规则 | 建议生产路径 |
|---|---|---|---|
| `entropy_ice_scale` | 有直接对应技能 | 沿用 `entropy_reverse_scale` 的最终正确设计，裁整为独立 18×18 文件 | `textures/mob_effect/entropy_ice_scale.png` |
| `entropy_ice_avatar` | 有直接对应技能 | 沿用同名技能设计 | `textures/mob_effect/entropy_ice_avatar.png` |
| `timeline` | 有直接对应技能 | 沿用 `entropy_ice_timeline` 设计 | `textures/mob_effect/timeline.png` |
| `entropy_ice_storm` | 有直接对应技能 | 沿用同名技能设计 | `textures/mob_effect/entropy_ice_storm.png` |
| `entropy_reduction_area` | 有直接对应技能 | 沿用领域技能的“熵减”变体 | `textures/mob_effect/entropy_reduction_area.png` |
| `entropy_increase_area` | 有直接对应技能 | 沿用领域技能的“熵增”变体 | `textures/mob_effect/entropy_increase_area.png` |
| `time_stop` | 无单一对应技能 | 独立时间冻结符号；冰弹、跃迁、回魂都会产生它 | `textures/mob_effect/time_stop.png` |
| `time_slow` | 无单一对应技能 | 独立减速时间符号 | `textures/mob_effect/time_slow.png` |
| `time_acceleration` | 无单一对应技能 | 独立加速时间符号 | `textures/mob_effect/time_acceleration.png` |
| `entropy_ice` | 无同 ID 技能 | 独立核心层数状态；语义接近 `entropy_ice_power`，但不是同一入口 | `textures/mob_effect/entropy_ice.png` |

“复用”指共享最终像素设计语言；由于 Minecraft 的 atlas 路径不同，仍要把像素数据复制到正确的独立 `mob_effect` PNG，不能依靠路径别名。

### 7.2 默认不生产公开图标：17 个

- 施法/被动内部：`entropy_reverse_scale_cast`、`entropy_ice_avatar_cast`、`entropy_ice_timeline_cast`、`entropy_rift_leap_cast`、`entropy_ice_area_cast`、`entropy_ice_condensation`、`entropy_order_missile`、`entropy_ice_power`、`entropy_balance_law`、`entropy_change`、`entropy_ice_revival`、`entropy_ice_tenacity`、`magic_resistance`、`low_entropy_resistance`。
- 网络/引导协调：`exile`、`entropy_exile_breath_control`、`entropy_time`。

这些效果已明确 `show_icon:false` 或只承担内部协调；不能为了美术显示而修改行为。

### 7.3 孤儿/不确定注册：2 个

- `penalty`
- `entropy_chaos`

未发现实际生产者，不计入当前必需可见图标。若以后接入玩法，再单独审计。

## 8. 缺陷与共享资源边界

当前物种缺陷标签只有：

1. `dragonsurvival:item_blacklist`
2. `dragonsurvival:fear`

它们是 Dragon Survival 的共享条目。直接覆盖同 ID sprite 会改变其他物种的画面，因此本项目不生产覆盖文件。

“熵蚀冰核”当前不是 `DragonPenalty`：它由熵值高于动态核心阈值时直接刷新隐藏的 weakness、mining fatigue、wither。若希望它出现在物种缺陷界面，需要将来新增 addon-owned DragonPenalty 数据与标签引用。这会改变数据入口，超出当前美术候选授权。四套全量候选中的 `entropy_corroded_core` 只用于判断视觉方向，production path 标为条件路径且 `not wired`。

## 9. Dragon Soul 契约

正式链路必须同时具备：

1. `assets/entropy_ice_dragon/custom_soul_icons/entropy_ice_dragon.json`
2. `assets/entropy_ice_dragon/models/item/entropy_ice_dragon_soul.json`
3. `assets/entropy_ice_dragon/textures/item/entropy_ice_dragon_soul.png`（16×16 RGBA）

loader JSON 以物种 ID 与可选 stage 匹配，并指向 standalone model ID。若没有 stage 专用映射，应提供物种级 fallback。现有 500×500 普通物品纹理不满足这个链路。

Dragon Survival 的 `dragon_soul_bar.png` 是 66×40 全局 UI，不存在物种资源入口；不覆盖。

## 10. 消费端驱动的资源分类矩阵

表中“候选数”按已经交付的 A/B/C/D 四套全量方案计算；状态写在一个图集中的，仍按一个 PNG 计。候选完成不等于正式接入，表中的“确认”列仍是进入 `src/main/resources` 前的决策门槛。

| 家族 | 用途/消费者字段 | 2.0.51 路径与尺寸 | 官方三龙路径模式 | 状态/等级 | Alpha | 当前引用与状态 | 建议生产路径 | 候选数 | 最终 PNG | 确认 | 影响其他龙 |
|---|---|---|---|---|---|---|---|---:|---:|---|---|
| 23 个能力 | `DragonAbility.icon.texture_entries` | GUI sprite；32×32 | `abilities/{cave,forest,sea}/...` | 0态 + 1..max，共94 | 可不透明 | 16×16 fallback，占位 | `textures/gui/sprites/abilities/<id>_<level>.png` | 376 | 94 | 需选风格 | 否 |
| 10 个可见效果 | MobEffect atlas | `textures/mob_effect/<id>.png`；18×18 | 官方 effect 多为18×18 | 单态；6复用设计、4独立 | 是 | 全缺失 | 同契约路径 | 40 | 10 | 需选风格 | 否 |
| 熵蚀缺陷概念 | `DragonPenalty.icon`，目前无数据入口 | GUI sprite；32×32 | `penalties/...` | 单态 | 可不透明 | 未注册/未接线 | 条件：`textures/gui/sprites/penalties/entropy_corroded_core.png` | 4 | 0或1 | 必须确认玩法入口 | 否，若用addon ID |
| 施法条 | `MiscResources.ability_bar` | 完整纹理；196×47 | `casting_bars/{species}/cast_bar.png` | 单框；内部保留进度/图标区 | 是 | 复用 cave | `textures/gui/custom/casting_bars/entropy_ice/cast_bar.png` | 4 | 1 | 需选风格 | 否 |
| 魔力 | `MiscResources.mana_sprites` | 9×9，4文件 | `mana_icons/{species}/` | full/reserved/recovery/empty | 是 | 复用 cave | `textures/gui/custom/mana_icons/entropy_ice/*.png` | 16 | 4 | 需选风格 | 否 |
| 成长点 | `growth_crystal` | 8×16，2文件 | `stage/{species}/point_*` | empty/full | 是 | 复用 cave | `textures/gui/custom/stage/entropy_ice/point_{main,hover}.png` | 8 | 2 | 需选风格 | 否 |
| 成长箭头 | `growth_left_arrow/right_arrow` | 12×16，4文件 | `stage/{species}/*arrow*` | 左/右×main/hover | 是 | 复用 cave | `textures/gui/custom/stage/entropy_ice/*arrow*.png` | 16 | 4 | 需选风格 | 否 |
| 阶段图标 | `stage_resources` data map | 20×20，8文件 | `stage/{species}/*stage*` | 4阶段×main/hover | 是 | 复用 cave | `textures/gui/custom/stage/entropy_ice/*stage*.png` | 32 | 8 | 需选风格 | 否 |
| 祭坛/物种 Banner | `MiscResources.altar_banner` | 49×294 | `altar/{species}/altar_icon.png` | 上彩色hover/下灰阶normal | 可不透明 | 复用 cave | `textures/gui/custom/altar/entropy_ice/altar_icon.png` | 4 | 1 | 需选风格 | 否 |
| 食物图集 | `food_sprites` | 256×256固定格位 | `food_icons/<species>_food_icons.png` | 固定格位 | 是 | 复用 cave | `textures/gui/custom/food_icons/entropy_ice_food_icons.png` | 4 | 1 | 可选但建议 | 否 |
| 食物 tooltip | `food_tooltip.font` + glyph | 27×18 + font JSON | 全局 extended 图/字体 | nutrition/saturation | 是 | cave字形 | `textures/icons/food_tooltip_icons.png` + `font/food_tooltip_icon_font.json` | 4 | 1 | 可选但建议 | 否 |
| 龙魂 | `CustomSoulIconLoader` | 16×16 + loader/model JSON | 三龙各自 loader/model/texture | 物种fallback | 是 | 完全缺失 | `textures/item/entropy_ice_dragon_soul.png` 等三层 | 4 | 1 | 需选风格 | 否 |
| 主/副色 | `primary_color` / `secondary_color` | JSON色值 | cave/forest/sea各一组 | 2 token | 不适用 | cave红色 | 推荐 `#43D8F4` / `#3F2970` | 4组 | 0 | 需确认 | 否 |
| 熵/熵冰 HUD | addon HUD renderer | 27×9×2 | 非DS物种入口 | full/half/empty | 是 | 已完成 | 保持原路径 | 0 | 2 | 已锁定 | 否 |
| 身体五向图 | `body_icons` data map | 官方约32×104 spritesheet×5 | 绑定 `DragonBody` | 5方向 | 是 | cave body共享 | 默认不生产 | 0 | 0 | 仅新body时确认 | 是 |
| 龙魂进度条 | DS全局 renderer | 66×40 | `dragonsurvival:textures/gui/dragon_soul_bar.png` | 全局底/填充层 | 是 | 上游全局 | 不覆盖 | 0 | 0 | 不需要 | 是 |
| 通用界面/按钮 | DS全局 screens | 上游全局路径 | 所有龙共享 | 多种 | 混合 | 上游提供 | 不覆盖 | 0 | 0 | 不需要 | 是 |
| 成长 bar 8×68 | 未找到2.0.51有效消费端 | 不计契约 | 新版资源中存在 | empty/full | 是 | 未引用 | 不生产 | 0 | 0 | 如发现消费者再审计 | 可能 |

## 11. 数量口径

为避免“家族数、状态数、文件数”混淆，采用以下固定口径：

### 11.1 资源家族

- manifest 家族条目：45 个，包括 23 能力、10 可见效果、9 个物种级 UI 家族、2 个已完成 HUD 家族、1 个条件缺陷家族。
- 未来需要生产且当前确定接入的基础家族：42 个；这里不含两张已完成 HUD，也不含尚未接线的条件缺陷。

### 11.2 展开后的正式 PNG

- 能力：94
- 可见 MobEffect：10
- 物种级 PNG：施法条1 + Banner1 + 魔力4 + 成长点2 + 箭头4 + 阶段8 + 食物图集1 + tooltip图1 + soul1 = 23
- 已完成并保留的 HUD：2
- 完整正式专属 UI 图像库存：`94 + 10 + 23 + 2 = 129` 张 PNG
- 其中正式接入时需从候选定稿并新增到正式路径：127 张 PNG；另有 2 张 HUD 已完成且不改。
- 条件缺陷获准接线后再加 1 张，届时为 130 张 PNG。

### 11.3 四套候选与 Contact Sheet（已完成）

- 每套全量候选为 128 张：94 张能力 + 10 张可见效果 + 23 张物种级/杂项 UI + 1 张条件缺陷候选。
- A/B/C/D 四套均已生成：`128 × 4 = 512` 张独立候选 PNG。
- 43 张全量 contact sheet 已生成：23 能力 + 10 效果 + 9 物种级家族 + 1 条件缺陷。
- 第一阶段的每套 38 张、共 152 张代表样张及 12 张联系表已归档至 `art/ui-review/archive/phase1_initial_review_a87bcae_2026-08-25/`，仅作历史对照，不计入当前 512 张候选与 43 张联系表。

### 11.4 正式接入时的文件变更

在选择单一或混合风格后，预计：

- 新增 127 张 PNG；
- 新增 3 个 JSON：soul loader、soul item model、自定义 food tooltip font；
- 修改 23 个现有 ability JSON 的 `texture_entries`；
- 修改 1 个 species JSON 的 `misc_resources` 与颜色引用；
- 修改 1 个 `stage_resources` data map；
- 预计正式接入 diff 涉及 `127 + 3 + 25 = 155` 个文件路径。

两张现有 HUD 不进入接入 diff。若用户不选择专属 food/tooltip，相关数量可减少 2 PNG、1 JSON；若批准熵蚀缺陷入口，则增加缺陷 PNG、DragonPenalty 数据及标签变更。

## 12. 本轮全量候选交付范围

每个风格 A/B/C/D 均包含：

1. 23 个能力的 0 级与全部已学习等级态：94 张；
2. 10 个静态确定会显示的 Buff/Debuff：10 张；
3. 施法条、Banner、魔力四态、成长点两态、左右箭头四态、阶段八态、食物图集、tooltip 图与 Dragon Soul：23 张；
4. `entropy_corroded_core` 未接线条件缺陷候选：1 张。

合计每风格 128 张、四风格 512 张；43 张联系表覆盖全部 43 个审阅家族。候选全部位于 `art/ui-review`，不会被游戏加载。

第一阶段每风格 38 张、共 152 张代表样张及其 12 张联系表已经归档至 `art/ui-review/archive/phase1_initial_review_a87bcae_2026-08-25/`。归档只用于回看第一阶段判断，不与本轮全量候选混用，也不计入当前数量。

## 13. 后续正式接入门槛

全量候选与联系表已经完成，不再需要按原计划补齐生成批次。进入正式目录前必须依次满足：

1. 用户确认采用单一风格，或提供逐家族/逐资产的明确混用映射；没有映射时不得自行混搭。
2. 冻结最终文件清单、调色与结构方向；单独确认食物/tooltip 是否专属化，以及 `entropy_corroded_core` 是否新增 addon-owned `DragonPenalty` 玩法入口。
3. 将审阅命名映射到第 10 节的 production path，并复核 23 个 ability JSON 的 0 级与全部已学习等级条目；正式文件名不得携带 A/B/C/D 审阅后缀。
4. 正式接入包须完整包含选定 PNG，以及需要的 soul loader、soul item model、food tooltip font、species `misc_resources`、颜色和 `stage_resources` 映射；禁止覆盖 Dragon Survival 共享资源。
5. 接入前再次执行与 schema 2 等价或更严格的静态门禁：精确数量与尺寸、RGBA8、零半透明像素、风格内/跨风格重复哈希、0 级灰阶与结构缩减、71 组相邻等级差分、状态锚点、施法条中央透明窗和底部进度槽、Banner 两态、食物图集 14 个固定格与四组真实完整/半格减形、身份资产金色 6%–14%。
6. 只有在用户明确授权正式接入后，才允许修改 `src/main/resources` 与 JSON/data 引用；在此之前四套候选继续保持为审阅资产。
7. 正式接入完成后由用户在 IntelliJ IDEA 中验证资源重载日志、23 个能力的等级映射、10 个效果图标、施法条透明窗与填充、魔力/成长/阶段、Banner 两态、食物字形和 Dragon Soul 三层链路；若引入公共端或数据入口改动，再增加专用服务器验证。

## 14. 明确排除的资源

- 实体、皮肤零件、默认龙皮/发光皮肤、方块、物品普通纹理、盔甲、粒子、音效、绘画：不属于本轮 UI 候选与后续接入契约。
- Dragon Survival 全局背景、通用按钮、配置页、皮肤编辑器、Emote UI、全局 soul progress bar：没有物种级入口，覆盖会影响所有龙。
- 洞穴 body 的共享身体方向图：除非未来新增 addon-owned `DragonBody`，否则不能安全专属化。
- 网络包、数据附件、MobEffect 行为、技能数值、Java 渲染逻辑：本轮未获授权修改。

## 15. 已发现的代码/文档偏差

以下只记录，不在本轮修复：

- 熵冰核心公式实际为 `12 + 当前能力等级`，与“初始临界值12”的文案存在偏差。
- 回魂 JSON 为单级，文档写“4/4”。
- 回魂实际计时器为 10 分钟，文档写 5 分钟。
- 未发现魔法抗性缩短负面状态持续时间的实现。
- 化身激活时再次施放会被拒绝，和文档“再次施法终止”不一致。
- 熵序冰弹固定使用 12 阈值，不随熵冰核心升级。
- 熵蚀冰核没有 DragonPenalty UI 入口。
- 10 个会显示的自定义 MobEffect 当前全部缺图标。

## 16. 静态验收边界

本轮只执行：Git 只读状态/差异检查、三个 Minecraft skill 的 inventory、JSON/路径静态搜索、候选生成与联系表整理，以及 schema 2 对 PNG 签名、精确尺寸、RGBA8、透明度、受控色板、重复哈希、等级差分和各家族功能锚点的静态检查。

本轮不运行 Gradle、`gradlew`、Java、构建、测试、数据生成或 Minecraft；不安装依赖；不使用改变 Git 状态的命令；不修改任何正式游戏资源或玩法逻辑。

## 17. 本轮全量候选实际验收结果

- 基线审计证据保持不变：NeoForge/项目版本为 Minecraft 1.21.1、NeoForge 21.1.218、Java 21；Dragon Survival 精确构件为 2.0.51；datapack 为 `pack_format` 48、3 个 namespace、52 个 JSON、5 个 mcfunction。
- 第一阶段每风格 38 张、共 152 张代表样张及 12 张联系表已完整归档至 `art/ui-review/archive/phase1_initial_review_a87bcae_2026-08-25/`，没有混入当前交付计数。
- A/B/C/D 四个风格目录各 128 张 PNG，合计 512 张：每风格 94 张能力、10 张可见效果、23 张物种级/杂项 UI 与 1 张条件缺陷候选；43 张全量联系表已经生成。
- `validation-report.json` 采用 schema 2，期望数与实际数均为 512，最终 `passed: true`，错误 0、警告 0。
- 四个风格各有 71 组相邻等级差分，全部通过；0 级灰阶与结构缩减、序列帧唯一性、状态锚点、成长点/箭头配对、施法条功能区和 Banner 两态均通过。
- 四个风格的 `partial_alpha_pixels` 均为 0；风格内 `duplicate_hash_groups` 均为 0，跨风格重复组也为 0。
- 四套 256×256 食物图集的顶行 14 个 9×9 固定格均非空，x=0..125/y=0..8 之外不透明像素均为 0；四组完整/半格的不透明像素计数均满足完整格严格大于半格。联系表同时保留 1:1 全图和顶行 ×4 最近邻放大预览。
- 身份资产金色占比实测如下；全部满足 6%–14% 硬门槛，多数位于 8%–12% 目标带，边缘值仍在允许区间：

| 风格 | 施法条 | Banner 上态 | Dragon Soul | Ancient hover 阶段 |
|---|---:|---:|---:|---:|
| A Official | 12.74% | 9.17% | 9.52% | 12.57% |
| B Crystal | 12.11% | 10.44% | 13.04% | 8.81% |
| C Temporal | 10.63% | 6.12% | 9.68% | 7.84% |
| D Heraldic | 11.11% | 9.95% | 7.35% | 7.91% |

- 施法条中央透明窗与底部进度槽通过 schema 2 锚点检查，能够保留 Dragon Survival 的中央图标/施法区域与从左向右的 fill 消费端。
- 用户对 `doc/熵冰龙-种族介绍.md` 的既有修改保持原样，没有被覆盖；本轮未使用任何改变 Git 状态的命令。
- 未运行 Gradle、`gradlew`、Java、构建、测试、数据生成或 Minecraft；未修改 `src/main/java`、`src/main/resources`、Gradle、IDE、build、run 或正式游戏资源。四套全量候选仍未接入正式路径。
