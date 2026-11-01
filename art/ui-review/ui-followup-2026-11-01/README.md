# 熵冰龙界面补充 · 2026-11-01

[素材预览](preview.png)为实际打包像素的离线放大图，不是游戏截图。[修改清单](delivery.json)记录本轮目标与 SHA256；[修改前备份](before.zip)包含修改前的当前工作区文件，而非旧 Git 版本。原始美术文件未改动，来源副本保存在 `sources/`。

## 已接入内容

| 内容 | 来源与接入方式 |
| --- | --- |
| 小龙体型图标 | `小龙.png`，五种熵冰龙体型共用。去掉完全透明边距，保留原始25×25有效像素，适配原生32×104四状态图集。种族详情和编辑器使用 data map；补齐皮肤菜单遗漏的种族路由。其他种族图标不改。 |
| 熵蚀冰核缺陷图标 | `Ui大礼包/熵蚀冰核 .png`直接复制至 GUI sprite，加入本种族缺陷 tag。使用 Dragon Survival 的 informational 空操作类型，只展示现有侵蚀机制的中英说明；不新增伤害或 Buff。 |
| 饥饿和饱和度 | 根目录五张9×9原图放入原生食物图集，覆盖普通／饥饿状态／苹果皮饥饿预览及三档饱和度槽位；同步更换食物提示实际使用的两个字体图标。 |
| 三相魔力条 | `魔力条 成长条/`中的蓝白、蓝、紫和耗尽素材。按实际同步熵值 `<8`／`8–<14`／`≥14`逐帧选择资源，不受料理的吐息锁相影响。完整9×9、预留7×7、恢复5×5、耗尽5×5；居中补透明边至9×9。 |

只有一张小龙源图，因此普通／悬停／选中／锁定的图集内容相同；原按钮背景和提示仍按原逻辑工作。没有提供独立空饥饿图，空格保留整格图的 RGB 和轮廓、透明度乘0.25。饥饿效果与普通饥饿采用同一组新素材；苹果皮的3/4饱和度沿用上游映射到整格。没有新增粒子或重绘颜色。

魔力条仅替换贴图选择，原有数量、位置、预留槽、恢复闪烁和消耗逻辑不变。三种颜色分段切换，不额外插值混色。

## 修改文件

- Java（新增）：`EntropyManaSprites.java`、`MagicHudManaSpritesMixin.java`、`DragonBodyIconMixin.java`。
- 注册／配置：客户端 Mixin 列表、熵冰龙种族 `mana_sprites`、`dragon_body/body_icons.json`、本种族缺陷 tag。
- 缺陷定义：新增 `data/entropy_ice_dragon/dragonsurvival/dragon_penalty/entropy_corroded_core.json`，及 `zh_cn.json`／`en_us.json` 的两条说明。
- PNG：12张三相魔力贴图、1张小龙图集、1张缺陷图标、现有食物图集和食物提示图集。
- 根 README 增加本记录入口；`docs/superpowers/plans/2026-11-01-ui-followup.md`记录范围和完成情况。

完整相对路径与哈希见 `delivery.json`。已有文件共9份备份（包含 README）；新增文件没有虚构“旧版”。如需回退，应先检查之后是否有新修改，再按清单逐个恢复；本目录不会自动执行覆盖或删除。

## 检查记录和限制

- 实际依赖：Dragon Survival 2.0.51，CurseMaven 7296733；SHA256 `b16904b6f5cc4acdd6bc96fedf9fa3a1c88575c67305d7cf6898c322676305fd`。
- 用 Python 只读解析该 JAR 的 JSON、class 常量池及字节码，确认 Mixin 精确方法描述、字段可见性、魔力资源表达式唯一调用、FoodBar 和 AppleSkin 的 UV 偏移、informational 惩罚空操作及 trigger schema。未使用 Java/javap。
- [图标与缺陷溯源](icon-penalty-implementation.json)、[魔力溯源](mana-implementation.json)、[食物溯源](food-implementation.json)、[食物接口证据](food-binary-audit.json)。
- `inspection.json`记录资源／备份一致性；已人工查看 `preview.png`，并由另一代理独立检查新 Mixin、资源映射与逐像素一致性。此类检查不能证明 Minecraft 的实际加载及显示。
- 按项目规则未运行 Gradle、Java、构建、测试或游戏；未改版本和用户的 `gradle.properties`，未执行 Git 写操作。

## IntelliJ IDEA 验收

1. 编译并启动客户端，确认两个新 Mixin 成功应用；重载资源／进入世界无缺失纹理或数据包错误。
2. 熵冰龙种族详情左下、编辑器与皮肤界面的五种体型按钮均为新小龙；检查悬停、选中、锁定及说明。切到其他龙种确认其图标保持原样。
3. 缺陷栏有“熵蚀冰核”及说明，旧缺陷仍在；侵蚀机制未重复触发。
4. 生存模式检查满格、半格、空格、饥饿效果和食物提示；安装 AppleSkin 时检查少量／半格／整格饱和度及进食预览。未安装 AppleSkin 时仍使用普通饥饿条，附属不新增该依赖。
5. 熵值跨过8和14时魔力颜色分别切换；检查满魔、预留、恢复闪烁、耗尽和多行显示。其他龙种仍使用自身资源。料理锁相只影响吐息，不冻结魔力颜色。
6. 在不同 GUI 缩放倍率、窗口尺寸和中英语言下确认图标比例及提示框可读性。
