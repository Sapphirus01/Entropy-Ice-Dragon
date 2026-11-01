# 熵冰龙 UI 美术接入 · 2026-11-01

已将用户指定目录中的素材用于六类界面资源。源文件及 ZIP 未移动、改名或覆盖；本次仅改资源，不改变 Java、技能数值、显示规则、依赖或版本。

[全部资源分类](inventory.md) · [图片总览](contact-requested-01.png) · [立绘两态放大图](contact-selection-portrait-full.png) · [完整替换文件与哈希](integration.json) · [静态检查记录](inspection.json)

后续处理：[剩余16张旧Buff图标的透明底修改、展示及35张原图备份](../buff-transparency-2026-11-01/README.md)。本目录导入的15张Buff素材保持原样。

## 识别与分类

最终源目录共有137张散装PNG、3个ZIP；压缩包另含130个PNG条目，共267个图片来源，按文件和像素分别去重后均为136张不同图片。

| 分类 | 不同图片数 | 本次处理 |
|---|---:|---|
| 选择界面立绘 | 1 | 接入彩色／灰度两态图集 |
| 成长阶段龙头 | 4 | 一级至四级分别用于幼年、青年、成年、远古 |
| 龙魂容器 | 1 | 接入该龙种的通用魂容器模型 |
| 施法条 | 1 | 接入装饰框，与原进度槽及技能图标位置对齐 |
| Buff图标 | 15 | 替换相应附属效果的纹理 |
| 成长条组件 | 6 | 空／满晶体及左右箭头的普通／悬停图 |
| 技能等级图标 | 98 | 已识别分类，本次未替换 |
| 魔力块 | 10 | 已识别分类，本次未替换 |

三个ZIP的全部图片都已有字节相同的解压件。`Ui大礼包/自然熵变.png`与`自然熵变 1级.png`也是完全重复；审计清单保留所有来源，不丢弃重复项。

## 六类接入方式

| 资源 | 实际路径／状态 | 图像处理 |
|---|---|---|
| `抉择…….png` | `textures/gui/custom/altar/entropy_ice/altar_icon.png`；上半悬停、下半普通 | 49×294原样复制 |
| 四张`改.png`龙头 | `textures/gui/custom/stage/entropy_ice/{newborn,young,adult,ancient}_stage.png` | 22×22原样复制，原按钮完整UV缩显；普通／悬停共用同图 |
| `灵魂容器.png` | `custom_soul_icons/entropy_ice_dragon.json` → `models/item/entropy_ice_dragon_soul.json` → 对应物品纹理 | 16×16原样复制；不指定stage，作为该龙种各阶段fallback |
| `法条.png` | `textures/gui/custom/casting_bars/entropy_ice/cast_bar.png` | 去掉左侧1列全透明像素，顶部补1行透明；197×46转196×47，不损失任何非透明像素 |
| Buff | `textures/mob_effect/<效果ID>.png` | 15张16×16原样复制 |
| 成长中晶 | 原`point_main.png`为空、`point_hover.png`为满 | 7×16右侧补1透明列成为8×16，保留自下而上的填充 |
| 成长左右箭头 | 原`*_main.png`用灰图、`*_hover.png`用彩图 | 9×14补至12×16；左图偏移(1,1)，右图偏移(2,1)，保持镜像居中 |

以上资产路径均相对`src/main/resources/assets/entropy_ice_dragon/`。现有四阶段`default_skin`完全未改。施法条继续使用龙生原进度填充及其颜色逻辑，适配后槽位为x=2、y=41、宽191、高4。没有新画贴图或重新配色。

阶段头、施法条与立绘通过现有`data/dragonsurvival/...`种族配置接入；它们属于该龙种的既有注册ID，不是对所有龙种的图标覆盖。龙魂容器使用DS已有`custom_soul_icons`加载机制，不新增物品或玩法。

## Buff对应

| 源图名称 | 附属效果ID |
|---|---|
| 时序加速 | `time_acceleration` |
| 风暴 | `entropy_ice_storm` |
| 冰鳞 | `entropy_ice_scale` |
| 化身 | `entropy_ice_avatar` |
| 时线 | `timeline` |
| 熵增领域 | `entropy_increase_area` |
| 熵减领域 | `entropy_reduction_area` |
| 熵冰 | `entropy_ice` |
| 熵冰之力 | `entropy_ice_power` |
| 坚韧 | `entropy_ice_tenacity` |
| 法伤盾 | `magic_resistance` |
| 回魂 | `entropy_ice_revival` |
| 熵变 | `entropy_change` |
| 火抗 | `low_entropy_resistance` |
| 熵恒 | `entropy_balance_law` |

“火抗”对应本龙种的低熵抗火能力，没有替换原版`minecraft:fire_resistance`。“熵恒”对应当前命名“熵衡之律”。原效果的隐藏／显示规则不变；没有为无对应新素材的其他效果擅自借图。

## 修改文件与来源追踪

- 28张运行PNG：新增四阶段头、魂容器、立绘和施法框；替换15张Buff及6张成长组件。
- 2份现有JSON：`data/dragonsurvival/dragonsurvival/dragon_species/entropy_ice_dragon.json`只改施法框与立绘引用；`data/dragonsurvival/data_maps/dragonsurvival/dragon_species/stage_resources.json`只改8个阶段图标引用。
- 2份新增JSON：魂容器的种族映射与物品模型。
- 根README新增接入入口；`docs/superpowers/plans/2026-11-01-ui-art-integration.md`记录实施；本目录保存审计、接入脚本、图片联系表和清单。

32个运行文件的精确路径、源图路径、来源ID、处理方式、修改前后SHA-256见[配置清单](integration.json)。原被替换文件保存在`before/`下，维持原目录结构；该目录不属于运行资源包。

`integrate_assets.py`先核对源图与审计哈希，再导入固定清单；重跑时若运行文件已被外部修改，会停止。`audit_inventory.py`只读取外部源目录，在本目录生成清单和联系表。

## 依据与检查边界

接入依据为项目声明并缓存的Dragon Survival **2.0.51 / CurseMaven 7296733**，JAR SHA-256：`b16904b6f5cc4acdd6bc96fedf9fa3a1c88575c67305d7cf6898c322676305fd`。相邻2.0.61源码仅作导航，关键资源字段、尺寸与绘制状态已通过2.0.51二进制核对。

已进行只读资源检查：JSON解析；源图及运行文件哈希；备份哈希；透明补边／裁空白前后的原像素一致性；默认皮肤及种族其他字段不变；图片人工目视分类与Git差异检查。

没有执行Gradle、Java、测试、Minecraft或资源重载，尚未证明游戏运行效果。项目盘点PowerShell脚本受系统执行策略限制，版本和资源信息改由直接读取配置、归档及class数据核对，未修改执行策略。

请在IntelliJ IDEA负责的工作流中构建并启动，检查：

1. 选龙界面熵冰龙卡片正常灰度、悬停彩色，龙头显示新图；其他龙种保持原样。
2. 切换幼年／青年／成年／远古，背包成长栏图标一一对应，默认模型皮肤不变。
3. 熵冰龙魂容器在背包、手持及掉落时使用新图；其他龙种的容器不受影响。
4. 施法条空、半满、满时边框与进度对齐，技能图标不被遮盖。
5. 可见Buff在HUD和背包使用相应新图；原本隐藏的常驻标记仍隐藏。
6. 成长中晶由下向上填充正常；左右箭头在可见状态下正常／悬停对应灰／彩。DS四阶段可全部显示时，左右翻页箭头通常本来就隐藏。
