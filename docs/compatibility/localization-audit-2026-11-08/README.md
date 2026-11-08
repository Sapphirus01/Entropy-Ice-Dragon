# 2026-11-08 技能调整与双语检查

## 提交与执行范围

- 已按用户要求将现有提交 `1726790`（`Improve and adjust 3 abilities`，0.21.2）推送至 `origin/master`，推送结果为 `5d3b7d5..1726790`。
- 初次普通权限连接 GitHub 返回 Windows HTTPS 凭据错误 `SEC_E_NO_CREDENTIALS`；使用获准权限的 `git push origin master` 成功。该错误不足以证明仓库权限或账号配置本身有问题。
- 下列新修改发生在推送之后，尚未提交或推送。本轮没有修改版本或依赖。

## 技能修改

### 熵冰风暴

绕转展示模型各轴缩放从 `1.44` 改为 `1.08`，即上一版的 75%。常态角速度从 `0.28` 改为 `0.35`；收尾编队角度公式的时间一次项和二次项都乘以 1.25。

展示、左键发射交接以及自然结束齐射使用同一展示大小常量，过渡后回到原有飞行大小。伤害、轨道半径、飞行速度及发射数量没有改动。

### 熵增领域

原有护甲加成翻倍至基础 4／8／12／16。原实现没有群体盔甲韧性加成；按用户确认，新增较低韧性曲线，基础为 2／4／6／8。两者使用相同的熵区间倍率。

下表各格依次为护甲／盔甲韧性修饰符：

| 施放时熵区间 | 幼年 | 青年 | 成年 | 远古 |
| --- | ---: | ---: | ---: | ---: |
| 低熵，熵值 < 6 | +2／+1 | +4／+2 | +6／+3 | +8／+4 |
| 中熵，6 ≤ 熵值 < 14 | +4／+2 | +8／+4 | +12／+6 | +16／+8 |
| 高熵，熵值 ≥ 14 | +6／+3 | +12／+6 | +18／+9 | +24／+12 |

加成作用于自己与领域原本认定的友方。熵减领域、移动与攻击速度加成保持原值。新增韧性修饰符使用独立 ID，随时间加速效果一同添加和移除。

这些是修饰符数值，装备或其他效果叠加后的实际属性总值仍受属性上限约束。实际 NeoForge 21.1.250 的 `Attributes` 定义中，原版盔甲韧性总值上限为 20；本轮没有修改全局属性上限。

## 中英文检查结论

项目只有一套资源/注册 ID，语言文件提供显示文本。最初审查时，两种语言各 475 个键，同时存在缺失项和语义问题。随后按用户要求完成修订，当前 `zh_cn.json` 和 `en_us.json` 各有 **495 个键**，集合一致：

- 常规物品、食材说明、35 种 Buff、23 个技能的名称与说明、龙种、缺陷、皮肤组件及声音字幕均有双语条目。
- 已补齐 2 个实体名、2 个属性名、2 个死亡消息 `.player` 分支与 8 个 `.item` 分支。
- `/entropy` 的四类反馈及是否触及数值限制，改为 6 个双语语言键。
- 23 个技能说明已完整同步英文，并修正回魂冷却、条件回魔、结晶 HUD、自然熵变优先级、凝聚 17 熵阈值等旧表述。
- 食物提示、皮肤标签、画作作者及死亡消息等其余分类也已逐项审校。

原始证据见 [覆盖审查](coverage.md) 和 [语义审查](semantics.md)，最新修改文件与检查结果见 [双语修订记录](completion.md)。静态覆盖与翻译审校不代表游戏内排版已经验收。

## 修改文件

| 文件（相对项目根目录） | 修改内容 |
| --- | --- |
| `src/main/java/by/sapphirus/entropy_ice_dragon/entity/client/OrbitingEntropyIcicleItemDisplayRenderer.java` | 读取共用展示缩放 |
| `src/main/java/by/sapphirus/entropy_ice_dragon/entity/custom/OrbitingEntropyIcicleItemDisplayEntity.java` | 展示缩放常量及收尾转速 |
| `src/main/java/by/sapphirus/entropy_ice_dragon/entity/custom/EntropyIcicleEntity.java` | 发射与齐射时的大小衔接 |
| `src/main/java/by/sapphirus/entropy_ice_dragon/service/EntropyIceStormService.java` | 常态绕转转速 |
| `src/main/java/by/sapphirus/entropy_ice_dragon/service/EntropyIceAreaService.java` | 仅熵增护甲曲线乘 2 |
| `src/main/java/by/sapphirus/entropy_ice_dragon/effect/TimeAccelerationEffect.java` | 新增护甲加成一半数值的盔甲韧性修饰符 |
| `src/main/resources/assets/entropy_ice_dragon/lang/zh_cn.json` | 熵增领域中文说明 |
| `src/main/resources/assets/entropy_ice_dragon/lang/en_us.json` | 熵增领域英文说明 |
| `doc/熵冰龙-种族介绍.md` | 展示与领域数值同步 |
| `docs/compatibility/localization-audit-2026-11-08/README.md`、`coverage.md`、`semantics.md` | 本记录及双语审查结果 |

## 验证边界与 IDEA 验收

已做源码交叉审查、JSON 解析、语言键与占位符对比、局部依赖字节码核对和 `git diff --check`。未执行 Gradle、构建、测试或 Minecraft。

请在 IntelliJ IDEA 中构建，并验证：

1. 普通和熵乱两种绕转冰锥缩小、加速，左键发射与结束齐射衔接连续；移动中的第一、第三人称均观察一次。
2. 四阶段、低中高熵下，自己和友方获得表中修饰符；离开领域后短效 Buff 到期，两项防御加成都撤销。比较穿甲与无甲目标的实际总值，注意属性上限。
3. 分别切换简体中文与 English (US)，查看道具、技能、特性、皮肤组件、状态、命令和死亡消息；静态审查不能证明所有布局与调用路径都已经在游戏中验收。
