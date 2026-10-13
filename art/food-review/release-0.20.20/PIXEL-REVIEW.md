# 0.20.20 食物像素查看记录

## 当前交付状态

- 本地 `pixels.json` 是已暂停的手工候选源码，未导出到正式资源目录，也不纳入本次提交。正式交付使用本次 API 原图转换后的 PNG；本地审查候选也保留但不提交。
- `existing-food-reference.png` 是项目既有 PNG 的最近邻 8 倍预览，仅供色彩与轮廓对照。
- `backup/` 原样保留本轮计划改进的两张旧图及 SHA-256。
- 原图按用户提供并确认的自有接口，请求 `gpt-image-2.5` 生成；未使用内置 `image_gen` 或 SDK。这里不记录端点或凭据。原图保留于 `output/imagegen/release-0.20.20/`，提示词保留于 `prompts.jsonl`。
- 接口实际返回的 14 张原图均为 **1254×1254、RGBA8、非交错 PNG**，并非已经可用的 16×16 纹理。原图有真实 alpha，完全透明面积约 54%–94%；未满足严格逻辑格检查，因此采用下述机械转换路线。
- `reviews/01` 的 14 项候选已经逐图查看原图缩略预览和最近邻 16×16 预览，并经主代理确认后应用至正式资源。`png-review.json` 保留应用前报告，`application.json` 记录源图、候选与实际写入纹理的 SHA-256。所有正式 PNG 重读后与待写入字节一致。
- `reviews/01/preview.png` 来自实际正式纹理；`reviews/01/preview-light-native.png` 同时展示浅色底上的 8 倍最近邻和原生 16×16 小图，已直接查看。此处只完成离线美术审查，尚未游戏内验收。

既有食物预览由左至右、由上至下：熵乱晶糖、熵冰龙佳肴、熵霜莓、晶序薄荷糕、熵隙椒串、冰核稳定挞、虚空霜莓派、奥术冰布丁、绝对零度拼盘、归序雪冻、魔力霜饼、时线冰沙。

正式预览：[浅色底与原生尺寸](reviews/01/preview-light-native.png)、[深色底](reviews/01/preview.png)。来源记录：[提示词](prompts.jsonl)、[原图预览](reviews/01/source-review.png)、[写入哈希](reviews/01/application.json)。

## 美术参考

已直接查看用户像素名片、精致立绘与 `art/model-review/release-0.20.16/preview.png`。提取的共同特征是宝蓝外层、冰青边缘、紫色晶核和少量金纹；新菜肴应同时保有可识别的食物结构，避免全部画成宝石。

## PNG 交付审查

1. 每个正式物品与植物纹理固定 16×16 RGBA PNG。植物四帧采用 `block/entropy_frost_berry_stage0.png` 至 `stage3.png`；仅 stage3 有明显成熟蓝莓。
2. 单个图标放大采用最近邻，不能用双线性或双三次插值。透明底同时放在深色和浅色格上查看，排除白色边缘与色键残留。
3. 以 16×16 原尺寸再看一遍：薄荷能看到叶脉；蜂蜜能看到瓶颈和瓶塞；冰髓能看见内芯；种子袋有袋口；酥有酥皮；鱼有眼和尾；汤有碗沿；双相盏左右口味有区别。
4. 离散像素风格优先 alpha 0 或 255。不得把整张彩色背景缩进纹理，也不得擅自将半透明背景当成不透明底色。
5. 若绘图服务给出较大图像，先确定每项图标的准确边界，再裁切并审查。机械最近邻缩到 16×16 不保证造型可辨认，须逐图确认；不得宣称这等同游戏内验收。
6. 保留接口原图和最终 PNG 的来源/尺寸/路径记录。最终预览须使用正式资源文件本身，而非生成前的概念图。

本记录只涉及离线美术查看；未启动 Gradle、Minecraft 或任何游戏测试。

## 无依赖后处理工具

`review-png.mjs` 仅使用 Node 内置的文件、zlib 和 SHA-256 模块，不调用绘图接口，不读取 API key，不安装依赖。已经通过导出的 `main(args)` 在 Node 工具环境执行候选处理和经审查批准的应用。

原图输入固定为 `output/imagegen/release-0.20.20/{id}.png`，对应 `prompts.jsonl` 的 14 个名称。默认调用仅读取原图，输出审查记录与两张候选拼图：

```powershell
node art/food-review/release-0.20.20/review-png.mjs --review-dir reviews/02
```

- 所有新一轮输出均写入指定相对版本目录；目录已存在则拒绝重新生成，不覆盖早先候选。
- `png-review.json`：每项来源、原图与候选 SHA-256、透明度、尺寸、网格异常位置和通过状态。
- `source-review.png`：原图最近邻缩小预览，可能仍包含大图的细节。
- `unapproved-center-samples.png`：16×16 候选的最近邻放大；保留此名称和原件，不因后续批准而覆盖。

输入须是 8 位非交错 PNG，支持 RGB、RGBA、带透明表的索引色。默认严格模式中，没有真实透明像素、含半透明抗锯齿、画布不是 16 的整数倍正方形、或每个逻辑格不是严格一致颜色时，都记录差异并退出，完全不写正式纹理。透明像素的隐藏 RGB 会归零后比较，因此不因不可见颜色不同误报。

绘图服务不一定返回完美的 64×64 逻辑格。允许明确的机械转换候选模式，避免因少量抗锯齿反复重绘：

```powershell
node art/food-review/release-0.20.20/review-png.mjs --review-dir reviews/02 --candidate
```

该模式保留全部严格检查结果，先取每个 16×16 逻辑格中心的最近邻颜色，再将 alpha 按 128 阈值二值化，并用确定性的加权中位切分保留至多 16 个不透明颜色；不抖动、不补笔、不手工改变形状。报告逐项记录 alpha 改变像素数、颜色改变像素数、透明比例和最终色板；独立候选 PNG 写入 `candidates/`。正方形原图至少要有 5% 完全透明像素，且转换后同时存在透明与不透明像素；没有真实透明背景时仍阻断，绝不把棋盘背景采入正式 PNG。这个检查不能识别所有画出来的棋盘，必须同时直接查看原图。

四张作物还进行等尺寸垂直平移，使最低不透明像素落在第 15 行，不拉伸、不裁掉任何不透明像素。`reviews/01` 的 stage0、stage1、stage2、stage3 分别向下平移 **2、2、1、2** 像素，记录为 `shiftY`；物品全部为 0。

机械转换只是准备可审查的候选。必须逐个查看原图和 16×16 图形：若鱼眼、杯口、叶脉等关键结构丢失，应调整原图或重绘，不能仅凭脚本通过就发布。透明背景或非正方形画布的问题需要单独处理，工具不猜测背景或自动裁切。

对应模式检查通过且两张拼图及 14 项轮廓逐图审查完成后，才使用原模式加 `--apply`：

```powershell
node art/food-review/release-0.20.20/review-png.mjs --review-dir reviews/02 --apply
# 如果审查的是机械转换候选，则使用：
node art/food-review/release-0.20.20/review-png.mjs --review-dir reviews/02 --candidate --apply
```

应用模式读取既有审查目录，要求模式、全部 14 张原图哈希和候选哈希均与该轮报告一致，不重新写候选或原报告。正式已有文件只允许与旧图备份哈希一致或与待写入 PNG 完全相同，避免覆盖未记录的新改动。输出严格 16×16 RGBA，最后从实际写入的正式 PNG 重读制作 `preview.png`，另写 `application.json` 记录哈希；已经应用过的目录拒绝重复写入。任何由预览工具添加的方格仅是查看底板，不会进入正式透明纹理；原图中绘制的棋盘则需在人工审查时排除。

没有 `node` 命令时，可在已有 Node 工具环境直接导入同一模块并调用导出的函数，无须安装依赖：

```javascript
const tool = await import('file:///D:/Programming/Minecraft/Dragonsurvival-Addon/Entropy%20Ice%20Dragon/art/food-review/release-0.20.20/review-png.mjs');
const report = await tool.main(['--review-dir', 'reviews/02', '--candidate']);
// 逐图审查之后才调用同一轮的应用模式：
// await tool.main(['--review-dir', 'reviews/02', '--candidate', '--apply']);
```

拼图顺序（5 列，从左至右）：晶序薄荷、凝霜蜜、回响冰髓、熵霜莓种子、金纹霜鳞酥、霜莓冰酿鱼、回响冰髓羹、双相霜心盏、熵乱晶糖、熵冰龙佳肴、熵霜莓株阶段 0、1、2、3。
