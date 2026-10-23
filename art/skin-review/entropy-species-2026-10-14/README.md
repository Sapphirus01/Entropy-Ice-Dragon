# 熵冰龙通用种族皮肤

这套皮肤保留 OC 的宝蓝外鳞、暖金腹面、冰青晶角与翼缘、紫色鳞缝，去掉个人尾晶、冠状多角和密集描金。Sapphirus 的 PNG、个人设定图和像素画均未被复制进新增资源，也没有用作 UV 底图。底图来自项目实际依赖的 Dragon Survival 2.0.51（CurseMaven 7296733）海洋龙组件，沿用共享模型的 UV 与像素明暗，重新绘制色彩分区、分节腹甲、翼膜渐变和稀疏金纹。

## 外观

- 宝蓝鳞片保留清楚的鳞片层次和靛紫阴影；幼年较明亮，远古更偏靛紫。
- 下巴露出与体色一致的蓝色底鳞；颈腹仍保留浅金腹甲，口腔和牙齿不受影响。
- 腹甲、爪尖与翼膜正面的金色统一降低饱和度，采用浅香槟金。腹甲保留暗紫分节缝；翼膜正面经紫灰过渡到冰青，背面则为与体色一致的蓝色，保留褶皱与细小表面质感，不叠加装饰花纹。此次背面调整没有改动正面的任何像素。
- 爪掌、掌底和趾根使用蓝色；腹甲层不再覆盖掌部，去掉原来的金色掌底与紫色爪形纹。只有真正的爪尖保留淡金色，爪尖阴影也不再用紫色。
- 四个年龄阶段均默认选择现有的“龙瞳”（`eyes_1` / `forest_eyes_1.png`），与用户截图中的选项一致。自绘的浅紫龙瞳与冰青龙瞳保留为编辑器选项，不再默认使用黑色眼白的自绘眼睛。
- 四阶段默认使用一对金鞘流线长角：原版 `HornLeft6/Right6` 的三节长弧角，向后延伸并略向两侧展开，与参考图的角型一致。沿三节角身累计长度绘制淡香槟金鞘，金色与冰青色长度约为3:4（金色约5.14、全长12模型单位，边界按像素取整），鞘口带一像素亮边。原短角与长直角保留为编辑器选项。
- 无尾晶、悬浮晶体、冠饰或逐鳞金边；保留普通渐细尾。
- 去除可选的 SmallWing 小侧翼及尾侧鳍，保留北方体型赖以行动的四片 FrontFlipper / BackFlipper 鳍肢。其他体型由原版身体动画隐藏这些鳍肢；不更改模型或动画。清除原版颈部平面顶端悬空的零散像素，保留背尾小棘纹。
- 金边简化为肩背几处断续鳞缝，不再逐鳞描金。默认组合不使用翼膜装饰层；此前两种熵纹组件只保留为编辑器选项。
- 全部组件默认不自发光；四张 glow 贴图为透明图，避免选龙预览与编辑器组合不同。

## 交付内容

| 图层 | 组件 |
| --- | --- |
| base | 霜蓝、宝蓝、靛紫底鳞，包含正面金紫青、背面蓝色的翼膜及北方鳍肢 |
| bottom | 浅金紫缝、暮金紫影腹甲 |
| eyes | 现有“龙瞳”为默认；自绘冰青、淡紫眼睛保留为选项 |
| horns | 金鞘流线长角（四阶段默认）、青晶短角、青晶长直角，均为一对 |
| spikes | 冰青、暮紫背棘 |
| claws / teeth / magic | 蓝色趾根与淡金爪尖、冷白牙、静谧施法纹 |
| extra | 金青熵纹、暮紫熵纹（均不再默认使用）、疏金侧鳞 |

共 18 张独立组件 PNG、18 份组件定义、四阶段 normal/glow 共 8 张整图。实际贴图为 512×512 RGBA；共享模型的 UV 逻辑尺寸为 256×256。

生产资源：

- `src/main/resources/assets/entropy_ice_dragon/textures/dragon/components/`：可在皮肤编辑器选择的组件。
- `src/main/resources/assets/entropy_ice_dragon/skin/parts/`：组件定义，独立 key、种族限定、中英文名称与色相基准。
- `src/main/resources/assets/entropy_ice_dragon/textures/dragon/defaults/`：选龙预览使用的四阶段整图。
- `src/main/resources/assets/dragonsurvival/skin/default_parts/test_cave_dragon/`：更新现有四份熵冰龙默认组合；目录名为历史遗留。
- `src/main/resources/data/dragonsurvival/data_maps/dragonsurvival/dragon_species/stage_resources.json`：四阶段默认贴图引用。

新增贴图放在 `entropy_ice_dragon` 命名空间，未覆盖海洋龙原有组件或模型。既有皮肤库和玩家保存的自定义皮肤不由此改写。

## 本次局部修改文件

以下生产图片均位于 `src/main/resources/assets/entropy_ice_dragon/textures/dragon/`：

- `components/entropy_base_rime.png`、`entropy_base_cobalt.png`、`entropy_base_indigo.png`：蓝色翼膜背面、恢复北方鳍肢，并让翼爪退出膜面染色。
- `components/entropy_bottom_frost.png`、`entropy_bottom_slate.png`：清除掌部覆盖，露出蓝色底鳞。
- `components/entropy_claws_frost.png`：蓝色趾根、无紫色阴影的淡金爪尖，恢复北方鳍端。
- `components/entropy_eyes_amethyst.png`、`entropy_eyes_cyan.png`：居中且朝前的镜像瞳孔。
- `defaults/newborn.png`、`young.png`、`adult.png`、`ancient.png`：同步四阶段整图。

本目录的 `paint_components.py`、`render_preview.py` 和本说明已更新；新增 `review_surface_fixes.py`、背面材质源 PNG/JSON 与像素对比 JSON。组件清单、图集、四阶段总览、整体及头部预览同步刷新。组件 key、语言文件、模型和动画保持不变。

随后按用户要求，把 `default_parts/test_cave_dragon/{newborn,young,adult,ancient}.json` 的默认眼睛统一改成 `eyes_1`，同步四张默认整图及预览。`paint_components.py` 直接从实际依赖读取原有龙瞳参与合成，不新增或修改原有龙瞳贴图；`horn-candidates/curved_head_preview.py` 同步支持这个现有组件。此次默认选项调整不改变 18 张自绘组件 PNG。

## 美术源与离线预览

- `paint_components.py`：可复现的像素改绘脚本，读取原版 JAR 与下面的背面材质源，不读取个人图片。修改色板、局部霜纹或像素后可重新导出。
- `outer-wing-material-source.png` 及同名 JSON：通过内置图像编辑工具制作的背面蓝色材质参考与完整提示词。该生成图存在图集边界偏移和非局部改绘，不能整张替换游戏 UV；脚本仅在精确背面 UV 内以 20% 权重采样其明暗，保留原图的透明边界、主要褶皱与其他区域。
- `artwork-manifest.json`：原版输入资源哈希、新组件哈希和四阶段组合。
- `components-contact-sheet.png`：18 组件图集；局部组件各自缩放，仅用于审查像素。
- [四阶段总览](stage-overview.png)：同一共享模型展示四套配色，未模拟年龄体型差异。
- [成年侧面与斜前方](adult-bind-preview.png)、[成年展翼](adult-spread-wings-preview.png)：用于审查角、翼膜、腹甲和尾部轮廓。
- [头部三视角细图](head-detail.png)：查看金鞘流线长角的外展方向、弧度和根部金鞘。
- [局部修订审查图](surface-fixes-review.png)：分离展示翼膜正反面、左右眼、掌底、趾爪和北方四鳍肢；北方示意只按原版 idle 隐藏普通四肢，不模拟动作或体型变换。
- [北方可见性示意](north-bind-preview.png)：保留四片鳍肢的离线整体视图；翼膜与鳍肢的姿态仍为 bind pose。
- `surface-fix-pixel-audit.json`：记录正面翼膜 0 像素变化、掌部腹甲已清空、左右眼镜像一致、四阶段鳍肢恢复 2531 个不同的非透明像素。
- `render_preview.py`：读取原版共享模型的离线预览脚本，旁边的预览 JSON 记录输入和限制。
- `draft-01-simplified/`：已弃用的第一版对照。用户指出整体素化过度，第二版恢复蓝、金、青、紫的种族辨识度；该目录不进入游戏资源。

绘制脚本支持 `--jar <实际依赖JAR路径>`。重新导出后，若改变了主色，应同步调整组件 JSON 的 `average_hue`。原始 PNG 就是编辑器默认颜色，不能用 `average_hue` 替代贴图重绘。

预览使用实际共享模型与 UV，但不是游戏截图，不模拟游戏动画、动态骨骼、光照、光影包或皮肤缓存。`render_preview.py --body center/north` 仅读取原版 idle 的零缩放骨骼，按身体类型隐藏对应子树；不应用动画中的旋转、位移或非零缩放。`spread-wings` 仅为观察贴图而调整离线预览姿态，不修改游戏模型。

## IntelliJ IDEA 验收

本轮未运行 Gradle、构建、测试或 Minecraft；请在 IDEA 中进行：

1. 启动客户端，选龙界面选择熵冰龙，检查幼年、青年、成年、远古预览。
2. 在皮肤编辑器加载熵冰龙默认组合，确认 18 个新组件可见、中英文标签正确、默认颜色与预览相符；四阶段应为金鞘流线长角、现有“龙瞳”且无翼膜装饰纹。
3. 检查左右眼在头部动作中是否仍朝向前方；绕到翼膜正反两面，确认仅背面为蓝色，正面保留浅金紫青色，且翼爪不被当成膜面染色。
4. 查看抬爪、坐卧与行走动作：掌底、掌侧和趾根应为蓝色，没有紫色爪形纹，只有爪尖为淡金色。
5. 切换北方体型，确认四片鳍肢可见，游泳、飞行、坐卧和施法时正常运动；其他体型不应出现额外鳍肢。检查颈背、尾尖及透明边缘。
6. 已保存自定义皮肤的角色可能继续使用旧皮肤；在编辑器加载默认组合后再比较。不要删除个人皮肤文件。
7. 开启实际使用的光影包、资源包和多人环境检查外观；资源包覆盖与旧皮肤缓存需单独排查。

版本号、Gradle 配置、Java 实现及 Git 提交未作修改。
