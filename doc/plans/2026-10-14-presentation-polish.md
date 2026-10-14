# 2026-10-14 玩法说明、界面与演出调整

本轮沿用 0.20.20 版本配置；本页记录当前源码改动，尚未经构建或游戏验收。

## 最新反馈：四层扭曲、风暴齐射、预览折中与虚影伤害

本节覆盖下方历史微调中的跃迁公式、预览亮度和领域伤害。

- **跃迁空间层次**：原单层径向倍率替换为四段同中心的圆角矩形透镜，依次覆盖归一化半径 `0–0.36`、`0.20–0.52`、`0.38–0.72`、`0.56–1.00`，由外向内错峰激活。每段内部同时有压缩与伸展，端点平滑接回原映射；另保留弱核心收束。按追加反馈，四层增益从0.18提高到 **0.207（+15%）**，核心增益从0.12提高到 **0.138（+15%）**。串联后的每个像素位移不保证恰好增加15%。沿用整段缓动、柔和晃动和HUD隔离；新增 `WarpProgress` 区分层次进度与屏幕效果强度，低强度设置也保留四层。
- **风暴自然结束齐射**：此前过期直接删除展示冰锥；现在仅自然过期时一次性转化现存可见冰锥，沿各自旋转方向的切线发射，保留普通／熵乱种类，复用原伤害与风暴敌我判定。初速1.2方块/tick、飞行约24格，命中敌人／方块即破碎；普通10伤害，熵乱为 `max(10, 目标最大生命×7%)`。不经过左键弹射的30 tick预备阶段；短暂过渡位置与大小，整场只播一次发射组合音效。空补充槽不额外生成弹射物，死亡／手动清除／换维度清理不触发齐射，施法标记先消费以避免重复收尾。
- **预览折中**：先平均前两版不透明度中心和振幅，再在该中心两侧将振幅增加20%，颜色也取两版平均。即时增熵 **31.74%–83.20%**，即时减熵 **39.29%–78.15%**；缓释增熵 **22.34%–61.32%**，缓释减熵 **40.59%–64.57%**。区间算法、频率、相位和实际熵值不变。
- **熵减领域小龙**：每次生成的虚影冲击伤害统一乘0.5，包括实体创建／入世界失败的两条兜底。中熵时四年龄每击由8/16/32/64变为 **4/8/16/32**；32 tick间隔、低熵×1.5、高熵×0.5、减速和减甲不变。当前实现的领域攻击正由虚影冲击承担，没有另一个独立持续伤害路径；种族文档的折算每秒伤害随之更新。

视觉参考：检索了 PEAK／Nadir、黑洞及冲击波演示；未成功取得PEAK实机视频帧，因此不声称复现其原效果。实际抽帧查看了 [Distortion/Shockwave](https://godotshaders.com/shader/distortion/) 的一段演示，以及 [Shockwave Distortion](https://gameidea.org/2025/01/20/shockwave-distortion-shader-2d-space-wrap/) 的普通／色散两段演示GIF。借鉴的是局部拉伸与邻域压缩产生层次的方式，结合用户四框示意改为同中心多层；未引入参考资产。

本轮修改文件（Java相对于 `src/main/java/by/sapphirus/entropy_ice_dragon/`）：

- `client/event/EntropyRiftCastVisualEvent.java`、`assets/entropy_ice_dragon/shaders/program/rift_cast.fsh`、`rift_cast.json`（资源位于 `src/main/resources/`）：四层映射及进度uniform。
- `event/EffectRemoveOrExpireEvent.java`、`service/EntropyIceStormService.java`、`entity/custom/EntropyIcicleEntity.java`、`entity/client/EntropyIcicleRenderer.java`：自然过期齐射、弹射物及衔接。
- `client/gui/hud/EntropyHud.java`、`service/EntropyIceAreaService.java`：预览亮度和虚影伤害。
- `doc/熵冰龙-种族介绍.md`及本页：数值、效果和验收说明。

仅做源码、依赖API、资源和差异的只读审阅，未运行构建、测试或Minecraft。IDEA中应验证：四层在近处地面／远景的连续形变、不同窗口宽高与屏幕效果设置、取消和暂停；风暴自然结束时静止／移动／刚左键／补充槽的衔接，普通与熵乱伤害、墙体／队友／宠物、射程、清除／死亡／换维度和联机观察；即时／缓释增减预览及0／20边界；四年龄、三熵段的小龙伤害。

## 再次反馈：收束曲线、柔和晃动与预览亮度

以下为最新参数，覆盖下文首轮微调中的跃迁强度和预览透明度。

- 跃迁主体径向系数从 **0.207 调至 0.3105（再增加50%）**；保留单个收束中心和轻微色散。外环略调衰减曲线，为增强后的映射保留单调性，避免窄窗口边缘出现反折。
- 去掉固定步长的强度追赶；先按帧插值蓄力进度，再计算整段五次平滑曲线，柔和起步、中段加速、末段放缓。释放／取消从当时强度用六 tick 曲线淡出；淡出中再次施法继承剩余强度。
- 新增两个低频正弦叠加的全景横纵晃动，振幅随当前视觉强度的平方增长，满强度时横向上限为屏宽 **0.3%**、纵向为屏高 **0.2%**；不加入局部波浪。所有 RGB 通道统一轻微内缩，为位移预留边缘余量。晃动、收束均受“屏幕效果”设置控制；暂停时动画时钟随游戏冻结，HUD 在效果之后绘制。
- 增熵预览改为明亮的淡紫色：即时填充不透明度 **55%—100%**，缓释 **42%—85%**。减熵预览改为偏冰蓝的柔和呼吸：即时 **68%—92%**，缓释 **76%—94%**，避免低谷时填充几乎消失。两方向仍共用闪烁相位，区间算法、边界和实际熵值不变。
- 本轮修改文件：`client/event/EntropyRiftCastVisualEvent.java`、`client/gui/hud/EntropyHud.java`、`shaders/program/rift_cast.fsh`、`shaders/program/rift_cast.json`、`doc/熵冰龙-种族介绍.md`及本页。
- 本轮只做源码、依赖 API 和资源的只读审阅，未运行构建、测试或游戏。请在 IDEA 中构建并检查：完整蓄力、半途取消、淡出期间再次施法、暂停恢复的衔接；宽屏／窄窗口四边有无拉伸；“屏幕效果”设为0时收束和晃动均关闭、HUD稳定；10熵时增熵与减熵食物的即时／缓释亮度，以及0／20熵边界。

## 实测反馈后的三项微调

- 冰弹普通／高熵飞速从 2.5／3.75 调至 2.0／3.0 方块每 tick，均降低20%。这只是飞速调整，伤害、施法时间与射程参数保持原值。文档原来的 `m/s` 与代码单位不符，已同步改为方块/tick。
- **仅蓄力模型**：冰核大小乘0.70、碎片大小乘0.85、轨道半径乘1.20。飞行渲染器和既有发射过渡保持原值，不把蓄力缩放带入飞行。
- 跃迁 shader 删除切向正弦扰动，所有 RGB 通道沿同一个屏幕中心径向采样。主体收束系数从0.115增至0.207（+80%）；中央65%的宽高区域保留完整增幅，外缘渐退避免把边界像素拉成长条。因此不是全屏每个像素都恰好移动原距离的1.8倍。同步移除不再使用的 Phase uniform。
- 减熵预览先让出预计减少区间的实际填充，再在空框上闪烁；增熵预览在空区闪烁。原来减熵只在满格上叠满格，难以看出变化。两者振幅统一由0.28增至0.392（+40%），中心值和频率不变；即时与缓释共享相位，文本与图标共用一次预览计算。
- 本次只做源码和资源静态审阅，未运行构建、测试或 Minecraft。IDEA 验收请关注：普通／高熵飞速；蓄力结束与发射交接，确认飞行大小未变；跃迁主视野中心收束和四角；分别在10熵预览吃霜莓减1、晶糖加4、鱼料理立即减2再缓释减2，以及0／20熵边界。0熵不能继续减少，因此不显示虚假的减熵段。

本次微调文件：`EntropyOrderMissileEntity.java`、`EntropyOrderMissileChargeRenderer.java`、`EntropyHud.java`、`EntropyRiftCastVisualEvent.java`、`shaders/program/rift_cast.fsh`、`shaders/program/rift_cast.json`、`doc/熵冰龙-种族介绍.md`及本页。下方七项清单保留首轮实现记录；本节为后续修订。

## 对应本次七项需求

1. [新增玩法说明](../新增玩法说明.md) 按实际代码说明结晶、解序脉冲、归序回响、余晶护壳、缓释食物、预存魔力、吐息锁相、材料加工与核心压力。特别区分结晶的 **熵 <4** 和转换奖励的 **≤5／≥14** 两套门槛。
2. 状态文字集中排布，避开快捷栏、Boss 血条和状态图标；化身结算提示与餐食提示统一参与布局。打开聊天输入界面时暂隐辅助文字；极小窗口无安全位置时省略低优先级文字，熵值条仍保留。
3. 冰弹和跃迁的 `cast_time` 都改为 **20 tick／1 秒**。冰弹复用飞行模型，在嘴部逐渐长大、碎片螺旋收束；客户端用四 tick 接入真实弹道，取消时三 tick 收缩。第三人称用 `BreathSource`，第一人称及骨点缺失时用视角前方的回退位置。服务器命中判定和弹道起点保持原有实现。
4. 跃迁用独立 PostChain 采样世界画面，加入中心收束、弯折、轻微色散；释放／取消后约六 tick 消退。效果在 HUD 前处理，强度遵守“屏幕效果”设置；处理窗口尺寸改变、资源重载和退出世界。没有替换 GameRenderer 的原有后处理链。
5. 回魂时**屏幕中央弹出的熵冰鳞**在独立渲染分支中将线性尺寸乘 **0.5**。普通不死图腾、逆鳞护盾轨道鳞片和周围散落粒子保持原尺寸。
6. 23 张食物／材料图标保留原轮廓与透明度，统一到冰蓝、靛蓝、少量紫色和金色。完整原图备份、可复现配色脚本及[前后对照](../../art/food-review/palette-harmony-2026-10-14/comparison.png)保存在单独目录；具体文件和像素记录见 [manifest](../../art/food-review/palette-harmony-2026-10-14/manifest.json)。
7. 食物标签以实际 FoodProfile 生成统一彩色说明，区分即时／缓释／回魔／保护。熵值条低熵偏冰蓝、高熵偏淡紫；手持食物和技能蓄力提供轻微闪烁的变化区间，蓄力优先，食用时优先正在吃的物品。预览按当前熵值及 0—20 边界估算，不保证未来缓释期间的最终身体熵值，也不预测技能能否成功命中或传送。

## 修改文件清单

Java 路径以下列 `src/main/java/by/sapphirus/entropy_ice_dragon/` 为前缀：

- `client/gui/hud/EntropyHud.java`、`EntropyFoodHud.java`、`EntropyCastPreview.java`、`EntropyStatusLayout.java`：排版、条形颜色及熵值预览。
- `client/event/EntropyFoodTooltipEvent.java`：彩色食物名称和与结算一致的说明。
- `client/event/EntropyIceAvatarVisualEvent.java`：化身债务文字交由统一 HUD 布局。
- `client/event/EntropyOrderMissileCastVisualEvent.java`：20 tick 蓄力粒子和统一嘴部位置。
- `entity/client/EntropyOrderMissileChargeRenderer.java`：蓄力模型、碎片及发射衔接。
- `entity/client/EntropyProjectileModels.java`：共用冰弹／碎片资源模型。
- `entity/client/EntropyOrderMissileRenderer.java`、`OrbitingEntropyOrderMissileItemDisplayRenderer.java`：共享发射位置过渡。
- `entity/custom/OrbitingEntropyOrderMissileItemDisplayEntity.java`：提供已解析的母弹供客户端渲染衔接。
- `client/event/EntropyRiftCastVisualEvent.java`：跃迁屏幕后处理与资源生命周期。
- `mixin/GameRendererMixin.java`：仅本次回魂激活的中央冰鳞弹出模型缩小一半。

资源路径以下列 `src/main/resources/` 为前缀：

- `data/dragonsurvival/dragonsurvival/dragon_ability/entropy_order_missile.json`、`entropy_rift_leap.json`：蓄力时长。
- `assets/entropy_ice_dragon/shaders/post/rift_cast.json`、`shaders/program/rift_cast.json`、`shaders/program/rift_cast.fsh`：扭曲程序与两段处理链。
- `assets/entropy_ice_dragon/lang/zh_cn.json`、`en_us.json`：统一标签和预览说明。
- `assets/entropy_ice_dragon/textures/item/`：23 张 PNG，逐张名称列在上述 manifest 中。

文档和美术记录：`README.md`、`doc/熵冰龙-种族介绍.md`、`doc/新增玩法说明.md`、本页，以及 `art/food-review/palette-harmony-2026-10-14/` 下的备份、脚本、清单与对照图。

## 静态审阅与 IDEA 验收

本轮仅做源码／精确依赖 API／资源引用和差异审阅，查看配色对照图。配色脚本回读记录 23 张 16×16 PNG、1946 个改色像素，透明度、轮廓和每像素最大 RGB 明暗值保持不变。未运行 Gradle、Java、项目测试或 Minecraft，没有修改版本号和执行 Git 提交／推送。

请在 IntelliJ IDEA 构建并启动游戏后检查：

- GUI 缩放与窄窗口；多个 Boss、正负状态图标、化身、食物余味、聊天及动作栏同时出现时的文字位置。
- 0／20 熵、双相料理在 10 熵两侧、主副手持不同食物且吃副手、技能蓄力与取消；条形闪烁方向及提示与实际结算一致。
- 冰弹在第一／第三人称、不同成长尺寸、自定义皮肤、移动转头、30／60／144 FPS、近墙与近敌时的蓄力、取消和发射；联机观察者的模型衔接。
- 跃迁蓄力满一秒、提前取消、连续使用、暂停、切维度；窗口尺寸变化及 F3+T 后 shader 正常恢复，HUD 不随世界扭曲。“屏幕效果”设为 0 时应关闭扭曲。与第三方光影组合需实测。
- 触发回魂，确认屏幕中央弹出的鳞片缩小一半；随后使用普通不死图腾确认尺寸未受影响，逆鳞护盾和周围碎片保持原样；库存和掉落物中的 23 张配色贴图正常显示。
