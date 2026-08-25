# 熵冰龙 UI 正式采用归档

本归档记录从 `art/ui-review` 四套审阅候选中正式接入游戏资源的版本。基线提交为 `a87bcae`，目标环境为 Minecraft 1.21.1、NeoForge 21.1.218、Dragon Survival 2.0.51。

## 采用规则

- 默认家族：C `style_c_temporal`。
- 熵衡之律：B `style_b_crystal`。
- 熵乱冰息：C `style_c_temporal`。
- 熵核凝冰：A `style_a_official`。
- 熵冰魔法：C `style_c_temporal`。
- 熵逆冰鳞：C `style_c_temporal`。
- 熵蚀冰核：B `style_b_crystal`，已获选但当前没有诚实的 Dragon Survival 2.0.51 UI 消费入口，因此仅保存于 `deferred_no_consumer`，未伪装成其他能力或状态图标。

## 已接入

- 23 个能力家族，共 94 张 `32x32` 等级图标。
- 10 张可见 MobEffect 图标，共 10 张 `18x18` PNG。
- 魔力四态、成长点两态、成长箭头四态、食物图集和食物提示图集，共 12 张 PNG。
- 物种主色/副色改为 `#43D8F4` / `#3F2970`。
- 新增 addon-owned 食物提示字体，未覆盖 Dragon Survival 的全局字体资源。

## 明确排除

- 祭坛/物种选择立绘 `altar_banner`。
- 施法条 `ability_bar`。
- Dragon Soul。
- 含龙的非技能阶段头像。

这些字段仍沿用原项目中的 Dragon Survival 洞穴龙资源，没有安装本轮候选。现有两张熵值/熵冰 HUD 已获认可，保持原文件不变。

`selected_sources` 保存所有正式采用图的原始审阅文件名；`all_candidate_assets.sha256` 对整个候选区及联系表建立 SHA-256 索引，因此未采用稿也能被完整追踪，原文件继续保存在 `art/ui-review/style_*` 与 `art/ui-review/contact_sheets`。

