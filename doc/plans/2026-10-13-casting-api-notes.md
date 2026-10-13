# 阶段二：施法与魔力 API 核对记录

日期：2026-10-13。范围：归序回响／解序脉冲的一次性快速施法、下一次大技能使用预存魔力，以及食物效果预览。

本文记录已完成的只读研究，不表示功能已经实现或通过运行验收。研究没有运行 Java、javap、Gradle、测试或 Minecraft；使用 Python 标准库只读解析实际依赖 JAR 的 classfile，并读取项目源码及 NeoForge sources.jar。本文没有复制依赖实现体。

## 1. 依赖证据

- 声明坐标：`curse.maven:dragons-survival-420799:7296733`。
- 实际文件：`C:/Users/Administrator/.gradle/caches/modules-2/files-2.1/curse.maven/dragons-survival-420799/7296733/996ecb9bfaed07eca7d8ac8cc74a98a1fcd5cdef/dragons-survival-420799-7296733.jar`。
- JAR 内 `META-INF/neoforge.mods.toml`：Dragon Survival **2.0.51**。
- SHA256：`b16904b6f5cc4acdd6bc96fedf9fa3a1c88575c67305d7cf6898c322676305fd`。
- 当前项目：Minecraft 1.21.1、NeoForge 21.1.218、Java 21。

下文偏移量均为该 JAR 内对应方法的字节码偏移，不是源文件行号。升级 Dragon Survival 后必须重新确认；这些实现细节不是上游承诺的稳定扩展 API。

## 2. 已确认的调用链与描述符

下表中 `Player`、`ServerPlayer` 分别指 `net.minecraft.world.entity.player.Player`、`net.minecraft.server.level.ServerPlayer`。Dragon Survival 类名均以 `by.dragonsurvivalteam.dragonsurvival.` 为前缀。

| 所有者与方法 | 描述符 | 已确认用途 |
| --- | --- | --- |
| `registry.attachments.MagicData.attemptCast` | `(Lnet/minecraft/world/entity/player/Player;I)Z` | 统一施法入口；客户端和服务端都会调用 |
| `MagicData.checkCast`，private | `(Lnet/minecraft/world/entity/player/Player;Lby/dragonsurvivalteam/dragonsurvival/registry/dragon/ability/DragonAbilityInstance;)Z` | 禁用状态、魔力和可施法状态检查 |
| `MagicData.beginCasting`，private | `(Lnet/minecraft/world/entity/player/Player;)V` | 设置施法状态、客户端剩余时间并激活选中实例 |
| `registry.dragon.ability.DragonAbilityInstance.tickActions`，private | `(Lnet/minecraft/world/entity/player/Player;)V` | 充能、初始扣费、持续扣费和动作执行 |
| `DragonAbilityInstance.setActive` | `(Lnet/minecraft/world/entity/player/Player;Z)V` | 激活／停止；false 时清零 `currentTick` |
| `DragonAbilityInstance.release` | `(Lnet/minecraft/world/entity/player/Player;)V` | 清零 `currentTick` 并设置冷却 |
| `DragonAbilityInstance.isApplyingEffects` | `()Z` | 活跃、可施法且 `currentTick >= castTime` |
| `DragonAbilityInstance.hasEnoughMana` | `(Lnet/minecraft/world/entity/player/Player;)Z` | 初始魔力费用检查 |
| `registry.dragon.ability.activation.Activation.getCastTime` | `(I)I` | 按技能等级计算施法时间 |
| `Activation.getInitialManaCost` | `(I)F` | 按技能等级计算初始费用 |
| `common.codecs.ability.ActionContainer.tick` | `(Lnet/minecraft/server/level/ServerPlayer;Lby/dragonsurvivalteam/dragonsurvival/registry/dragon/ability/DragonAbilityInstance;I)V` | 根据相对施法时间与 trigger_rate 执行动作 |
| `common.handlers.magic.ManaHandler.consumeMana` | `(Lnet/minecraft/world/entity/player/Player;F)V` | 扣除正常魔力，保留经验换魔力等原生规则 |
| `ManaHandler.hasEnoughMana` | `(Lnet/minecraft/world/entity/player/Player;F)Z` | 检查正常魔力及可转换经验，处理免费施法 |
| `ManaHandler.replenishMana` | `(Lnet/minecraft/world/entity/player/Player;F)V` | 回复并限制到当前魔力上限 |
| `ManaHandler.getCurrentMana` / `getMaxMana` / `getReservedMana` | `(Lnet/minecraft/world/entity/player/Player;)F` | 当前可用魔力／上限／持续技能占用 |

`DragonAbilityInstance.currentTick` 是 private int；`isActive` 是 private boolean。`MagicData.castTimer`、`tickTimer` 是 private int。

### 2.1 施法时间不只有一个读取点

| 方法 | `Activation.getCastTime(I)I` 调用偏移 | 影响 |
| --- | --- | --- |
| `DragonAbilityInstance.tickActions(Player)` | 11 | 真正何时扣初始费用与起效 |
| `DragonAbilityInstance.isApplyingEffects()` | 29 | 冷却 Mixin、停止施法、持续技能占用判断 |
| `MagicData.beginCasting(Player)` | 31 | 写入 HUD 剩余施法时间 `castTimer` |
| `ActionContainer.tick(ServerPlayer, DragonAbilityInstance, int)` | 12 | 用 `currentTick - castTime` 判断动作触发间隔 |
| `client.gui.hud.MagicHUD.render(GuiGraphics, DeltaTracker)` | 1402 | HUD 施法时长计算 |
| `client.handlers.magic.FOVHandler.onFovEvent(ComputeFovModifierEvent)` | 40 | 施法视野变化 |

技能说明 `DragonAbility.getInfo(Player, DragonAbilityInstance)` 也读取 castTime。`Activation` 只接收等级，没有 Player 参数，并属于共享能力定义，不适合直接在该 getter 中猜测“当前玩家”。

### 2.2 `tickActions` 的重要时序

1. 读取原始 castTime，然后递增 `currentTick`。
2. `currentTick < castTime` 时执行充能阶段；**只有 `currentTick == 1` 才播放充能声音和开始充能动画**。
3. `currentTick == castTime` 时播放起效声音／动画，并调用初始费用扣除。
4. 超过 castTime 后处理持续时间和持续魔力费用。
5. 服务端执行技能动作，简单技能随后进入停止／冷却路径。

因此一次性快速施法应保留至少 **1 tick**。若直接把 castTime 改为 0，递增后的 tick 不会等于 0，会跳过初始费用分支。

项目已有 `mixin/DragonAbilityCooldownMixin.java` 使用 `isApplyingEffects()` 判断是否捕获冷却优惠；不能只改 `tickActions` 中的时间而保持该判断仍读取原始阈值。

## 3. 快速施法的可行方案

以下是基于已核对调用关系的实施建议，尚未做 Mixin 注入或运行验证。

### 3.1 推荐的小范围方案：一次性推进当前实例的 tick

保持原始 `Activation.getCastTime` 不变，在一次已接受的施法中捕获 `originalCastTime`、`effectiveCastTime` 和 `offset = original - effective`，只推进该实例一次。

- `effectiveCastTime` 必须满足 `1 <= effective <= original`；原始无充能技能是否消耗奖励，应由技能白名单明确决定。
- 可以在 `MagicData.beginCasting(Player)` 或 `DragonAbilityInstance.setActive(Player, true)` 捕获本次加速；不要在 getter、提示框或魔力预检查里消费奖励。
- 若 `effective > 1`：第一 tick 保持原样，让原生 `currentTick == 1` 的充能声音和动画执行；第二次进入 `tickActions` HEAD、原生 tick 仍为 1 时，再增加 offset。必须用本次施法的独立标记保证只执行一次。
- 若 `effective == 1`：首次 tickActions 前推进至 `original - 1`，下一次递增正好到原始阈值，进入初始扣费及起效动画。此时跳过充能阶段是快速施法的预期行为。
- 不要在 `setActive(true)` 后无条件立即设置 `currentTick = original - effective`；effective 大于 1 时这会跳过充能首 tick 的声音和动画。
- `setActive(false)`、取消／释放、换种族、退出和克隆时清理自有施法快照；避免下一次施法继承 offset。

这一方案让初始扣费等值判断、`isApplyingEffects`、`ActionContainer` 的相对 tick、原有冷却 Mixin 与持续时间继续使用同一原始时间轴。

它仍有需要验收的边界：充能动作获得的是推进后的虚拟 tick，部分按 trigger_rate 执行的充能动作会相应被跳过；这是缩短充能的直接结果，必须针对允许加速的技能检查是否符合玩法预期。

### 3.2 HUD 与客户端时间

`MagicData.beginCasting(Player)` 的 `Activation.getCastTime(I)I` 表达式可使用 `@ModifyExpressionValue` 设置有效剩余施法时间；handler 能取得当前 Player，并由 `MagicData.getSelectedAbility()` 得到实例。

应让 HUD 与实例捕获同一份加速快照，而不是分别消费奖励。`MagicHUD.render` 另读原始 castTime 作为显示计算依据；只修改 `castTimer` 可能让进度条从已充能状态开始。若产品要求进度从零开始且总时长显示有效时长，需要在仅客户端的 Mixin 中同步处理该读取；FOV 也要观察是否出现跳变。客户端类必须放在 Mixin 配置的 `client` 区域，不能进入专用服务器公共类加载路径。

### 3.3 另一可行方案：统一替换有效 castTime

若不采用虚拟 tick，必须在当前实例保存一份有效 castTime，并统一处理第 2.1 节的核心四个调用点以及客户端展示。只改 `tickActions` 不足以保证动作、冷却和取消施法一致。

不建议每 tick 直接查询可消耗的 buff 来决定 castTime：奖励一旦移除，阈值会在一次施法中变化，可能造成重复扣费、漏扣费或起效阶段回退。

## 4. 预存魔力的最小接入点

### 4.1 施法前检查

在 `DragonAbilityInstance.hasEnoughMana(Player)Z` 中，对唯一的 `Activation.getInitialManaCost(I)F` 调用结果计算预览费用：

`normalCost = max(0, originalInitialCost - eligibleStoredMana)`。

这里不消费预存值、不消费快速施法奖励、不绕过禁用条件与冷却检查。保留 `ManaHandler.hasEnoughMana` 的原生经验换魔力、创造模式和 `DSEffects.SOURCE_OF_MAGIC` 逻辑。

### 4.2 真正扣除

`DragonAbilityInstance.tickActions(Player)V` 内存在两次同描述符调用：

```text
Lby/dragonsurvivalteam/dragonsurvival/common/handlers/magic/ManaHandler;
consumeMana(Lnet/minecraft/world/entity/player/Player;F)V
```

上面两行为排版拆分，Mixin target 实际需要拼成一行。

| ordinal | 字节码偏移 | 语义 |
| --- | --- | --- |
| 0 | 148 | 本次技能的初始费用 |
| 1 | 251 | 后续持续费用 |

可在 **ordinal=0** 使用 MixinExtras `@WrapOperation`；处理函数形参为调用参数 `Player player, float cost` 以及 `Operation<Void> original`，通过 `this` 得到当前 `DragonAbilityInstance`。扣除符合白名单的预存部分后，调用 `original.call(player, remainingCost)`，保留上游正常魔力处理。不要接管 ordinal=1。

预存实际扣除只允许服务端决定；客户端仅做相同规则的预测并接受服务端校正。已有 `DietEvent.java` 使用 `new SyncMana(MagicData.getData(player).getCurrentMana())` 同步正常魔力；`ManaHandler.consumeMana/replenishMana` 本身未发现发送 `SyncMana` 的调用，不能假设它们自动立即同步。

`ManaHandler.getReservedMana` 表示**持续技能占用的魔力上限**，会从 `getMaxMana` 中扣除。它不是本功能的预存槽，不能复用其语义。

### 4.3 客户端预判是必须处理的入口

`ClientCastingHandler.beginCast(Player, InputConstants.Key)V`：

- offset 34：先在客户端调用 `MagicData.attemptCast(Player, slot)`。
- 仅返回 true 时，offset 56 才向服务端发送 `SyncBeginCast`。
- 服务端 `SyncBeginCast` 再调用服务端 `attemptCast`；失败时发送停止消息。

因此，预存状态必须同步给本地客户端，并参与本地初始费用检查。只修改服务端会导致正常魔力不足时按键直接被客户端拒绝，服务端完全收不到施法请求。客户端允许施法不代表最终成功，服务端仍须重新校验。

“大技能”应采用确定的能力 ID 白名单，而不是因某个其他技能费用较大便自动消费奖励。当前资源参考：领域 40 tick／6 魔力、时线 60／8、化身 60／10、冰暴 80／12；这些数值不自动构成分类规则。

## 5. 一次性奖励与取消施法规则

下列是建议的完整消费协议，供阶段二实现采用；它明确区分施法尝试、开始充能和进入初始扣费／起效分支。最终规则若与已定玩法设计不同，应先统一后再编码。

| 情况 | 快速施法奖励 | 预存魔力 |
| --- | --- | --- |
| 提示框、费用预览或失败的 attemptCast | 不消费 | 不消费 |
| 成功开始充能 | 捕获并绑定本次施法；视为暂时占用 | 捕获本次可用额度；尚不实际扣除 |
| 在初始扣费分支之前取消或被打断 | 解除本次占用，保留尚未消费的奖励 | 保留 |
| 进入 ordinal=0 初始扣费／起效分支 | 恰好消费一次 | 恰好扣除用于折抵的额度，其余费用走原生 consumeMana |
| 初始扣费之后取消持续施法 | 不返还 | 不返还 |
| 无效目标或后续效果未命中，但已进入原生初始扣费分支 | 不返还 | 不返还 |

“成功”在此协议中的技术边界是**进入原生初始扣费／起效分支**，不是命中敌人。若要求命中后才消费，需要额外的技能效果回执，不属于本次已找到的最小接入点。

实施约束：

- 捕获值在一次施法中保持固定；客户端与服务端各自的预测／权威实例分别持有快照。
- 奖励应有本次占用标记或等效代际标识。取消旧施法时不能覆盖期间新获得的奖励；停止处理重入也不能返还两次。
- 真正扣除时校验当前服务端可用预存，不允许负值或在读条期间凭空复制额度。
- 默认保留原生免费施法语义：创造模式／SOURCE_OF_MAGIC 不应无故消耗用于替代正常费用的预存额度；快速施法奖励是否对免费施法仍消耗，应按玩法设计明确，不能由 consumeMana 的提前返回偶然决定。
- 死亡、退出和换种族时按奖励的既定持久化规则处理，只清理施法占用和快照；不要把“清理施法快照”误写成无条件返还已消费奖励。
- 原生 `MagicData.stopCasting(Player, DragonAbilityInstance)` 根据 `isApplyingEffects()` 决定是否进入 release／冷却，故有效时间或虚拟 tick 必须先保持该判断一致。

## 6. 食物效果预览

NeoForge 21.1.218 sources.jar 确认的事件为 `net.neoforged.neoforge.event.entity.player.ItemTooltipEvent`：

```java
@SubscribeEvent
public static void onTooltip(ItemTooltipEvent event)
```

可使用 `event.getEntity()`、`getItemStack()`、`getToolTip()`。`getEntity()` 在启动阶段创建物品搜索树时可以为 null，必须先检查；注册为 `Dist.CLIENT`。

- 复用 `DietEvent.java` 的食物效果定义，避免实际食用和预览建立两份数值表。
- 熵预览使用同一 `EntropyAttachmentHandler.clamp` 和阈值规则，展示钳制后的实际变化。
- 普通魔力预览使用已确认的 `ManaHandler.getCurrentMana(Player)F` 和 `getMaxMana(Player)F`；满魔力／部分溢出时显示实际可恢复量，预存部分按新功能同一规则计算。
- `SpecialFoodItem.appendHoverText` 当前没有 Player 参数；需要玩家状态的预览更适合上述事件，避免在公共 Item 类引用 Minecraft 单例。
- 预览不得调用 replenishMana、consumeMana 或修改附件，不得占用一次性施法奖励。

## 7. 为什么现有动作 callback 不足以替代这些接入点

原生 tickActions 在技能动作执行前扣初始费用。仅在 potion／run_function 等技能动作 callback 中返还魔力，不能让“正常魔力不足但预存足够”的施法通过客户端和服务端前置检查，也不能缩短此前充能时间。

现有 callback 可以承担技能起效后的反馈，但完整的一次性快速施法与预存折抵仍需要上面已核对的施法入口／tick／费用接入点。

## 8. 后续 IntelliJ IDEA 验收边界

本次只确认二进制签名、调用顺序和现有源码关系。实施后应由 IntelliJ IDEA 完成编译与启动，并重点确认：

- Mixin target、ordinal 和 require 均匹配，专用服务器不加载客户端类。
- effective=1、effective>1、无奖励三条路径：充能首 tick、起效动画、动作次数和初始费用恰好一次。
- 加速期间的冷却优惠、按 trigger_rate 的动作、持续技能时长仍一致。
- 充能前取消／扣费前取消／扣费后取消，连续按键、切换技能、退出、重生和重新登录没有重复消费或返还。
- 客户端魔力不足但预存足够时能发送施法请求；服务端拒绝时正确停止预测。
- HUD 剩余时间与进度、FOV、正常魔力和预存显示一致，双客户端观察不遗留状态。
- 食物预览在无玩家、满魔力、部分溢出、熵上下限和跨阈值时与实际食用一致。
