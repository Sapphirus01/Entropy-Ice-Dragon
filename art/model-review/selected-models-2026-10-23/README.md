# 当前选定组合 · 2026-10-23

按用户本轮选择：**熵乱冰锥和四款熵冰鳞恢复为上一版，普通冰锥、熵序冰弹与碎片保留新版。** 已应用到正式资源。

- [当前组合 PNG](preview.png)
- [可旋转预览](preview.html)
- [选择及文件哈希](manifest.json)
- [恢复与保留核对报告](inspection.json)

| 模型 | 选用版本 | 可编辑源 |
| --- | --- | --- |
| 普通熵冰锥 | 本轮重建版 | [model.bbmodel](../reference-rebuild-2026-10-23/models/entropy_icicle/model.bbmodel) |
| 熵乱冰锥 | 上一版 | [model.bbmodel](../reference-refinement-2026-10-23/models/entropy_chaos_icicle/model.bbmodel) |
| 熵序冰弹 | 本轮重建版 | [model.bbmodel](../reference-rebuild-2026-10-23/models/entropy_order_missile/model.bbmodel) |
| 熵冰碎片 | 本轮重建版 | [model.bbmodel](../reference-rebuild-2026-10-23/models/entropy_order_fragment/model.bbmodel) |
| 鳞片 · 蓝晶金纹 | 上一版 | [model.bbmodel](../reference-refinement-2026-10-23/models/entropy_ice_scale/model.bbmodel) |
| 鳞片 · 霜银虹彩 | 上一版 | [model.bbmodel](../reference-refinement-2026-10-23/models/entropy_ice_scale_opal/model.bbmodel) |
| 鳞片 · 紫晶星辉 | 上一版 | [model.bbmodel](../reference-refinement-2026-10-23/models/entropy_ice_scale_astral/model.bbmodel) |
| 鳞片 · 青碧极光 | 上一版 | [model.bbmodel](../reference-refinement-2026-10-23/models/entropy_ice_scale_aurora/model.bbmodel) |

这里的上一版为 `reference-refinement-2026-10-23`；本轮重建版为 `reference-rebuild-2026-10-23`。历史目录的模型、材质和预览完整保留，本目录是当前八件组合的清单。不要直接运行任一历史目录的全量导出覆盖这套混合选择。

本次直接复制经 SHA-256 验证的旧资源，没有重新生成模型或编码贴图。修改了 16 个正式文件：

- `models/mesh/`：熵乱冰锥及四款鳞片的 5 个 `_solid.obj`。
- `textures/item/`：上述五件的 5 张图集及 5 张 `_particle.png`。
- `textures/entity/entropy_icicle/entropy_chaos_icicle.png`。

替换前的新版资源保存在 [before/](before/)。其余资源、模型映射、Java、四款鳞片随机选款及版本配置保持本轮开始时的状态；未提交或推送。

检查确认 45 个运行时文件与各自所选版本的记录一致，八个可编辑源匹配各自的原始哈希，其他 838 个已记录的源码／根目录文件保持不变。预览读取实际 OBJ 与 PNG；未启动 Blockbench GUI、浏览器或游戏，未运行构建和项目测试。

请在 IntelliJ IDEA 启动客户端后，确认熵乱冰锥及四款鳞片的外观已恢复，并检查连续施放时四款随机显示正常。`render-models.mjs` 只刷新当前组合预览，`inspect-selection.mjs` 只检查文件与哈希；`select-models.mjs` 是已执行的一次性恢复记录，拒绝覆盖已有清单和备份。
