# Sapphirus 熵冰龙 · 五件重设计候选

按已确认的方向制作：深钴蓝主体、冰青晶棱、紫色内芯，少量金色只出现在熵冰鳞。沿用项目现有尺寸预算与渲染缩放信息，以可编辑方块几何和 32×32 像素纹理表现晶面、断口与鳞纹。

## 先看效果

- [实际模型 PNG 总览](preview.png)：五件模型、冰弹晶芯、鳞面近景和鳞片背面。
- [可旋转预览](preview.html)：用浏览器打开本地文件，拖动旋转、滚轮缩放，也可切换正反面与侧面。模型数据和纹理已内嵌，无需服务器或联网。
- [SVG 总览](preview.svg)：与 PNG 使用同一组实际几何、UV 和材质。
- [像素材质一览](materials/texture-sheet.png) · [参考来源和尺寸依据](reference-notes.md)

![五件实际候选模型](preview.png)

## 可编辑模型

| 候选 | 这版的形体重点 | Blockbench 文件 | 部件数 |
| --- | --- | --- | ---: |
| 普通熵冰锥 | 紧致长晶刃，钴蓝晶面与细青棱，局部紫芯 | [打开模型](entropy_icicle/model.bbmodel) | 15 |
| 熵乱冰锥 | 更细长、晶刃错开，紫芯露出更多 | [打开模型](entropy_chaos_icicle/model.bbmodel) | 16 |
| 熵序冰弹 | 成对晶瓣包住核心，局部半透明晶窗 | [打开模型](entropy_order_missile/model.bbmodel) | 15 |
| 熵序碎片 | 薄晶残片、短端断口、不等长晶刃 | [打开模型](entropy_order_fragment/model.bbmodel) | 10 |
| 熵冰鳞 | 填实叶形鳞面，叠鳞纹、分段青脊、紫刻痕与金色接点 | [打开模型](entropy_ice_scale/model.bbmodel) | 18 |

每个模型目录还包含 `plan.json` 和 `notes.md`，记录部件、尺寸、主轴、UV、参考推断及后续导出注意事项。模型使用通用 Blockbench 格式，纹理同时保存为嵌入 PNG 和相对文件路径，可独立打开或修改。

## 材质与再编辑

`materials/` 下的六张原尺寸 PNG 分别为 `ice`（冰体）、`edge`（晶棱）、`core`（紫芯）、`scale`（鳞面）、`gold`（金色接点）、`glass`（局部晶窗）。使用离散色阶和固定像素簇；细节绑定在实际面 UV 上。仅晶窗有半透明像素，其余材质不透明。旋转晶面的 UV 独立安排，未承诺各面纹路完全连续或没有拉伸。

保留三份无需额外包的 Node 创作源文件：`generate-textures.mjs`、`generate-models.mjs`、`render-preview.mjs`。按此顺序运行会重写本目录的对应材质、模型和预览；直接在 Blockbench 中改过模型后，仅运行 `render-preview.mjs` 可读取当前 `.bbmodel` 更新预览。重新生成模型前应先保存手工修改。

`source-metadata.json` 保存原模型尺寸和渲染信息；`geometry.json`、`manifest.json` 与 `textures-manifest.json` 提供本轮几何和资源清单。模型生成无需依赖旧候选目录。

## 文件范围与验收边界

本轮只新增本目录：五组 `model.bbmodel` / `plan.json` / `notes.md`、六张材质和一张材质总览、三份预览、三份创作脚本、四份 JSON 清单及本说明与参考记录。旧候选和三份参考原文件保留；正式 `src` 资源、版本配置及其他用户修改均未接入或改写，未提交或推送。

预览由实际 `.bbmodel`、PNG 和逐面 UV 生成，采用最近邻采样与深度缓冲。静态图已用于检查轮廓与材质，但其正交镜头、光照与透明叠层不等同于游戏。网页交互、Blockbench GUI 和游戏内效果尚未人工验收。本轮未运行 Gradle、Java、Minecraft、构建或测试。

挑选时可先在 Blockbench 查看五件模型的各面、UV 和透明窗。选定并接入正式资源后，在 IntelliJ IDEA 中验证资源加载、冰弹飞行轴、碎片绕转、透明排序、手持展示以及各龙龄缩放。物品 JSON 与实体 Java/atlas 需要分别导出；当前 `.bbmodel` 不能直接覆盖运行时资源。熵乱投射物现有 renderer 已有宽度 ×0.82、长度 ×28/24，接入时须避免把候选已有比例再次相乘。
