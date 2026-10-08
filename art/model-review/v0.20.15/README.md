# v0.20.15 资源重绘

## 范围与源文件

- 15 种食物：实际 16×16 RGBA PNG，透明背景，硬像素边缘，每张最多 12 种不透明颜色。食物效果、配方和名称不变。
- `entropy_ice_scale/model.bbmodel`：23 个命名方块部件，宽叶形外缘、分层鳞面与凸起中脊；尺寸 16.5×21.5×2.7 单位。
- `entropy_icicle/model.bbmodel`：16 个部件，八段渐细主轴、四道低矮后掠晶棱和四条细脊；长 24 单位。
- `entropy_chaos_icicle/model.bbmodel`：相同结构族，长 28 单位、横截面缩至普通款的约 82%。
- 每个模型目录内保留 `plan.json`、`notes.md` 和 `textures/material.png`。物品模型沿 +Y；飞行实体沿 +Z。
- 物品与飞行模型均使用细化后的蓝色/紫色晶体材质；材质仍为半透明。鳞片与冰锥的 `fixed` 展示变换未改，GUI 单独缩放以避免新长模型挤出格子。

鳞片旧模型的旋转后宽高约为 13.218×17.174；新模型宽高比约为 1.248×1.252。尺寸由用户确认，均不包括角色成长缩放。冰锥未改变实体碰撞箱、伤害、发射方向、成长缩放或绕转逻辑。

## Skill 与来源

使用 [blockbench-model-bridge](https://github.com/wu-xiao-ya/codex-skill-blockbench-model-bridge)，已安装于本机 `skills/blockbench-model-bridge`。选用依据：有明确的尺寸输入规则、命名 cube plan、可编辑 `.bbmodel` 转换器及独立结构检查器，适合本项目的文件工作流。没有安装额外项目依赖或 Blockbench 插件。

按该 skill 完成尺寸确认、分件、UV、源文件生成与结构检查。当前没有可连接的 Blockbench UI；用户明确同意本轮以静态检查接入，保留源文件供手动验收。**未在 Blockbench 中打开验收，未运行 Gradle、Java、Minecraft 或游戏测试。**

原版 1.21.1 本地客户端 JAR 中的甜浆果、曲奇、南瓜派、兔肉煲等仅用作像素密度和明暗结构参考，没有复制进模组或本目录。食物与模型材质由内置 imagegen 单独重绘；食物经最近邻采样、二值透明度处理和最多 12 色量化，非平滑缩图。原始生成文件仍保留在本机 imagegen 输出目录。

## 预览与检查

- `food-icons-preview.png`：每张食物的 8 倍最近邻放大图和 1 倍图。
- `models-preview.png`：从真实 cube plan 和 UV 计算的正面/斜视预览，统一几何比例。为便于查看轮廓，预览将材质按不透明处理；不是 Blockbench 或游戏截图，不能证明半透明排序正确。
- `prepare-food-icons.ps1`：将 `food-generation.json` 中记录的原始图落成资源并生成图表；只作机械采样，不绘制图案。
- `inspect-models.ps1`：检查实际旋转后的尺寸、UV 范围并输出模型预览。
- `prepare-materials.ps1`：将生成材质最近邻采样为 32×32，使用 216/255 透明度，派生两张 64×64 实体贴图；运行后需更新 `.bbmodel` 内嵌纹理。
- `validate-assets.ps1`：只读检查资源规格、源文件/导出一致性、模型覆盖关系和纹理路径。
- `static-check-report.json`：本轮检查结果，三份模型结构检查及 15 张食物规格检查通过；游戏和 Blockbench UI 验收未运行。

食物生成主提示词见 `prompts.md`，各食物 subject 与原始输出路径见 `food-generation.json`；材质提示词见 `material-generation.json`。

## IntelliJ IDEA / Blockbench 验收

1. 在 Blockbench 打开三份 `.bbmodel`，检查六面、纹理、薄边以及源文件是否能继续编辑。
2. 由 IntelliJ IDEA 构建并启动客户端，确认没有模型/贴图加载错误。
3. 在物品栏、快捷栏、手持和掉落状态检查全部 15 种食物与三种模型，观察小图辨识度和 GUI 裁切。
4. 比较不同成长阶段的鳞片、普通/熵乱冰锥绕转与发射外观；检查正反面、俯仰朝向、半透明重叠和光影下可见性。
5. 用资源重载确认新增材质生效，核对战斗判定与食物功能没有变化。
