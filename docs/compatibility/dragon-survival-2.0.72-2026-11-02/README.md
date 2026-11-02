# Dragon Survival 2.0.72 兼容记录

目标：Minecraft 1.21.1 的 Dragon Survival 2.0.72。保留本项目 2.0.51 编译基线，通过稳定调用或小范围兼容适配支持新版；不修改版本号、依赖配置、安装目录或存档。

## 来源与定位

- [CurseForge 正式文件 9398330](https://www.curseforge.com/minecraft/mc-mods/dragons-survival/files/9398330)，已直接查询官方文件 API，确认为当前 Minecraft 1.21.1 最新正式文件。26.1.2 的 2.1.7-beta 属于其他 Minecraft 版本。
- 下载到 `other/compatibility/dragon-survival-2.0.72-2026-11-02/`，该目录被 Git 忽略，不将第三方模组和源码打包进入附属。
- JAR SHA256：`444090a31d9633b6784268fb2ad4719ab18aa30e8f619e8982c45f7ec15a5b37`，13,748,181 字节；模组元数据为 2.0.72。
- [上游源码固定提交](https://github.com/DragonSurvivalTeam/DragonSurvival/tree/7623d8435bd5dad4a05f9fb55a964a1941f79194)，另存皮肤界面／按钮源文件对照。成员签名和 Mixin 位置以实际发布 JAR 为准。
- 用户日志 `C:/Users/Administrator/Downloads/latest.log` 第951–959行：`IncompatibleClassChangeError: Expected non-static field DragonSkinsScreen.handler`，由附属 `DragonBodyIconMixin` 在打开皮肤界面创建体型按钮时触发。
- 工具网页搜索不可用，改用 Python HTTPS 读取 CurseForge 官方文件 API、官方 CDN 与上游 GitHub。未执行下载内容。

## 与附属有关的 API 变化

| API | 2.0.51 → 2.0.72 | 处理 |
| --- | --- | --- |
| `DragonSkinsScreen.handler` | public final 实例字段 → public static final 字段；新版还会把附属种族的预览回退为洞穴龙 | 体型图标读取当前玩家的实际种族，通过稳定的 `DragonStateProvider` 取得数据，完全移除对界面内部字段的依赖。 |
| `ManaHandler.getCurrentMana(Player)` | 方法移除；新版原始魔力包含预留量 | 新版提示使用 `MagicData.getAvailableMana()`，旧版保留原有取值语义，避免低估回魔料理可补充的魔力。 |
| `SyncMana(float)` | 改为 `SyncMana(float, boolean fullSync)` | 在独立适配类中选择运行版本的构造器；发送当前完整魔力值时新版使用 `fullSync=true`，避免被当作增量重复叠加。 |
| `MovementData.*LastFrame` 三个朝向字段 | 改为 `*LastTick` | 适配两套字段名，继续在虚影绘制前保存、绘制后恢复插值端点，避免污染玩家实体朝向。 |

相关适配局限在图标、魔力查询／同步和虚影渲染；技能数值和服务器判定时机不因这次兼容修改而改变。

另核对了新增 `MagicData.setCurrentMana(Player,float)`、`getReservedMana()`、`ManaHandler.getRawMaxMana(Player)`，以及目标筛选新增的 `isHarmful` 参数；当前未直接使用旧 setter，既有目标筛选兼容层已覆盖新版签名。技能 JSON 新增可选 `is_harmful` 默认 `false`，保留放逐吐息当前行为；改为 `true` 会增加新 PvP 限制，属于另一次玩法调整，本次不改。

## 修改文件与静态检查

- `DragonBodyIconMixin.java`：从玩家状态读取真实种族，移除界面字段依赖。
- `DragonSurvivalManaCompat.java`（新增）：缓存魔力查询和同步包构造器的版本差异。
- `EntropyFoodTooltipEvent.java`、`DragonAbilityCastingMixin.java`、`EntropyFoodService.java`：接入魔力适配，保留原查询／扣费／同步位置。
- `TemporalDragonProjectionRenderer.java`：适配朝向历史字段名，保留 `try/finally` 状态恢复。
- 根 README 增加本记录链接；没有更改 Gradle、版本、Mixin 注册或技能资源。

[二进制 API 差异](binary-api-findings.md)检查了修改前已有编译产物引用的70个上游成员、8个 DS Mixin 的18处注入，以及相关资源 Codec。发现6个成员级差异，分别归于上表4类。其余已检查调用和注入描述符保持可定位；这不证明新代码已编译，也不覆盖未检查的第三方模组冲突。魔力扣费相关方法的归一化指令序列两版一致，详见 [魔力适配](mana-compatibility.md)；虚影姿态恢复依据见 [渲染适配](temporal-renderer-notes.md)。

## 日志中的其他问题

本次明确的附属崩溃是上述字段二进制不兼容。其他日志项需独立处理：

- 第915行的 `Double.MAX_VALUE` 成长回退警告可对应新版皮肤页初始化中的 `DragonStage.get(..., Double.MAX_VALUE)`，不是附属主动设置玩家成长。
- 第374行 refmap 警告并非此次崩溃根因；第952行证明对应 Mixin 已注入并执行。
- 晶咒龙：模型 geometry 版本不受 GeckoLib 支持、缺失 `mana_setting_menu_icon` 模型、可骑乘模型缺 `MountingBone`。
- 整合包：部分药水／方块注册项、战利品条件和标签缺失；告示牌数据格式错误；存档记录了当前未加载的模组。此次不修改这些其他模组或存档数据。

## 验证边界

按项目规则只做源码、资源、JAR/class 文件的静态检查，不运行 Java/javap、Gradle、构建、测试或 Minecraft。静态接口一致不等于运行时已验证。

IntelliJ IDEA 后续应分别用 2.0.51 和 2.0.72 验收：

1. 编译并加载，确认所需 Mixin 成功应用；打开皮肤页、切换体型、关闭重开，确认不再发生字段异常、小龙图标正确。
2. 查看回魔食物提示、食用即时／持续回魔料理、使用预存魔力施法，确认无方法或构造器异常、魔力不会被重复加算；多人时检查服务端和客户端数值一致。
3. 使用时线及其他小龙虚影，检查移动／转向插值、虚影朝向、结束后的本体姿态；确认没有 `NoSuchFieldError` 或姿态污染。
4. 检查熵值与魔力 HUD、施法费用和冷却、领域与风暴目标筛选、种族界面及资源重载。

旧代码备份放在本目录 `before/`；来源及哈希见 `artifacts.json`，接口审计和各实现说明由同目录报告记录。
