# 模型材质调整 · 2026-10-22

按本次确认的方向，轻度降低颜色饱和感，并减少表面繁杂花纹，重点处理四款熵冰鳞。修改已同步到正式资源和可编辑模型。

[前后对照 PNG](comparison.png) · [离线对照 HTML](comparison.html) · [当前模型总览](../release-0.20.16/preview.png) · [当前可旋转预览](../release-0.20.16/preview.html) · [逐文件修改记录](revision.json)

对照图左侧为修改前、右侧为修改后。两侧读取同一份正式 OBJ 几何与 UV，分别使用修改前后的正式 PNG 图集；镜头、缩放、背景、光照一致。每幅附有 128 px 缩小观察图。

## 实际调整

| 模型 | 材质处理 |
| --- | --- |
| 熵冰锥 | 浅霜白、冰蓝轻度降色度，保留原来的明暗层次。 |
| 熵乱冰锥 | 深靛蓝、紫晶轻度降色度，继续与普通冰锥区分。 |
| 熵序冰弹与碎片 | 移除壳面重复的紫粉菱形徽纹，保留蓝色分面、冰青棱线和独立紫晶内芯。 |
| 蓝晶金纹鳞片 | 去掉多重亮色菱框、星点和绘制金脉，改为较柔和的宽蓝色晶面与一条低对比生长纹。 |
| 霜银虹彩鳞片 | 保留浅色上部、蓝色下部和淡紫肩部，减少框线和装饰。 |
| 紫晶星辉鳞片 | 保留上下紫色分区，抬起少量暗部，删去星点与密集纹样。 |
| 青碧极光鳞片 | 保留青色两翼、深色中部，移除侧面的白色花状图案，将宽晶面调得柔和一些。 |

所有颜色最后保留原 RGB 相对亮度灰轴色度的 88%：先计算 `L = 0.2126R + 0.7152G + 0.0722B`，再取 `round(L + 0.88 × (channel − L))`。这表示轻度降色度，不代表每张材质的平均 HSV 饱和度精确下降 12%。删去纹样还会改变各色的面积，因此对蓝色和青色鳞片另行调整了宽晶面的颜色，避免简化后反而更深、更浓。

鳞片纹样简化的幅度比冰锥更明显。原来的独立晶体、少量金色几何点缀和四款主色仍保留。

## 修改文件

- `../release-0.20.16/selected/<模型>/model.bbmodel`：8 个可编辑模型，仅替换内嵌纹理数据。
- `../release-0.20.16/selected/<模型>/materials/*.png`：42 张原生 32×32 材质。
- `../../../src/main/resources/assets/entropy_ice_dragon/textures/item/`：8 张图集与 8 张粒子纹理。
- `../../../src/main/resources/assets/entropy_ice_dragon/textures/entity/`：普通冰锥、熵乱冰锥和熵序冰弹的 3 张对应纹理。
- `../release-0.20.16/manifest.json`：更新材质哈希、可编辑模型哈希与修订说明；保留历史来源哈希。
- `../release-0.20.16/render-release.mjs` 与 `preview.png/svg/html`：更新当前材质预览和日期标题。
- `../release-0.20.16/export-runtime.mjs`：增加写入前保护，发现较新的材质修订时停止历史全量导出，避免恢复旧花纹。
- `../release-0.20.16/README.md` 与本目录：增加修订入口、对照图、制作脚本及备份说明。

70 个模型／材质／清单输出的完整路径和修改前后 SHA-256 见 [revision.json](revision.json) 的 `written_files`。预览、制作脚本和说明文档另列于上方。

模型尺寸、几何、UV、纹理绑定、alpha、OBJ/MTL、模型 JSON 路由、Java 行为和项目版本均未调整。四款鳞片的随机选择规则继续沿用现有实现。

## 可编辑来源与复现

当前可编辑模型在 [release-0.20.16/selected](../release-0.20.16/selected/)。`release-0.20.16` 是历史交付目录名，本次没有把项目版本改回 0.20.16。

修改前文件保存在 [before](before/)，保留仓库相对路径；`before/manifest.json` 是此次调整开始时的清单。原有 `release-0.20.16/source/selected` 和旧版 ZIP 继续作为历史来源保留。

在仓库根目录、已提供 Node.js 的终端中，下列命令用于重做这次材质修订和离线预览：

```powershell
node art/model-review/softened-materials-2026-10-22/revise-materials.mjs
node art/model-review/softened-materials-2026-10-22/render-comparison.mjs
node art/model-review/release-0.20.16/render-release.mjs
```

`revise-materials.mjs` 从不可变的 `before` 快照重新应用本次规则，仅输出纹理、内嵌纹理和材质清单，不会反复叠加降色度。若模型、纹理或几何资源在本次修订以外发生改动，脚本会拒绝覆盖，需要先核对这些改动；它不是任意手工改模的通用导出器。刷新预览不会触发该冲突保护。

历史 `export-runtime.mjs` 会重写完整模型资源，本次不使用它。它现在会在发现 `material_revision` 后于写入前停止。

## 已检查与待确认

已做离线、只读的资源核对：模型除内嵌 PNG 外的字段与修改前相同；原生 PNG 和内嵌 PNG 一致；图集及两像素边缘填充、粒子纹理、实体镜像、尺寸、alpha 和记录哈希对应。已查看 PNG 对照与总览。

未运行 Gradle、Java、Minecraft、构建或测试，也未做 Blockbench GUI 和 HTML 浏览器验收。预览不模拟游戏完整光照、龙龄缩放和透明排序。

请在 IntelliJ IDEA 启动客户端后重点观察：

1. 日间和暗处的两种冰锥，确认浅／深区分仍清楚，颜色没有灰成一团。
2. 飞行、落地与蓄力中的熵序冰弹，以及环绕碎片，确认删去徽纹后的壳面观感和透明晶窗。
3. 多次重新施放熵逆冰鳞，近看和正常视距查看四款鳞片，确认宽晶面仍有层次、装饰密度合适。
4. 碎鳞粒子的颜色与对应鳞片协调。蓄力阶段如仍显得特别亮，应单独核对现有光照渲染；本次仅调整材质。
