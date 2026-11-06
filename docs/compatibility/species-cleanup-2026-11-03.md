# 切换物种状态清理与画作放置修订

## 行为

- 普通画作的随机放置候选不再包含 `entropy_ice_dragon:two_dragons`。保留画作定义与贴图，已有存档中的画不会因资源删除而失效；原版与其他模组的候选不受影响。
- 从熵冰龙切换成人类或其他龙时，在 Dragon Survival 替换物种前取消正在进行的施法，清除熵冰龙自己的状态。
- 清理包括 30 种专属效果、熵值、熵冰层数、低熵结晶进度、核心侵蚀、食物余味与预存魔力、施法与回魂计时、逆鳞快照、化身累积伤害、时线状态、风暴与领域控制状态及同步附件。
- 逆鳞、化身、时线先取消内部状态，再移除效果，避免物种切换触发回溯、延迟伤害或替死流程；风暴按取消处理，不发射结束齐射。
- 登录、重生、换维度和非熵冰龙的服务端 tick 会处理旧存档残留。普通的熵冰龙登录、换维度继续使用原有恢复逻辑。
- 保留其他来源施加的时停、时缓、时间加速、放逐和熵乱，以及原版药水效果和 Dragon Survival 已学习的技能等级。已经发出的独立弹射物不在本次清理范围内。

## 修改文件

| 文件（相对项目根目录） | 修改 |
| --- | --- |
| `src/main/resources/data/minecraft/tags/painting_variant/placeable.json` | 移除本模组画作条目，保持合并式 tag |
| `src/main/java/by/sapphirus/entropy_ice_dragon/mixin/DragonSpeciesChangeMixin.java` | 服务端真实玩家物种切换入口 |
| `src/main/resources/entropy_ice_dragon.mixins.json` | 注册公共 Mixin |
| `src/main/java/by/sapphirus/entropy_ice_dragon/service/EntropySpeciesCleanupService.java` | 取消施法、专属状态清理及旧状态识别 |
| `src/main/java/by/sapphirus/entropy_ice_dragon/event/AttachmentLifecycleEvent.java` | 登录、克隆、换维度与 tick 恢复入口 |
| `src/main/java/by/sapphirus/entropy_ice_dragon/service/EntropyReverseScaleService.java` | 无回溯的状态丢弃入口 |
| `src/main/java/by/sapphirus/entropy_ice_dragon/service/EntropyIceAvatarService.java` | 无延迟伤害结算的状态丢弃入口 |
| `src/main/java/by/sapphirus/entropy_ice_dragon/service/EntropyIceTimelineService.java` | 无替死流程的状态丢弃入口 |
| `README.md` | 本记录链接 |

用户已有的 `EternalsEvent.java` 删除保持原样，不属于本次修改。

## 静态依据与验证边界

精确核对 Dragon Survival 2.0.51 与 2.0.72 JAR：两版的物种变更与变回人类均经过三参数 `DragonStateHandler.setSpecies(Player, Holder, boolean)`；变回人类不刷新技能数据，附属模组自己的附件也不会随物种自动清空。新增 Mixin 限定服务端真实玩家 handler，排除预览用 handler。

两版均提供 `MagicData.stopCasting(Player, DragonAbilityInstance, false)`：取消服务端施法而不执行技能 release。随后向本人发送停施法与停止技能动画包，向追踪者发送停止循环声音与技能动画包。客户端普通停止仍可能播放一次技能结束音，但不会因此执行服务端技能释放。

DS 管理的被动属性由物种技能刷新及后续实体 tick 自动清理：变回人类后来源不再是龙；切到其他龙后，当前物种技能表不再包含旧技能。两版均会删除对应的持续修饰符及客户端镜像，因此本次不清空共享的 DS 属性存储，也不重置玩家属性基础值。

已进行源码与依赖接口审阅；未运行 Gradle、编译、测试或游戏。

## IntelliJ IDEA / 整合包验收

1. 在 IDEA 构建，确认 Mixin 应用成功；分别使用项目编译基线与实际 Dragon Survival 2.0.72 整合包检查下面的流程。
2. 给熵冰龙积累熵、熵冰、结晶进度和食物状态，分别切换成人类、其他龙；确认专属效果及 HUD 消失，切回熵冰龙时旧资源和计时不恢复。
3. 在逆鳞已存档、化身已累计伤害、时线存在、风暴或领域持续、技能正在蓄力等情况下分别切换；确认没有回溯、延迟伤害、替死或风暴齐射，持续声音和技能动作停止。
4. 用仍带旧专属状态的人类／其他龙存档登录，检查自动清理；再检查死亡重生和跨维度不会恢复旧状态。保持熵冰龙时，其原有生命周期逻辑应正常工作。
5. 身上同时有原版药水和另一位玩家施加的时停／放逐时切换，确认这些外部状态仍按原有规则结束；其他龙正常施法不应被清理逻辑打断。
6. 检查魔力上限、魔力恢复、移速和攻速没有保留熵冰龙的被动加成；切换后持续观察，确认没有重复清理或同步造成卡顿。
7. 在可容纳 2×2 画的墙上反复放画：普通候选中没有本模组画作，原版画仍可放置；旧存档中已放的本模组画仍能正常读取。
