# 熵冰龙 · 浅色冰锥、深色熵乱与华丽晶纹候选

本轮保留用户截图中认可的两种冰锥搭配：普通熵冰锥使用上一轮 A「霜白冰蓝」，熵乱冰锥使用 B「靛蓝紫晶」。集中为熵序冰弹与熵冰鳞各重画四款配色，通过晶壳、晶芯、镶边和内嵌纹样增加层次。

## 看图与模型入口

- [实际模型总览 PNG](preview.png) · [SVG](preview.svg)
- [可旋转画廊](preview.html)：浏览器打开本地文件；同件四款共用镜头与取景，可旋转、切换视角和背景。
- [配色结构差异](palette-differences.md) · [详细数据](palette-differences.json)

| 方向 | 配色重点 | 熵序冰弹 | 熵冰鳞 |
| --- | --- | --- | --- |
| A · 蓝晶金纹 | 宝蓝、冰青与紫晶；金色纹样仅出现在鳞片 | [模型](royal/entropy_order_missile/model.bbmodel) | [模型](royal/entropy_ice_scale/model.bbmodel) |
| B · 霜银虹彩 | 霜银与湖蓝大面，丁香和粉紫局部镶纹 | [模型](opal/entropy_order_missile/model.bbmodel) | [模型](opal/entropy_ice_scale/model.bbmodel) |
| C · 紫晶星辉 | 暗靛紫衬出薰衣草晶面、青白短纹与玫紫核 | [模型](astral/entropy_order_missile/model.bbmodel) | [模型](astral/entropy_ice_scale/model.bbmodel) |
| D · 青碧极光 | 深海蓝中部、孔雀青侧面、月白与粉紫点缀 | [模型](aurora/entropy_order_missile/model.bbmodel) | [模型](aurora/entropy_ice_scale/model.bbmodel) |

保留的冰锥： [普通熵冰锥 · 浅霜白冰蓝](locked/entropy_icicle/model.bbmodel) · [熵乱冰锥 · 深靛蓝紫晶](locked/entropy_chaos_icicle/model.bbmodel)。这两件只调整外部材质的文件路径，几何、UV 和内嵌像素保持原样，记录见 [保留说明](retained-icicles.json)。

![实际模型总览](preview.png)

## 与上一轮的区别

冰弹为壳瓣、内核、亮棱和晶窗分别组织纹理，颜色随部件职责分配，减少所有面重复一张大色块造成的单调。鳞片以整片图案安排中脊、晶纹和局部金脉，正面、背面、侧边与覆片各有纹理，金色保持局部使用。

新候选使用原生 32×32 像素和离散色阶。尺寸、轮廓、旋转、飞行轴和渲染缩放信息沿用现有候选，新增纹样不增加几何复杂度。每件模型旁有 `plan.json`、`notes.md`、`metadata.json` 和 `materials/`，纹理同时内嵌在 `.bbmodel` 中。

## 差异要求

此前“任意两款配色结构差异至少 20%”继续用于四款新冰弹和四款新鳞片；固定保留的冰锥不参与比较。

沿用上轮明确的明暗布局指标：相同几何、UV、透明度、镜头和取景下，实际模型可见像素的 CIELAB 明度跨暗/中/浅档位，且差值至少 15，才计为变化。背景及单纯同明度换色相不计。每件汇总六个固定视角，每对方案取冰弹、鳞片中的最低比例。这个可复算指标用于约束方案区分度，不代表通用美感分数。

本次最终六对最低值依次为 47.25%、33.25%、35.34%、52.55%、23.69%、60.52%，均达到 20%。详细顺序及两件分项见差异报告。

## 新增文件与再编辑

全部新增在本目录，旧候选、参考原图、正式资源及既有代码修改均保留。

- `royal/`、`opal/`、`astral/`、`aurora/`：各含冰弹和鳞片的模型、计划、说明、像素材质、元数据及方案清单。
- `scale-texture-studies.png`、`scale-texture-studies-large.png`：四款鳞片原生纹理及最近邻放大对照；各鳞片目录另有 `materials/texture-sheet.png`。
- `locked/`：保留的两件冰锥和对应材质。
- `source/`：共同几何、两件冰锥原始快照、保留前的旧候选文件指纹。
- `generate-missiles.mjs`、`generate-scales.mjs`、`assemble-candidates.mjs`：创作与整理源文件。
- `preview-core.mjs`、`render-gallery.mjs`、`preview.html`、`preview.png`、`preview.svg`：实际模型预览源与成果。
- `measure-palette-structure.mjs`、`palette-differences.json`、`palette-differences.md`：差异计算源与结果。
- `variants.json`、`retained-icicles.json`、本 `README.md`：索引和交付说明。

重新生成顺序：两个 `generate-*.mjs` → `assemble-candidates.mjs` → `measure-palette-structure.mjs` → `render-gallery.mjs`。它们会重写本目录对应产物，手工修改模型前应另存副本。各创作源使用本目录输入快照，不修改旧候选。

本轮未接入正式资源、未提交或推送；未运行 Gradle、Java、Minecraft、构建或项目测试。静态模型预览与配色测量不等同于 Blockbench、网页交互或游戏验收。选定接入后，请在 IntelliJ IDEA 中检查资源加载、透明排序、飞行轴、手持展示和不同龙龄缩放。
