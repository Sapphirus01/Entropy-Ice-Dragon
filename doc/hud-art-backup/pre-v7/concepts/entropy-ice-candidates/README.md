# 熵冰 HUD 晶体候选

这些图片是使用内置 imagegen 生成的选型稿，不会被游戏加载，也不是最终的 27×9 图集。选定结构后，再将对应方案收敛为精确的 9×9 满格、右半格和空格帧。

共同约束：

- 保持第二版熵值菱形图标及其高饱和蓝、青、紫、金配色不变。
- 熵冰图标改用低饱和钢蓝、雾青、灰紫等配色，金色仅作为极少量旧金裂纹。
- 强调天然晶体断面、解理与尖角，不使用雪花、火焰、心形或规整菱形轮廓。
- 满格、右半格和空格保持同一轮廓；右半格包含中心列。
- 原创设计，不复制 Minecraft、Dragon Survival 或其他模组资源。

候选说明：

- `candidate-a-three-spears.png`：高低错落的不对称三棱晶矛簇。
- `candidate-b-hex-prisms.png`：一高两低的六方冰柱与晶洞底座。
- `candidate-c-crystal-wings.png`：两侧裂晶翼夹持灰紫冻结核心。
- `candidate-d-fractured-shard.png`：倾斜断裂主晶与两枚悬浮碎晶。

## 精确 9×9 像素稿

`9x9/` 目录中的四张 `candidate-*-9x9.png` 均为真实的 9×9 RGBA PNG，不是缩小目标或概念模拟：

- `candidate-a-three-spears-9x9.png`
- `candidate-b-hex-prisms-9x9.png`
- `candidate-c-crystal-wings-9x9.png`
- `candidate-d-fractured-shard-9x9.png`

`comparison-9x9-clean.png` 是无网格最近邻放大图，`comparison-9x9-grid.png` 显示完整的 9×9 像素网格。当前仅绘制满格候选；选定结构后再制作右半格和空格帧。

### D 款调色修订

- `candidate-d-fractured-shard-9x9-color-v2.png`：保持 D 款轮廓与像素位置不变，略微提高饱和度和整体亮度，并压缩明暗跨度。
- `candidate-d-color-comparison-clean.png`：D1／D2 无网格对比。
- `candidate-d-color-comparison-grid.png`：D1／D2 逐像素网格对比。

D2 已被选定，并制作成 [`entropy-hud-v3/entropy_ice.png`](../../versions/entropy-hud-v3/entropy_ice.png) 正式三帧图集。
