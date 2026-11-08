# 中英文语言覆盖审查（2026-11-08）

审查基线：提交 `1726790`。本文件记录审查时发现的问题，不代表游戏验证通过；后续若补齐翻译，应以最终差异及语言文件为准。

**修订状态（2026-11-08）：下列缺失项与命令硬编码已补齐。当前两种语言各 495 个键；本页保留 475 键时的历史发现，当前结果见 [双语修订记录](completion.md)。**

## 结论

本项目使用同一套注册表 ID，由 `assets/entropy_ice_dragon/lang/zh_cn.json` 和 `en_us.json` 提供不同语言显示，不需要为中英文分别注册物品或技能。

两份语言文件各有 **475 个键**，键集合完全一致、无重复键、格式占位符顺序一致，英文文件没有中文字面值。但是“两个文件一样多”不能证明完整：审查发现两类实体名、两项属性名和若干死亡消息分支在两边都缺失；`/entropy` 命令还使用硬编码中文。

## 覆盖范围

| 内容 | 数量 | 静态结果 |
| --- | ---: | --- |
| 注册物品名称 | 27 | 两种语言均覆盖；包括保留的开发/兼容物品 |
| 食物、食材和种子描述 | 23 | 与 `SpecialFoodItem`、食材提示调用对应，两种语言均覆盖 |
| 方块名称 | 1 | 霜莓植株两种语言均覆盖 |
| 状态效果名称 | 35 | 两种语言均覆盖；并非所有状态效果都有独立说明 UI |
| 龙种名称、祭坛说明、旗帜说明 | 1 套 | 实际使用 `.altar.desc`、`.banner.desc`，均覆盖；不应把未使用的通用 `.desc` 误报为缺失 |
| 技能名称与说明 | 23 套 | 两种语言均有条目；内容准确性需要另行核对，不能由键覆盖证明 |
| 专属缺陷名称与说明 | 1 套 | 熵蚀冰核两种语言均覆盖 |
| 皮肤组件 | 258 个 JSON | 240 个旧组件文件对应 239 个唯一组件键，另有 18 个新组件；名称均有两种语言条目 |
| 声音字幕 | 19 | `sounds.json` 中全部字幕引用均有两种语言条目 |
| 实体名称 | 8 | 已覆盖 6 个，缺少 2 个 |
| 自定义属性名称 | 2 | 两个都缺少语言键 |
| 自定义伤害类型 | 8 | 基础死亡消息全有；缺少 2 个 `.player` 和 8 个 `.item` 分支 |
| 食物动态提示 | 13 个键 | 调用使用的后缀均有两种语言条目 |
| HUD 动态阶段/趋势 | 3 阶段、3 趋势 | `low/medium/high`、`rising/falling/steady` 均覆盖 |

`skin_part.dragonsurvival.entropy_ice_dragon.none` 在两种语言下有意为空，用于空组件标签，不作为缺失。

## 确认缺失的名称

两份语言文件均缺少：

```text
entity.entropy_ice_dragon.entropy_area_dragon_projection
entity.entropy_ice_dragon.entropy_living_projection
attributes.entropy_ice_dragon.entropy_ice_core
attributes.entropy_ice_dragon.entropy_to_order
```

证据：`EIDEntities.java` 注册两种虚影实体；`EIDAttributes.java:26,33` 将两个 `attributes.*` 字符串明确传给 `RangedAttribute` 作为显示描述 ID。这些不是上游 Minecraft 或 Dragon Survival 提供的条目。

## 命令硬编码中文

`src/main/java/by/sapphirus/entropy_ice_dragon/command/EntropyCommand.java` 中四类输出直接使用 `Component.literal`：

- 第 25 行：目标不是熵冰龙时的错误。
- 第 107 行起：查询熵值、临界值。
- 第 120 行：查询熵冰层数。
- 第 137 行起：修改熵值后的结果。

因此即使客户端切换为英语，这些命令反馈仍会显示中文。命令名 `/entropy` 及其 `get/set/add/stacks` 参数是语法 ID，不需要本地化。

## 死亡消息分支

缺少的 `.player`：

```text
death.attack.entropy_ice_dragon:entropy_ice_avatar.player
death.attack.entropy_ice_dragon:entropy_order_missile.player
```

八个伤害类型的 `message_id` 对应 `.item` 均缺少：

```text
entropy_ice_dragon.entropy_chaos
entropy_ice_dragon.entropy_ice_area
entropy_ice_dragon:entropy_ice_avatar
entropy_ice_dragon.entropy_ice_storm
entropy_ice_dragon.entropy_ice_storm_chaos
entropy_ice_dragon.entropy_icicle_condensation_chaos
entropy_ice_dragon.entropy_icicle_condensation_normal
entropy_ice_dragon:entropy_order_missile
```

完整语言键为 `death.attack.<message_id>.item`。头像与冰弹的冒号形式是当前数据中的实际 `message_id`，审查没有改动这些兼容性 ID。

已读取实际 NeoForge `21.1.250` 客户端 JAR 中 `DamageSource.getLocalizedDeathMessage`：无直接/来源实体但存在击杀归属时使用 `.player`；来源生物主手持有自定义名称物品时使用 `.item`，该路径直接创建翻译组件，不先检查该键是否存在。化身结算在 `EntropyIceAvatarService` 中创建无来源实体的伤害，因此 `.player` 存在实际触发条件。各技能标准路径的可达性不同，例如化身本身通常不走 `.item`，不能把所有缺键都说成每次施法必然触发。

## 检查方式与边界

执行了只读源码/资源搜索、JSON 解析、重复键/占位符对比、注册项与引用交叉核对，以及局部依赖字节码读取。未运行 Java、Gradle、测试或 Minecraft，没有切换游戏语言验收。

纹理、模型、粒子、配方等底层资源并不天然需要自己的显示名称。检查应针对实际会进入界面的注册项、翻译组件及说明调用，而非要求每张 PNG 都有语言键。静态覆盖也不能证明长文本布局、字体字形和第三方模组额外提示在游戏中表现正确；这些需要 IDEA 启动后分别在中文与英文界面验收。
