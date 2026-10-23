# 图2参照细化版 · 2026-10-23

依据本轮用户给出的第二张「Balanced Design」概念图，再次修订八件实际模型，并将资源写入项目工作区。重点是贴近参考中独立交叠的晶片、宽窄变化的亮脊和深浅分明的甲面，同时把熵乱冰锥略微压暗、偏紫。

- [本版实际模型总览](preview.png) / [SVG](preview.svg)
- [可旋转模型预览](preview.html)：每件模型独立旋转、缩放，并有参考视角、正面、背面、侧面按钮。
- [上一版与本版同视角对照](comparison.html) / [对照 PNG](comparison.png)
- [用户指定的图2](approved-reference.png)
- [上一版完整目录](../voxel-match-2026-10-23/README.md)

所有模型预览都读取实际导出的 OBJ 顶点、逐顶点 UV 和 PNG 图集。对照两侧使用同一相机、倍率、背景与离线方向光；旧模型读取本目录的不可变备份，不会随正式资源替换而变成新模型。

## 造型与配色修改

| 模型 | 相对上一版的调整 |
| --- | --- |
| 熵冰锥 | 把浅霜色放到实际切削面，保留蓝色大体面、逐级尖端、浅冰根部和短金颈环。转动时亮刃仍随真实表面变化。 |
| 熵乱冰锥 | 后端逐级收窄；主体从 `#253ca9` 调为 `#2d2e91`，上层晶片从 `#344ebc` 调为 `#3d3da9`。整体略暗、偏靛紫，保留紫裂隙与少量青蓝刃口。 |
| 熵序冰弹 | 加厚箭镞腹部，横向削薄外缘，让两侧晶片沿前后方向收束；缩短金颈环，紫芯改为短梭形，并提高中段以减少遮挡。 |
| 熵冰碎片 | 细化刃口横向、纵向台阶，把青色集中在窄切削边，保留蓝色大面和后缘少量紫色。 |
| 四款熵冰鳞 | 上下两组甲片沿斜线交叠；背面浅拱，把更多厚度留给正面肩甲及高脊。加宽中央青色晶面与紫芯，金色肩饰沿斜线嵌入。蓝晶与青碧款以连续深色内甲面衬托较亮外肩。 |

细化不是增加表面花纹：主要变化来自真实晶片高度、覆盖关系和材质区域。仍使用不透明像素材质，没有加入透明晶窗、光滑渐变或后期泛光。概念图未展示的隐藏面是在原尺寸包络内补全的；没有把这次实现称为逐像素复刻。

## 可编辑源与实际修改文件

当前工作源为本目录下 `models/<asset>/model.bbmodel`，同目录有 `plan.json`、`notes.md`、十张 `materials/*.png`。八个资源名：

```text
entropy_icicle
entropy_chaos_icicle
entropy_order_missile
entropy_order_fragment
entropy_ice_scale
entropy_ice_scale_opal
entropy_ice_scale_astral
entropy_ice_scale_aurora
```

相对本轮开始时，正式资源实际变化 **11 个文件**：

1. `src/main/resources/assets/entropy_ice_dragon/models/mesh/` 中上述八件资源的 `<asset>_solid.obj`。
2. `src/main/resources/assets/entropy_ice_dragon/textures/item/entropy_chaos_icicle.png`。
3. 同目录 `entropy_chaos_icicle_particle.png`。
4. `src/main/resources/assets/entropy_ice_dragon/textures/entity/entropy_icicle/entropy_chaos_icicle.png`。

本轮形体与色区调整主要通过几何及各面材质绑定实现，所以其余七套图集像素与上一版相同。导出共记录 45 个目标；其中 34 个文件保持字节一致，包括全部 MTL 和 item/entity JSON。原有显示变换、资源 ID、覆盖顺序和加载器契约保留。

45 个目标的替换前文件保存在 [before/](before/)，相对路径与仓库一致；[manifest.json](manifest.json) 保存对应 SHA-256。上一版源文件和预览完整保留。本轮基线中其余 **3,001 个文件**哈希核对不变，包括 Java、皮肤修改、版本配置和历史候选。项目版本仍为 **0.20.22**，没有提交或推送。

## 尺寸和游戏映射

沿用批准尺寸包络、朝向及枢轴。以下是实际几何占用，单位为 Blockbench 单位：

| 模型 | 实际 X × Y × Z | 已批准包络 |
| --- | --- | --- |
| 普通冰锥 | 4.4 × 24 × 4.4 | 4.4 × 24 × 4.4 |
| 熵乱冰锥 | 3.608 × 28 × 3.093 | 3.608 × 28 × 3.608 |
| 熵序冰弹 | 8 × 5.176 × 18.5 | 8 × 8 × 18.5 |
| 熵冰碎片 | 6 × 11 × 2.7 | 7.778 × 11 × 7.778 |
| 四款鳞片 | 16.5 × 21.5 × 2.7 | 16.5 × 21.5 × 2.7 |

四款鳞片仍对应 CustomModelData `1 / 3 / 4 / 5`，碎片仍为 `2`。原来的每次施放随机选款、同次保持一致等 Java 行为没有改动。蓄力渲染原有的 `FULL_BRIGHT` 也没有修改。

## 静态检查和性能边界

- 八个 `.bbmodel` 的文件结构检查通过，零错误、零警告；内嵌贴图与外部 PNG 一致。
- 八件模型都是单一面连通实体，包括细尖端。占用检查未发现重叠、缺失边界、重复或内部表面；法线和绕序朝外。
- OBJ 顶点、逐顶点 UV 和法线与原生几何对应；图集逐像素保留原材质。正式资源与暂存导出、备份哈希一致。
- 四款配色沿用此前六视角明度分区口径，最小差异 **22.39%**，达到先前至少 20% 的约束。这只是项目内配色分区指标，不代表风格相似度。
- 已制作每件模型的十二角度转台，以及 64/128 像素的小尺寸图，见 [views/](views/)。

本版 3,082 个可编辑长方体经内部面剔除及兼容 UV 合并，得到 **8,679 个外表面四边形**，上一版为 3,269 个。鳞片每件约 1,808–1,870 面，约为上一版的 3.3–3.46 倍；八件 OBJ 合计约 2.99 MB。增量主要来自鳞片更细的斜向甲片和体积变化，游戏中大量实例的实际性能尚未测量，不能据面数推断帧率变化。

检查记录：[资源与基线](inspection.json)、[方块外表面](cuboid-surface-inspection.json)、[独立暂存导出解析](staged-export-inspection.json)、[Blockbench 文件结构](blockbench-schema-check.json)、[交付文件与报告哈希核对](delivery-inspection.json)。

未运行 Gradle、Java、构建、项目测试或 Minecraft；也未通过 Blockbench 界面或浏览器进行交互验收。预览是离线资源渲染，不是游戏截图。

请在 **IntelliJ IDEA** 中启动客户端后确认：资源加载无错误；冰锥、冰弹、蓄力碎片朝向和尺寸正确；四种鳞片都可见，重登录后外观符合既有规则；白天、阴影和夜间的颜色；多枚鳞片同时环绕时的流畅度。

## 后续编辑入口

后续使用本目录，旧目录里的导出脚本对应历史版本。

1. `author-models.mjs` 保存本版结构和配色参数。重新运行会覆盖本目录八个原生模型及材质；人工编辑前请另存副本。
2. `export-runtime.mjs --stage` 只写隔离的 `stage/`。
3. `render-models.mjs --stage` 和 `inspect-artwork.mjs --stage` 用于暂存资源预览及静态检查。
4. `export-runtime.mjs` 写入正式资源，保留首次备份；发现不属于上次导出的外部修改会停止覆盖。
5. `render-views.mjs` 生成正式资源预览与小尺寸视图；`render-comparison.mjs` 从备份及正式资源生成新旧对照。

这些是原生美术源、资源导出和静态检查脚本，未安装依赖，也不调用 Gradle 或游戏数据生成任务。
