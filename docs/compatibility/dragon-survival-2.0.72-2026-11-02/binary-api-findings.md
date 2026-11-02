# Dragon Survival 2.0.51 → 2.0.72 静态 API 差异

本报告检查已有 JAR/class 文件和 Java/JSON 源码，未执行 Java、Gradle、构建、测试、Minecraft 或资源重载。`binary-api-audit.json` 中的成员引用来自修改前已有的 addon 编译产物，不能作为本次修改已编译或已运行的证明。

## 检查依据

| 工件 | SHA-256 |
| --- | --- |
| Gradle 缓存中的 CurseMaven 文件 7296733，Dragon Survival 2.0.51 | `b16904b6f5cc4acdd6bc96fedf9fa3a1c88575c67305d7cf6898c322676305fd` |
| 官方文件 9398330，`DragonSurvival-1.21.1-v2.0.72-01.11.2026-all.jar` | `444090a31d9633b6784268fb2ad4719ab18aa30e8f619e8982c45f7ec15a5b37` |

复核脚本：`inspect_ds_binary_compatibility.py`。它调用项目已有的 Python 标准库 classfile 读取器，不加载 Java 类。详细路径、描述符、调用者、访问标志和注入位置计数见 `binary-api-audit.json`。

## 确认的链接差异

检查 70 项 Dragon Survival 成员引用，包括 addon 子类继承的 `DragonEntity.playerId`、`mainAnimationController`。其中有以下 6 项差异。

| 成员 | 2.0.51 | 2.0.72 | addon 使用处 |
| --- | --- | --- | --- |
| `DragonSkinsScreen.handler` | `public final` 实例字段，标志 `0x11` | `public static final`，标志 `0x19`；类型不变 | `DragonBodyIconMixin` |
| `ManaHandler.getCurrentMana(Player)` | 存在，返回 `float` | 删除 | `EntropyFoodTooltipEvent` |
| `SyncMana` 构造器 | `(float)` | `(float, boolean fullSync)` | `DragonAbilityCastingMixin`、`EntropyFoodService` |
| `MovementData.headYawLastFrame` | `double` 实例字段 | 删除；对应 `headYawLastTick` | `TemporalDragonProjectionRenderer` |
| `MovementData.headPitchLastFrame` | `double` 实例字段 | 删除；对应 `headPitchLastTick` | 同上 |
| `MovementData.bodyYawLastFrame` | `double` 实例字段 | 删除；对应 `bodyYawLastTick` | 同上 |

其余检查到的引用未发现描述符或访问标志变化。特别是 `DragonRenderer.BONE_POSITIONS`、`DragonSurvivalClient.DRAGON_MODEL`、`DragonRenderer` 构造器，以及投影使用的 `DragonEntity` 状态字段仍匹配。

### 魔力 API 的语义

- `MagicData.getCurrentMana(): float` 两版均存在。旧 `ManaHandler.getCurrentMana(Player)` 返回当前魔力与最大魔力的较小值。
- 新版增加 `MagicData.getAvailableMana()`、`getReservedMana()` 和 `ManaHandler.getRawMaxMana(Player)`；新版最大魔力与可用魔力需要考虑 reserved mana。食物补充量预览不能简单混用新版可用上限与原始当前量。
- 新 `SyncMana(amount, true)` 客户端处理走 `setCurrentMana(Player, amount)`，`false` 走 `adjustMana(Player, amount)`。发送完整余额必须用 `true`。
- 新版 `MagicData.setCurrentMana(float)` 变为 `setCurrentMana(Player, float)`。当前检查的 addon 直接引用中没有旧 setter，但这是后续修改必须注意的接口差异。
- `TargetingMode.isEntityRelevant` 新版描述符为 `(ServerPlayer, Entity, boolean): boolean`；项目现有兼容层已支持这个签名与旧的无 boolean 形式。

## Mixin 结构检查

8 个以 Dragon Survival 为目标的 Mixin 共 18 处注入，其目标方法描述符在两版中均存在。相关调用位置数量也相同：

| 目标 | 注入调用位置 | 两版数量 |
| --- | --- | --- |
| `DragonAbilityInstance.tickActions(Player)` | `ManaHandler.consumeMana(Player,float)` | 2；现有包装选择 ordinal 0 |
| 同上 | `Activation.getCooldown(int)` | 1 |
| `DragonAbilityInstance.hasEnoughMana(Player)` | `Activation.getInitialManaCost(int)` | 1 |
| `DragonAbilityInstance.release(Player)` | `Activation.getCooldown(int)` | 1 |
| `MagicData.beginCasting(Player)` | `Activation.getCastTime(int)` | 1 |
| `FOVHandler.onFovEvent(ComputeFovModifierEvent)` | `DragonAbilityInstance.getCurrentTick()` | 2，满足 `require = 2` |
| 同上 | `Activation.getCastTime(int)` | 1 |
| `MagicHUD.render(GuiGraphics,DeltaTracker)` | `Activation.getCastTime(int)` / `MiscResources.manaSprites()` | 各 1 |

`MagicData.attemptCast(Player,int)`、`DragonAbilityInstance.setActive(Player,boolean)`、`release(Player)` 及 `DragonBodyButton` 的长构造器描述符保留。两个 shadow 字段也保留原类型与访问标志：`currentTick:int` 为 `0x2`，`icon:ResourceLocation` 为 `0x12`。

这些结果证明目标结构仍可定位，不证明 Mixin 实际应用、局部变量捕获、运行时行为或与其他模组的注入顺序已经通过验证。

## 资源 Codec 检查

当前资源包括 23 个技能、1 个物种和 5 个 Dragon Survival data-map 文件。技能使用 `passive` / `channeled` / `simple` 激活、`self` / `dragon_breath` 目标，以及 `potion` / `breath_particles` / `run_function` / `modifier` / `spin` / `flight` 效果。

比较两版共有的 207 个含 `fieldOf` / `optionalFieldOf` 调用的 Codec 类，10 类字段声明有差异。当前资源涉及的主要变化为：

- `MiscResources` 新增可选 `custom_growth_info`，现有物种资源不必补字段。
- `AbilityTargeting.EntityTargeting` 新增可选 `is_harmful`，默认 `false`，位置是 `target_selection.applied_effects` 内。字节码确认：旧版在友军/敌人判断后直接按目标模式处理中立实体；新版只有 `is_harmful=true` 且中立目标为玩家时才新增 `canAttackPlayer` 分支。当前放逐吐息缺省 `false` 保留旧版 `all_except_self` 行为，因此本次兼容修复不应仅因效果为负面就改为 `true`。显式启用该字段属于另一次 PvP 行为调整。
- `DragonAbilityHolder` 的旧 `abilities` / `is_removal` 结构改为 `pairs`；未在当前 addon 数据中发现使用该结构。皮肤文件中的 `applicable_species` 属于另一种资源，不应因为字段同名而改动。

当前技能、物种、饮食、体型图标、阶段资源、信标和末地平台所用的已检查 Codec 未发现新增必填字段。该检查仅比较字段声明和可选性，不执行 Codec 解码，不保证数值约束、注册表内容或运行行为等价。

## IntelliJ IDEA 中仍需验证

按项目规则，由用户在 IntelliJ IDEA 中完成编译和游戏运行。优先覆盖新版皮肤界面体型图标、食物魔力提示与实际补充、储存魔力抵扣/同步、化身和时间线投影的姿态恢复、施法加速/FOV/HUD、冷却同步，以及放逐吐息的队伍/PvP目标筛选。还需要真实资源重载与客户端/服务端联机验证。
