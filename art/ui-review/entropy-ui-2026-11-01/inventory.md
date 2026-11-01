# 熵冰龙 UI 源图审计

- 源目录：`C:\Users\Administrator\Desktop\Assets\Entropy Ice Dragon`
- 读取时间（UTC）：`2026-11-01T07:58:30.099161+00:00`
- 只读源目录；仅在本审计目录写入清单、脚本和预览联系表。未修改生产资源。
- 本目录是一次读取快照；源目录在协作期间可能变化，最终导入前应重新核对路径、mtime 和 SHA-256。

## 结论

- 源目录包含 137 个散装 PNG 和 3 个 ZIP；ZIP 内共 130 个 PNG，无目录条目或其他文件。合计 267 个 PNG 来源记录。
- 按文件字节 SHA-256 去重后为 136 张图；按尺寸与 RGBA 像素去重同为 136 张图。
- 3 个 ZIP 的所有条目都已有完全相同的散装解压文件。
- `Ui大礼包/自然熵变.png` 与 `Ui大礼包/自然熵变 1级.png` 为完全相同文件；各自 ZIP 版本也一致。
- 已逐张查看联系表覆盖的全部 136 张不同图像，另直接查看了 `法条.png` 和新增的 `抉择…….png`。后者为 49×294 的全不透明 RGBA 竖向立绘图集，包含彩色及灰色龙图；具体帧高和 UV 映射应在项目侧核对。
- 当前范围内有：1 张选择立绘图集、4 张成长阶段头、1 张灵魂容器、1 张施法条框、15 张 Buff、6 张成长条组件，共 28 张不同图。技能图标 98 张和魔力块 10 张只盘点，不纳入替换。

## 范围内视觉说明

| 类别 | 数量 | 尺寸 | 观察与限制 |
|---|---:|---|---|
| 选择立绘图集 | 1 | 49×294 | 全不透明 RGBA，含彩色与灰色龙图及星点底色；需结合项目 UV 确认布局 |
| 成长头 | 4 | 22×22 | 白色描边的蓝色龙头；按一二三四级增加冰光。一级与二级视觉接近但哈希不同 |
| 灵魂容器 | 1 | 16×16 | 蓝色与金色龙头物品图标 |
| 施法条 | 1 | 197×46 | 灰黑龙纹横框，中央徽记和下方轨道；未提供独立彩色填充图 |
| Buff | 15 | 16×16 | 青蓝紫像素状态符号；项目侧仍须核对效果注册名 |
| 成长条 | 6 | 两端9×14；中段7×16 | 彩色及灰色左右端、中段各一；白色外轮廓是原图不透明像素 |

## ZIP 清单

| 压缩包 | 条目数 | SHA-256 |
|---|---:|---|
| Buff图标.zip | 15 | `cf5756a80ebb0f8132597a79132f448bd70f407634bbc6e5ed383c0cadd8c47b` |
| Ui大礼包.zip | 99 | `6ebfe4972a03cc34ae9a3e7a640f337a4274b3d65aeae1ba8dffbf16041c9ed8` |
| 魔力条 成长条.zip | 16 | `644270f2e1c530a27276431e2821a0a71efc6fd08f7cf182c5c9d07c88467305` |

完整 ZIP 条目、原始 ZIP 文件名、编码修正名、CRC、时间与来源 ID 均见 `inventory.json` 的 `archives`。ZIP 以非 UTF-8 标记存储的中文名按 CP437→GBK 还原，不修改原包。

## 联系表与来源 ID

联系表仅作最近邻放大展示，透明背景使用棋盘格；没有更改任何源图像素。所有联系表中的来源 ID 均可在 JSON 的 `records` 中查询。

### contact-requested-01.png

![](contact-requested-01.png)

S001, S002, S003, S004, S005, S006, S007, S008, S009, S010, S011, S012, S013, S014, S015, S229, S230, S231, S232, S233, S234, S235, S236, S237, S238, S239, S240, S241

### contact-mana-out-of-scope-01.png

![](contact-mana-out-of-scope-01.png)

S242, S243, S244, S245, S246, S247, S248, S249, S250, S251

### contact-skills-out-of-scope-01.png

![](contact-skills-out-of-scope-01.png)

S031, S032, S033, S034, S035, S036, S037, S038, S039, S040, S041, S042, S043, S044, S045, S046, S047, S048, S049, S051, S052, S053, S054, S055, S056, S057, S058, S059, S060, S061

### contact-skills-out-of-scope-02.png

![](contact-skills-out-of-scope-02.png)

S062, S063, S064, S065, S066, S067, S068, S069, S070, S071, S072, S073, S074, S075, S076, S077, S078, S079, S080, S081, S082, S083, S084, S085, S086, S087, S088, S089, S090, S091

### contact-skills-out-of-scope-03.png

![](contact-skills-out-of-scope-03.png)

S092, S093, S094, S095, S096, S097, S098, S099, S100, S101, S102, S103, S104, S105, S106, S107, S108, S109, S110, S111, S112, S113, S114, S115, S116, S117, S118, S119, S120, S121

### contact-skills-out-of-scope-04.png

![](contact-skills-out-of-scope-04.png)

S122, S123, S124, S125, S126, S127, S128, S129

### contact-selection-portrait-full.png

![](contact-selection-portrait-full.png)

S233

## 全部不同图像

下表以首次读到的来源作为代表（排序使 ZIP 可能先于散装图）。`别名数` 包括代表自身。所有来源的完整 SHA-256、mtime、尺寸、RGBA 模式、透明/半透明/不透明像素计数及非透明包围盒均记录在 JSON；此表不省略任何不同图像。

| ID | 分类 | 代表来源 | 尺寸 | α范围 | 半透明像素 | 别名数 | SHA-256 |
|---|---|---|---|---|---:|---|
| S001 | buff_icon | Buff图标.zip :: 时序加速 Buff.png | 16×16 RGBA | 0–255 | 87 | 2 | `491fd690920fb9fbf6bda6492022c14839ede7bc49eae6d14838cdc1202c9f16` |
| S002 | buff_icon | Buff图标.zip :: 风暴 Buff.png | 16×16 RGBA | 0–255 | 0 | 2 | `d78cea8da203b6533d3f8f682c3f843f20d8d101ae87f6540497d91ced93826c` |
| S003 | buff_icon | Buff图标.zip :: 冰鳞 Buff.png | 16×16 RGBA | 0–255 | 0 | 2 | `3184f1784a811fff4c10459925d7fec5741c1fc0907ff7a2d13608335347e300` |
| S004 | buff_icon | Buff图标.zip :: 化身 Buff.png | 16×16 RGBA | 0–255 | 0 | 2 | `a38005b1e0e3dc40925a229c2e68ee479e6c27de850c5f8c2c4a96dc5127dafd` |
| S005 | buff_icon | Buff图标.zip :: 时线 Buff.png | 16×16 RGBA | 0–255 | 0 | 2 | `0368b749c658e14be20ed749d12c7f4a1ac1c9610c6fa8179047d4315a47c9ff` |
| S006 | buff_icon | Buff图标.zip :: 熵增领域 buff.png | 16×16 RGBA | 0–255 | 36 | 2 | `4ac8b988d0e9a9afb48a23c60a3da5cfb78c4a418f24bc1a9c36ab8b40665490` |
| S007 | buff_icon | Buff图标.zip :: 熵减领域 buff.png | 16×16 RGBA | 0–255 | 41 | 2 | `d0487883e803be7bb189b30d9033f12e35b7afccbbee1f3eca42272fe96b2b8f` |
| S008 | buff_icon | Buff图标.zip :: 熵冰 buff.png | 16×16 RGBA | 0–255 | 0 | 2 | `3bbdf9bda382a4175973ca3f82a7306f3fec7360774d86540006b5fa3bcc9a15` |
| S009 | buff_icon | Buff图标.zip :: 熵冰之力 Buff.png | 16×16 RGBA | 0–255 | 0 | 2 | `a8f2650c3887a1beb146f9fd700c2f9c68a62cfbc965f8367fab0468f2d0b23b` |
| S010 | buff_icon | Buff图标.zip :: 坚韧 Buff.png | 16×16 RGBA | 0–255 | 0 | 2 | `1d35929fc1136400a749c6689a41ae8e52d42da304cbd2176981dda2c6e60c4b` |
| S011 | buff_icon | Buff图标.zip :: 法伤盾 Buff.png | 16×16 RGBA | 0–255 | 0 | 2 | `98675a0617e6b52eb31c6781388fc7df7c27b9c581b3d7c32eb7ccd57e118ff5` |
| S012 | buff_icon | Buff图标.zip :: 回魂 buff.png | 16×16 RGBA | 0–255 | 0 | 2 | `95eefa84229e9034633d150f45a0bdf4354510e1eb594aef0bfd5038b600f260` |
| S013 | buff_icon | Buff图标.zip :: 熵变 buff.png | 16×16 RGBA | 0–255 | 0 | 2 | `041805021a03c97568dd698be05620ed1dde974d1b8b9cb3f1d236a41a6943f7` |
| S014 | buff_icon | Buff图标.zip :: 火抗 Buff.png | 16×16 RGBA | 0–255 | 0 | 2 | `9e789df2e9ddb5213a83a6427cead7a9a435bb13d6b916cc6b46db40cdd9e6f4` |
| S015 | buff_icon | Buff图标.zip :: 熵恒  buff.png | 16×16 RGBA | 0–255 | 0 | 2 | `ce526f44402fa00957ad11ca49f81d6de2a759d527a2562291b8faa7e2ef62ab` |
| S031 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵蚀冰核 .png | 32×32 RGBA | 255–255 | 0 | 2 | `3958c8c9b5bb00449a2ee4e96f32fefbbc1f96f06cc301475d7cd8f43c77a1ae` |
| S032 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰旋冲 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `93b9d8505c5d148c6d5a62274e8248b9603f586a2d5635a9a6de340ba2486566` |
| S033 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰旋冲  0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `b33d80871e2fd1f7666197e982ad58ecf85b8b72a3cc21a7a39e9ca2e7d4bbcc` |
| S034 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰之翼 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `4926fe2f992a40a006d7f7cd7c9e36b0652ce19f486930d1e6f3e1bc07dece5d` |
| S035 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰之翼 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `ddecca9b6e96548e1b6f4b16993dd93f53ed5f6cfe4ecfa62e964a15f2b3985e` |
| S036 | skill_icon_out_of_scope | Ui大礼包.zip :: 低熵抗性 4级.png | 32×32 RGBA | 255–255 | 0 | 2 | `459f3d0b596b1fdbcf472efdf8f3ce0f010c09e24c9627071fa3b7d261cd8aa3` |
| S037 | skill_icon_out_of_scope | Ui大礼包.zip :: 低熵抗性 三级.png | 32×32 RGBA | 255–255 | 0 | 2 | `5acabf06fc16a36d400b5883bf3ffe5abe219c4393b9a255f3e73ad320ae3311` |
| S038 | skill_icon_out_of_scope | Ui大礼包.zip :: 低熵抗性 二级.png | 32×32 RGBA | 255–255 | 0 | 2 | `da472849f6730dd455287c2122cbeb5d93b48ef2d966c2cba7dafadb10dfd5b9` |
| S039 | skill_icon_out_of_scope | Ui大礼包.zip :: 低熵抗性 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `02acf3c20796bdfe8e63ab5ba0452fb21a072a61d94c990b8fa128a4f352265f` |
| S040 | skill_icon_out_of_scope | Ui大礼包.zip :: 低熵抗性 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `533fe2c1e147deb1ee665d4b5d2b0ffcfe92a99da26f0b33cfaeb4720c4a6ab8` |
| S041 | skill_icon_out_of_scope | Ui大礼包.zip :: 魔法抗性 4级.png | 32×32 RGBA | 255–255 | 0 | 2 | `e84cc06fcab83c78a6f0f07ad5bcfc52774f33901d8e5cf7084c9849593a349a` |
| S042 | skill_icon_out_of_scope | Ui大礼包.zip :: 魔法抗性 三级.png | 32×32 RGBA | 255–255 | 0 | 2 | `338e8de54ba5ef88d04b58e6939a9ba2dbe442a59debef8444bfc66b1e7b6bf2` |
| S043 | skill_icon_out_of_scope | Ui大礼包.zip :: 魔法抗性 二级.png | 32×32 RGBA | 255–255 | 0 | 2 | `8d111a560ee3aab492b508eadb3c3424a24ecb907da53d21d30704c428a87e8a` |
| S044 | skill_icon_out_of_scope | Ui大礼包.zip :: 魔法抗性 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `d8e02d11ce9341c02d10bfe28ed3a3d03359c0767c232ab3864f648ea0f8a689` |
| S045 | skill_icon_out_of_scope | Ui大礼包.zip :: 魔法抗性 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `246af4e2f1bde07b217e09b475b82be7512ac6e9ef7fe7f2e25df0d97008196e` |
| S046 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵衡之律 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `67201545ba3c0c341c53911e7d5d2c430d4fd45a03620c627db12e128ee0d84e` |
| S047 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵衡之律 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `2657e07dbc023dab8eb145b47b46ac0fd43efaec395b596eb90fb77244ebc557` |
| S048 | skill_icon_out_of_scope | Ui大礼包.zip :: 自然熵变 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `e0389df39aa22fe091f412d559dd8e9eac78acc7754b4feca2cff1129f432347` |
| S049 | skill_icon_out_of_scope | Ui大礼包.zip :: 自然熵变 1级.png | 32×32 RGBA | 255–255 | 0 | 4 | `2afdfb3d00fc32e3cdd646ca5b37ef49425ee304aaf038604fcb7ac75f93eb16` |
| S051 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰坚韧 1级.png | 32×32 RGBA | 255–255 | 0 | 2 | `673d876f50bce2dbac07fe2467dbd7b3727d6566bdc0e36f97f2a61855c01ff3` |
| S052 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰坚韧 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `6971b042990af0e10d9e752ef171a0b16b0d66d07480b3cd62c9b47161b2c20c` |
| S053 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰之力 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `eee852d4f2c7accd5ec67d1d9d35905fe23b772c409d85dd704d7d6b21027ee3` |
| S054 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰之力 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `fc606146f8d694791750d786e4c20da1c72859952ca992db9f84c31024ff7f29` |
| S055 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰回魂  4级.png | 32×32 RGBA | 255–255 | 0 | 2 | `1976882023c59405708402d5866e520a738c8bd57b49db004429a627578bca7f` |
| S056 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰回魂  三级.png | 32×32 RGBA | 255–255 | 0 | 2 | `2794a959186e8511c1227b302fce0abf0eb2e36191a50d137669489ae56b679b` |
| S057 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰回魂  二级.png | 32×32 RGBA | 255–255 | 0 | 2 | `98a3a20067de50bc0b9ef3ff413b99e049987a86d87bdb16435ef21a827f0ad1` |
| S058 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰回魂  一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `7c8fea97b9b1e9216966ba647b13bc85fe59ecbf11cd0e934bbdf7a5a1ca4fef` |
| S059 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰回魂 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `69a403f19d541ce9bc3a6becfd30e598d91dd9c3742eee0533a17fb060928d50` |
| S060 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰归序 4级.png | 32×32 RGBA | 255–255 | 0 | 2 | `4efb9a907e1ca6382f5011512475c9e43e3cfe23182add5e311307cb45b08d05` |
| S061 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰归序 三级.png | 32×32 RGBA | 255–255 | 0 | 2 | `59cbbeb3e59a7cfa87b128894252def4ce2c53921f4cc71ac9bdb7008bdda4b7` |
| S062 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰归序 二级.png | 32×32 RGBA | 255–255 | 0 | 2 | `c875d79c39526e14453985e7a1ee54fd986572df450fa3033c14250b4d81933c` |
| S063 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰归序 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `58771ef158a754a9de805e50ba521ebdb2218e02cfdf6f277136aa9bb8bd60b9` |
| S064 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰归序 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `78cd87583188fb37701b826a8a0a1a8f53a9d8296ec63db1acf9a68201884d0f` |
| S065 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵核凝冰 七级.png | 32×32 RGBA | 255–255 | 0 | 2 | `e4a7b8998a6fbe6279995a28ead43b3081fa432b94fd8ec01fcc72b646d0f705` |
| S066 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵核凝冰 6级.png | 32×32 RGBA | 255–255 | 0 | 2 | `1d8fddbf86969438ce2a4a402fe68ef8d7ca01caae19d13ef2c28a3a9178ec6c` |
| S067 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵核凝冰 5级.png | 32×32 RGBA | 255–255 | 0 | 2 | `5e96fabb35293d2c32067b915b5625aaa5101110f0efb204236e9eed7a51db0d` |
| S068 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵核凝冰 4级.png | 32×32 RGBA | 255–255 | 0 | 2 | `00725425b244b920d39160ed2917f9c241f56dbb29fcf0893244b9355147ad0f` |
| S069 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵核凝冰 三级.png | 32×32 RGBA | 255–255 | 0 | 2 | `4a667e5c29f3e6ddd71d535c949f3aaeed80127c5463efdd4739b88b2621a455` |
| S070 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵核凝冰 二级.png | 32×32 RGBA | 255–255 | 0 | 2 | `bf2e15eae4c761b4bb1252b7c4403a00d849bb85b5e0b77c4282f13fa2e843e1` |
| S071 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵核凝冰 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `90100547e64ce747dc1817eff794345e36392376e08604109fdd5a30e2c2350d` |
| S072 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵核凝冰 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `41aaeb88ad2870a3a1f11f82be71a2d79aa304b39ea96d62972dd49ef392a857` |
| S073 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰魔法 10级.png | 32×32 RGBA | 255–255 | 0 | 2 | `49fed8f09ccf636f0a5ecd4cec8b617faf4c2992f8925db93fcb85812d4fa04b` |
| S074 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰魔法 9级.png | 32×32 RGBA | 255–255 | 0 | 2 | `f38055c8d403cae9cd69228d978b550e06a6379b5a62befe9ff6b0130679fe2b` |
| S075 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰魔法 8级.png | 32×32 RGBA | 255–255 | 0 | 2 | `1299c00a48c591a6b7b0baf911dcfb5b41306b89dfa783d6eca777391c9b51cc` |
| S076 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰魔法 7级.png | 32×32 RGBA | 255–255 | 0 | 2 | `0fe1af7f4508ae0e4183751b3878cb822922b4448b01ec63fdbffd024d6da0d2` |
| S077 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰魔法 6级.png | 32×32 RGBA | 255–255 | 0 | 2 | `18f83d0abd8e5c96669ff32eb056c3c2ad879347fa902a93808beb1bbe1115b0` |
| S078 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰魔法 5级.png | 32×32 RGBA | 255–255 | 0 | 2 | `45663d79b0682548398c3d2896f42b2c7aa069876900c0f20c00d4e1c52cdadb` |
| S079 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰魔法 4级.png | 32×32 RGBA | 255–255 | 0 | 2 | `c4103d704181699823c21601ee5c1007c11cb1d38e06463816eec73abceb02e3` |
| S080 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰魔法 三级.png | 32×32 RGBA | 255–255 | 0 | 2 | `e3f6880f31f915b851ed69e9e5e33c1d673e6c48b59e11120956424e5b89ddb7` |
| S081 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰魔法 二级.png | 32×32 RGBA | 255–255 | 0 | 2 | `81d578d15f21c07ab1ebe87429de54d8cc2e962e91992dd2252289be17125018` |
| S082 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰魔法 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `ec6339ca2dfb3783c2265df5b2cfcf2384b398d0f1be1293d5846e3f8d899d98` |
| S083 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰魔法 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `f65e4162467851730235e9e6ad2dce26995840dae62424e252c6eda250fd2dea` |
| S084 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵隙跃迁 4级.png | 32×32 RGBA | 255–255 | 0 | 2 | `c2a1dff3b7d52d2421565fe4fd48500dadf9db17ce48d63f330b5ceb641b7c0f` |
| S085 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵隙跃迁 三级.png | 32×32 RGBA | 255–255 | 0 | 2 | `089ea3b42ba67146a54301c36d8aa71f441a2f6e86af40f4d7353e4380657bb2` |
| S086 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵隙跃迁 二级.png | 32×32 RGBA | 255–255 | 0 | 2 | `7090d01ad35f3f842cfdebc24570bdf564550d41059371cb274b4e2f050b6366` |
| S087 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵隙跃迁 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `9ccac425ba5e60986330f9835290d41fb4f6b3fb273b2182dacbbceaa119a579` |
| S088 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵隙跃迁 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `e2ab18073de9ea88b64c9d13a2a507fb99afdccb653937b40df5813bf5949c13` |
| S089 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰风暴 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `ed74f353a597d8749dad62396ebcb15b129a1c06e2d0cc78b3f08ee37d262cbc` |
| S090 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰风暴 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `16001bc95897297fb055e4c2aa4919d267f4baccc68b447ca0fb9f997ad5fc11` |
| S091 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰凝聚 4级.png | 32×32 RGBA | 255–255 | 0 | 2 | `852fe71a9712561cf2f5f1bf855c536d59406cdda8c61ae1494d7832560093fd` |
| S092 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰凝聚 三级.png | 32×32 RGBA | 255–255 | 0 | 2 | `d9d0d4b85778624fe9342613688a2e26b265119e77c34fdc5a3ee37df2cf2a91` |
| S093 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰凝聚 二级.png | 32×32 RGBA | 255–255 | 0 | 2 | `96ec3fb7182a118e6a45514ac2c6c4c5a6c8b5427a72d0dd55db43a8acd5653d` |
| S094 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰凝聚 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `69586ca8252fbf57e05497743f19f79524b2dae9b6495dc21fa6af9cfaa56e73` |
| S095 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰凝聚 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `ce42db80d8631c79edbf2fc6e8c920e76f22da6e741be958e4cd7f2f24caa2e4` |
| S096 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰时线 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `e5c4f57e594caced0376864353cc516f4b24f9546949168c7040a045e8f6258c` |
| S097 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰时线 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `75edfbd60e42d431df40a007ab890bb6033cca2c407b8b9e64bc49998f77ff6c` |
| S098 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰化身 4级.png | 32×32 RGBA | 255–255 | 0 | 2 | `817e8bbad12173e0d6f988537e3542601fe57135f7e6d6d5083566489dc317a4` |
| S099 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰化身  三级.png | 32×32 RGBA | 255–255 | 0 | 2 | `97c040a2d4cf4141496056e76d7ff12a139d64947282764628fd40eca8164262` |
| S100 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰化身 二级.png | 32×32 RGBA | 255–255 | 0 | 2 | `3f8105e96e67d5000946175e69d6410c2c749819e094ad9447d82bb06e77ab6d` |
| S101 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰化身 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `bb39542e6180d2fe91db99eacedf5c686f34908903e3a43f5078f662f7226614` |
| S102 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰化身 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `ac81add2a4ba1093047bc5d3169aaf065a9b2466b835c583ba9fcc1a45dd1ad0` |
| S103 | skill_icon_out_of_scope | Ui大礼包.zip :: 逆熵冰鳞 4级.png | 32×32 RGBA | 255–255 | 0 | 2 | `cfd7b4d369346bc15d58cca3abbbfdc2406cf8e82ad86b8bf8388d0b5916eeea` |
| S104 | skill_icon_out_of_scope | Ui大礼包.zip :: 逆熵冰鳞 三级.png | 32×32 RGBA | 255–255 | 0 | 2 | `67c58345e44d7b29a078117fd544340fffaf088676f58367d9d592fd479f28b6` |
| S105 | skill_icon_out_of_scope | Ui大礼包.zip :: 逆熵冰鳞 二级.png | 32×32 RGBA | 255–255 | 0 | 2 | `5704a6810c6f4cefd718f4a33c2facf9d69f9129d8dd671b9c5af27c162573b4` |
| S106 | skill_icon_out_of_scope | Ui大礼包.zip :: 逆熵冰鳞 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `d18156697b34f7c33907916cac776180d1052f629c2f63f2162850b00d2be694` |
| S107 | skill_icon_out_of_scope | Ui大礼包.zip :: 逆熵冰鳞 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `64a8364f42dcc4620e5d84b4b0883ae253ac3932c2f2b816e34b811b470f6277` |
| S108 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰领域 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `3480263c5a6a7fbc6836d1450c9a123b2d543244e10d4266acb5910963328144` |
| S109 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰领域 4级.png | 32×32 RGBA | 255–255 | 0 | 2 | `0a2f51189340380f53a990152d73881e4e101ebfa27bd1efc3d1a8b7730bcf91` |
| S110 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰领域 三级.png | 32×32 RGBA | 255–255 | 0 | 2 | `c88a2713280f67e6307e23008dc7fd68a4ac257600f3adbf567ec8c6e712b4b0` |
| S111 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰领域 二级.png | 32×32 RGBA | 255–255 | 0 | 2 | `25e15d8d4b335f9915303437d8d0e1bda885dfe293b9e215223566acfff49611` |
| S112 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵冰领域 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `ae7309fcbbe5d3839bccfb5aca822168c8b237e3877d64bc512b4e840189e08a` |
| S113 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵逐冰息 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `271c4ad9159374a9bd0f795f262ae7f0fba00ff58ec6da090fdf0b4792f9bd64` |
| S114 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵逐冰息 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `7be29f850ad9b17884801521a83aa1071229b2aa2330895cb8c1a0751caa2212` |
| S115 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵乱冰息 4级.png | 32×32 RGBA | 255–255 | 0 | 2 | `ec15238c54ae5b1dabf4db989e18b6054f539fb35eedd7447fae3dabb16b937a` |
| S116 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵乱冰息 三级.png | 32×32 RGBA | 255–255 | 0 | 2 | `58a7389f92b2f4654a286fb9af399fb905af3c0cdac5d23f0110ab4122c4fbdf` |
| S117 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵乱冰息 二级.png | 32×32 RGBA | 255–255 | 0 | 2 | `580bbdd9870313c875b5442a413da23071d0dcaf8c2bb5b8fac9cc4941bce223` |
| S118 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵乱冰息 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `2b02cdd512c470397bbd18503af6f442121ec6417756acbd38fc4414a157e970` |
| S119 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵乱冰息 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `e4852ca989b8c4ba354edf7855aa13f7f064dd21f28701b19103a0fd89d3767d` |
| S120 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵序冰弹 4级.png | 32×32 RGBA | 255–255 | 0 | 2 | `4990f2c5f82ac9768f311ad74fee51e16cfc2b01ae9cd65b0c1664d3a77226ad` |
| S121 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵序冰弹 三级.png | 32×32 RGBA | 255–255 | 0 | 2 | `335b72c314fc4b30ceec43dcf7e8d6de27b6aadb9d734b9cc3a5c799ad617831` |
| S122 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵序冰弹 二级.png | 32×32 RGBA | 255–255 | 0 | 2 | `3f6e746ffc323b7d648c0c296108157aca566d91e2279c670639466cb4a5516d` |
| S123 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵序冰弹 一级 (1).png | 32×32 RGBA | 255–255 | 0 | 2 | `4f6eb5701eef688a63a30bc1955382bde22ff0b058cefc4835ac08a7f4e3218f` |
| S124 | skill_icon_out_of_scope | Ui大礼包.zip :: 熵序冰弹 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `1057e057f4f3849ba1fae375f5ba794f788a41222ae846fd997b401a3d14f8c3` |
| S125 | skill_icon_out_of_scope | Ui大礼包.zip :: 利爪獠牙 0级.png | 32×32 RGBA | 255–255 | 0 | 2 | `cc5b7842266435d3bd0d8cc83c4d715dc8e6fbea87d8391d7eea1d75806469db` |
| S126 | skill_icon_out_of_scope | Ui大礼包.zip :: 利爪獠牙 4级.png | 32×32 RGBA | 255–255 | 0 | 2 | `380a0304d6fca841e9f9ca0a8443d77d348a15ff447a59340503f9bc6c594773` |
| S127 | skill_icon_out_of_scope | Ui大礼包.zip :: 利爪獠牙 三级.png | 32×32 RGBA | 255–255 | 0 | 2 | `564fb505dfc5a3e5a2144782f0e0613aabf62043e9fafbcd5301773a41dac588` |
| S128 | skill_icon_out_of_scope | Ui大礼包.zip :: 利爪獠牙 二级.png | 32×32 RGBA | 255–255 | 0 | 2 | `e0a942ea37d11fc44a2a8e598cf5d65933af05e1796d9dad15eb18cd477df90a` |
| S129 | skill_icon_out_of_scope | Ui大礼包.zip :: 利爪獠牙 一级.png | 32×32 RGBA | 255–255 | 0 | 2 | `57c2c4b62a2346307d345982f997837fe48cd2943925d9996bacec4c101b2486` |
| S229 | growth_stage_head | 一级 改.png | 22×22 RGBA | 0–255 | 0 | 1 | `e0d9b54f43694c9ee5cb0e3ca9440eb4c016664e94c6a6a41f7a96e9aaf4a142` |
| S230 | growth_stage_head | 三级 改.png | 22×22 RGBA | 0–255 | 0 | 1 | `e92af20921713d08b33035367894eb2259970be5e372081c49bb43baea1570bb` |
| S231 | growth_stage_head | 二级 改.png | 22×22 RGBA | 0–255 | 0 | 1 | `8966748e6331eb58ea451165d64c86fed92b9c4ff14babb13a3559c9e12d52e2` |
| S232 | growth_stage_head | 四级 改.png | 22×22 RGBA | 0–255 | 0 | 1 | `6e8ba13f8ff9117fe90e71415e9a59fc53fb9e7adae0eafe843b54a27f8f6ebf` |
| S233 | selection_portrait_atlas | 抉择…….png | 49×294 RGBA | 255–255 | 0 | 1 | `f7518690b6c15ef74e2a749c7ef839d656ca0a41df030ee7818f0f5136e8c124` |
| S234 | casting_bar | 法条.png | 197×46 RGBA | 0–255 | 8 | 1 | `18cb80488114e46810272b2ad7c546451f55591fb199bb3c2d494fa427ec6d55` |
| S235 | soul_container | 灵魂容器.png | 16×16 RGBA | 0–255 | 0 | 1 | `de42971b904ca2b8260ae77b1fbd5f5b704cf8691ee7bd282bf0b3efffdf35ec` |
| S236 | growth_bar | 魔力条 成长条.zip :: 成长条 右 灰.png | 9×14 RGBA | 0–255 | 0 | 2 | `cc43152098010b977b1dbb7df63fcf71ea622d5f62d67d18bc67573901a81671` |
| S237 | growth_bar | 魔力条 成长条.zip :: 成长条 左 灰.png | 9×14 RGBA | 0–255 | 0 | 2 | `2bed34c72bdee3077d62256e1274880b70db4dbac40502abebbc19f3998d5354` |
| S238 | growth_bar | 魔力条 成长条.zip :: 成长条 灰.png | 7×16 RGBA | 0–255 | 0 | 2 | `c026bd2ff6f51cb4725b9bc462ccc69e4fe9d2aff504cfb09bad3f9f6145ace8` |
| S239 | growth_bar | 魔力条 成长条.zip :: 成长条 右.png | 9×14 RGBA | 0–255 | 0 | 2 | `338ca2fb86abe34b37fa4d822bf4fd75e351426e4ca32d8f1e9911d069cb2abe` |
| S240 | growth_bar | 魔力条 成长条.zip :: 成长条 左.png | 9×14 RGBA | 0–255 | 0 | 2 | `a110c4d25460abf03c542ce89859d814aa299aa9e582c59ffadeaf3d3fab1131` |
| S241 | growth_bar | 魔力条 成长条.zip :: 成长条 (1).png | 7×16 RGBA | 0–255 | 0 | 2 | `113c40ab9cea579ffcf14eb22c7a40e74c2718f2b898787a3da6258823f89db7` |
| S242 | mana_out_of_scope | 魔力条 成长条.zip :: 魔力块 紫 微.png | 5×5 RGBA | 255–255 | 0 | 2 | `901af244fa8b749e214b4e7c9876398bd90e5d827ad3b0ab2d180c12ba9dad23` |
| S243 | mana_out_of_scope | 魔力条 成长条.zip :: 魔力块 紫 小.png | 7×7 RGBA | 0–255 | 0 | 2 | `f947f9dc36a87e68525aec38b6f5e74d56762e4c81fd38eeef12391ed8ce4144` |
| S244 | mana_out_of_scope | 魔力条 成长条.zip :: 魔力块 紫 .png | 9×9 RGBA | 255–255 | 0 | 2 | `ab0f8d98b5c5ee49e625be3a2dbaae04eec5e5a8e30073bf62e0e255eab57e5e` |
| S245 | mana_out_of_scope | 魔力条 成长条.zip :: 魔力块 蓝 微.png | 5×5 RGBA | 255–255 | 0 | 2 | `75a72eefa961c1cc2b4b8d363af408b7e46222c13166fbde5a97f21f95763ab6` |
| S246 | mana_out_of_scope | 魔力条 成长条.zip :: 魔力块 蓝 小.png | 7×7 RGBA | 0–255 | 0 | 2 | `a2e649a97137d5c154c62510fc814096ad0d34dbd5b6c683b917138f356e4fac` |
| S247 | mana_out_of_scope | 魔力条 成长条.zip :: 魔力块 蓝.png | 9×9 RGBA | 255–255 | 0 | 2 | `e9cc7a31eaba57c6cd8966f957d8c22b33f32efc0b360cc8f7be9b132592ac3a` |
| S248 | mana_out_of_scope | 魔力条 成长条.zip :: 魔力块 耗尽.png | 5×5 RGBA | 255–255 | 0 | 2 | `3f0dba08881daa29777012c78bafb35b4065f4b569c355461dfaf0d588e8ce77` |
| S249 | mana_out_of_scope | 魔力条 成长条.zip :: 魔力块 蓝白 微.png | 5×5 RGBA | 255–255 | 0 | 2 | `499cfb0561d0b3c7664655830d98802abaae5fc695a8a2fb2bb74f5fc381f02b` |
| S250 | mana_out_of_scope | 魔力条 成长条.zip :: 魔力块 蓝白 小.png | 7×7 RGBA | 0–255 | 0 | 2 | `6fbb9754f0678c3d5f539b749085e54681a396153455372b4d01c17b616fc240` |
| S251 | mana_out_of_scope | 魔力条 成长条.zip :: 魔力块 蓝白.png | 9×9 RGBA | 255–255 | 0 | 2 | `1947ba5b8af44ab6b948eeeece487afd41652d5325fa54af3c97d836d714cc56` |

## 来源与重复映射

| 来源 ID | 类型 | 路径/ZIP 条目 | 相同字节代表 |
|---|---|---|---|
| S001 | zip_entry | Buff图标.zip :: 时序加速 Buff.png | 自身 |
| S002 | zip_entry | Buff图标.zip :: 风暴 Buff.png | 自身 |
| S003 | zip_entry | Buff图标.zip :: 冰鳞 Buff.png | 自身 |
| S004 | zip_entry | Buff图标.zip :: 化身 Buff.png | 自身 |
| S005 | zip_entry | Buff图标.zip :: 时线 Buff.png | 自身 |
| S006 | zip_entry | Buff图标.zip :: 熵增领域 buff.png | 自身 |
| S007 | zip_entry | Buff图标.zip :: 熵减领域 buff.png | 自身 |
| S008 | zip_entry | Buff图标.zip :: 熵冰 buff.png | 自身 |
| S009 | zip_entry | Buff图标.zip :: 熵冰之力 Buff.png | 自身 |
| S010 | zip_entry | Buff图标.zip :: 坚韧 Buff.png | 自身 |
| S011 | zip_entry | Buff图标.zip :: 法伤盾 Buff.png | 自身 |
| S012 | zip_entry | Buff图标.zip :: 回魂 buff.png | 自身 |
| S013 | zip_entry | Buff图标.zip :: 熵变 buff.png | 自身 |
| S014 | zip_entry | Buff图标.zip :: 火抗 Buff.png | 自身 |
| S015 | zip_entry | Buff图标.zip :: 熵恒  buff.png | 自身 |
| S016 | file | Buff图标/冰鳞 Buff.png | S003 |
| S017 | file | Buff图标/化身 Buff.png | S004 |
| S018 | file | Buff图标/回魂 buff.png | S012 |
| S019 | file | Buff图标/坚韧 Buff.png | S010 |
| S020 | file | Buff图标/时序加速 Buff.png | S001 |
| S021 | file | Buff图标/时线 Buff.png | S005 |
| S022 | file | Buff图标/法伤盾 Buff.png | S011 |
| S023 | file | Buff图标/火抗 Buff.png | S014 |
| S024 | file | Buff图标/熵冰 buff.png | S008 |
| S025 | file | Buff图标/熵冰之力 Buff.png | S009 |
| S026 | file | Buff图标/熵减领域 buff.png | S007 |
| S027 | file | Buff图标/熵变 buff.png | S013 |
| S028 | file | Buff图标/熵增领域 buff.png | S006 |
| S029 | file | Buff图标/熵恒  buff.png | S015 |
| S030 | file | Buff图标/风暴 Buff.png | S002 |
| S031 | zip_entry | Ui大礼包.zip :: 熵蚀冰核 .png | 自身 |
| S032 | zip_entry | Ui大礼包.zip :: 熵冰旋冲 一级.png | 自身 |
| S033 | zip_entry | Ui大礼包.zip :: 熵冰旋冲  0级.png | 自身 |
| S034 | zip_entry | Ui大礼包.zip :: 熵冰之翼 0级.png | 自身 |
| S035 | zip_entry | Ui大礼包.zip :: 熵冰之翼 一级.png | 自身 |
| S036 | zip_entry | Ui大礼包.zip :: 低熵抗性 4级.png | 自身 |
| S037 | zip_entry | Ui大礼包.zip :: 低熵抗性 三级.png | 自身 |
| S038 | zip_entry | Ui大礼包.zip :: 低熵抗性 二级.png | 自身 |
| S039 | zip_entry | Ui大礼包.zip :: 低熵抗性 一级.png | 自身 |
| S040 | zip_entry | Ui大礼包.zip :: 低熵抗性 0级.png | 自身 |
| S041 | zip_entry | Ui大礼包.zip :: 魔法抗性 4级.png | 自身 |
| S042 | zip_entry | Ui大礼包.zip :: 魔法抗性 三级.png | 自身 |
| S043 | zip_entry | Ui大礼包.zip :: 魔法抗性 二级.png | 自身 |
| S044 | zip_entry | Ui大礼包.zip :: 魔法抗性 一级.png | 自身 |
| S045 | zip_entry | Ui大礼包.zip :: 魔法抗性 0级.png | 自身 |
| S046 | zip_entry | Ui大礼包.zip :: 熵衡之律 一级.png | 自身 |
| S047 | zip_entry | Ui大礼包.zip :: 熵衡之律 0级.png | 自身 |
| S048 | zip_entry | Ui大礼包.zip :: 自然熵变 0级.png | 自身 |
| S049 | zip_entry | Ui大礼包.zip :: 自然熵变 1级.png | 自身 |
| S050 | zip_entry | Ui大礼包.zip :: 自然熵变.png | S049 |
| S051 | zip_entry | Ui大礼包.zip :: 熵冰坚韧 1级.png | 自身 |
| S052 | zip_entry | Ui大礼包.zip :: 熵冰坚韧 0级.png | 自身 |
| S053 | zip_entry | Ui大礼包.zip :: 熵冰之力 一级.png | 自身 |
| S054 | zip_entry | Ui大礼包.zip :: 熵冰之力 0级.png | 自身 |
| S055 | zip_entry | Ui大礼包.zip :: 熵冰回魂  4级.png | 自身 |
| S056 | zip_entry | Ui大礼包.zip :: 熵冰回魂  三级.png | 自身 |
| S057 | zip_entry | Ui大礼包.zip :: 熵冰回魂  二级.png | 自身 |
| S058 | zip_entry | Ui大礼包.zip :: 熵冰回魂  一级.png | 自身 |
| S059 | zip_entry | Ui大礼包.zip :: 熵冰回魂 0级.png | 自身 |
| S060 | zip_entry | Ui大礼包.zip :: 熵冰归序 4级.png | 自身 |
| S061 | zip_entry | Ui大礼包.zip :: 熵冰归序 三级.png | 自身 |
| S062 | zip_entry | Ui大礼包.zip :: 熵冰归序 二级.png | 自身 |
| S063 | zip_entry | Ui大礼包.zip :: 熵冰归序 一级.png | 自身 |
| S064 | zip_entry | Ui大礼包.zip :: 熵冰归序 0级.png | 自身 |
| S065 | zip_entry | Ui大礼包.zip :: 熵核凝冰 七级.png | 自身 |
| S066 | zip_entry | Ui大礼包.zip :: 熵核凝冰 6级.png | 自身 |
| S067 | zip_entry | Ui大礼包.zip :: 熵核凝冰 5级.png | 自身 |
| S068 | zip_entry | Ui大礼包.zip :: 熵核凝冰 4级.png | 自身 |
| S069 | zip_entry | Ui大礼包.zip :: 熵核凝冰 三级.png | 自身 |
| S070 | zip_entry | Ui大礼包.zip :: 熵核凝冰 二级.png | 自身 |
| S071 | zip_entry | Ui大礼包.zip :: 熵核凝冰 一级.png | 自身 |
| S072 | zip_entry | Ui大礼包.zip :: 熵核凝冰 0级.png | 自身 |
| S073 | zip_entry | Ui大礼包.zip :: 熵冰魔法 10级.png | 自身 |
| S074 | zip_entry | Ui大礼包.zip :: 熵冰魔法 9级.png | 自身 |
| S075 | zip_entry | Ui大礼包.zip :: 熵冰魔法 8级.png | 自身 |
| S076 | zip_entry | Ui大礼包.zip :: 熵冰魔法 7级.png | 自身 |
| S077 | zip_entry | Ui大礼包.zip :: 熵冰魔法 6级.png | 自身 |
| S078 | zip_entry | Ui大礼包.zip :: 熵冰魔法 5级.png | 自身 |
| S079 | zip_entry | Ui大礼包.zip :: 熵冰魔法 4级.png | 自身 |
| S080 | zip_entry | Ui大礼包.zip :: 熵冰魔法 三级.png | 自身 |
| S081 | zip_entry | Ui大礼包.zip :: 熵冰魔法 二级.png | 自身 |
| S082 | zip_entry | Ui大礼包.zip :: 熵冰魔法 0级.png | 自身 |
| S083 | zip_entry | Ui大礼包.zip :: 熵冰魔法 一级.png | 自身 |
| S084 | zip_entry | Ui大礼包.zip :: 熵隙跃迁 4级.png | 自身 |
| S085 | zip_entry | Ui大礼包.zip :: 熵隙跃迁 三级.png | 自身 |
| S086 | zip_entry | Ui大礼包.zip :: 熵隙跃迁 二级.png | 自身 |
| S087 | zip_entry | Ui大礼包.zip :: 熵隙跃迁 一级.png | 自身 |
| S088 | zip_entry | Ui大礼包.zip :: 熵隙跃迁 0级.png | 自身 |
| S089 | zip_entry | Ui大礼包.zip :: 熵冰风暴 一级.png | 自身 |
| S090 | zip_entry | Ui大礼包.zip :: 熵冰风暴 0级.png | 自身 |
| S091 | zip_entry | Ui大礼包.zip :: 熵冰凝聚 4级.png | 自身 |
| S092 | zip_entry | Ui大礼包.zip :: 熵冰凝聚 三级.png | 自身 |
| S093 | zip_entry | Ui大礼包.zip :: 熵冰凝聚 二级.png | 自身 |
| S094 | zip_entry | Ui大礼包.zip :: 熵冰凝聚 一级.png | 自身 |
| S095 | zip_entry | Ui大礼包.zip :: 熵冰凝聚 0级.png | 自身 |
| S096 | zip_entry | Ui大礼包.zip :: 熵冰时线 0级.png | 自身 |
| S097 | zip_entry | Ui大礼包.zip :: 熵冰时线 一级.png | 自身 |
| S098 | zip_entry | Ui大礼包.zip :: 熵冰化身 4级.png | 自身 |
| S099 | zip_entry | Ui大礼包.zip :: 熵冰化身  三级.png | 自身 |
| S100 | zip_entry | Ui大礼包.zip :: 熵冰化身 二级.png | 自身 |
| S101 | zip_entry | Ui大礼包.zip :: 熵冰化身 一级.png | 自身 |
| S102 | zip_entry | Ui大礼包.zip :: 熵冰化身 0级.png | 自身 |
| S103 | zip_entry | Ui大礼包.zip :: 逆熵冰鳞 4级.png | 自身 |
| S104 | zip_entry | Ui大礼包.zip :: 逆熵冰鳞 三级.png | 自身 |
| S105 | zip_entry | Ui大礼包.zip :: 逆熵冰鳞 二级.png | 自身 |
| S106 | zip_entry | Ui大礼包.zip :: 逆熵冰鳞 一级.png | 自身 |
| S107 | zip_entry | Ui大礼包.zip :: 逆熵冰鳞 0级.png | 自身 |
| S108 | zip_entry | Ui大礼包.zip :: 熵冰领域 0级.png | 自身 |
| S109 | zip_entry | Ui大礼包.zip :: 熵冰领域 4级.png | 自身 |
| S110 | zip_entry | Ui大礼包.zip :: 熵冰领域 三级.png | 自身 |
| S111 | zip_entry | Ui大礼包.zip :: 熵冰领域 二级.png | 自身 |
| S112 | zip_entry | Ui大礼包.zip :: 熵冰领域 一级.png | 自身 |
| S113 | zip_entry | Ui大礼包.zip :: 熵逐冰息 一级.png | 自身 |
| S114 | zip_entry | Ui大礼包.zip :: 熵逐冰息 0级.png | 自身 |
| S115 | zip_entry | Ui大礼包.zip :: 熵乱冰息 4级.png | 自身 |
| S116 | zip_entry | Ui大礼包.zip :: 熵乱冰息 三级.png | 自身 |
| S117 | zip_entry | Ui大礼包.zip :: 熵乱冰息 二级.png | 自身 |
| S118 | zip_entry | Ui大礼包.zip :: 熵乱冰息 一级.png | 自身 |
| S119 | zip_entry | Ui大礼包.zip :: 熵乱冰息 0级.png | 自身 |
| S120 | zip_entry | Ui大礼包.zip :: 熵序冰弹 4级.png | 自身 |
| S121 | zip_entry | Ui大礼包.zip :: 熵序冰弹 三级.png | 自身 |
| S122 | zip_entry | Ui大礼包.zip :: 熵序冰弹 二级.png | 自身 |
| S123 | zip_entry | Ui大礼包.zip :: 熵序冰弹 一级 (1).png | 自身 |
| S124 | zip_entry | Ui大礼包.zip :: 熵序冰弹 0级.png | 自身 |
| S125 | zip_entry | Ui大礼包.zip :: 利爪獠牙 0级.png | 自身 |
| S126 | zip_entry | Ui大礼包.zip :: 利爪獠牙 4级.png | 自身 |
| S127 | zip_entry | Ui大礼包.zip :: 利爪獠牙 三级.png | 自身 |
| S128 | zip_entry | Ui大礼包.zip :: 利爪獠牙 二级.png | 自身 |
| S129 | zip_entry | Ui大礼包.zip :: 利爪獠牙 一级.png | 自身 |
| S130 | file | Ui大礼包/低熵抗性 0级.png | S040 |
| S131 | file | Ui大礼包/低熵抗性 4级.png | S036 |
| S132 | file | Ui大礼包/低熵抗性 一级.png | S039 |
| S133 | file | Ui大礼包/低熵抗性 三级.png | S037 |
| S134 | file | Ui大礼包/低熵抗性 二级.png | S038 |
| S135 | file | Ui大礼包/利爪獠牙 0级.png | S125 |
| S136 | file | Ui大礼包/利爪獠牙 4级.png | S126 |
| S137 | file | Ui大礼包/利爪獠牙 一级.png | S129 |
| S138 | file | Ui大礼包/利爪獠牙 三级.png | S127 |
| S139 | file | Ui大礼包/利爪獠牙 二级.png | S128 |
| S140 | file | Ui大礼包/熵乱冰息 0级.png | S119 |
| S141 | file | Ui大礼包/熵乱冰息 4级.png | S115 |
| S142 | file | Ui大礼包/熵乱冰息 一级.png | S118 |
| S143 | file | Ui大礼包/熵乱冰息 三级.png | S116 |
| S144 | file | Ui大礼包/熵乱冰息 二级.png | S117 |
| S145 | file | Ui大礼包/熵冰之力 0级.png | S054 |
| S146 | file | Ui大礼包/熵冰之力 一级.png | S053 |
| S147 | file | Ui大礼包/熵冰之翼 0级.png | S034 |
| S148 | file | Ui大礼包/熵冰之翼 一级.png | S035 |
| S149 | file | Ui大礼包/熵冰凝聚 0级.png | S095 |
| S150 | file | Ui大礼包/熵冰凝聚 4级.png | S091 |
| S151 | file | Ui大礼包/熵冰凝聚 一级.png | S094 |
| S152 | file | Ui大礼包/熵冰凝聚 三级.png | S092 |
| S153 | file | Ui大礼包/熵冰凝聚 二级.png | S093 |
| S154 | file | Ui大礼包/熵冰化身  三级.png | S099 |
| S155 | file | Ui大礼包/熵冰化身 0级.png | S102 |
| S156 | file | Ui大礼包/熵冰化身 4级.png | S098 |
| S157 | file | Ui大礼包/熵冰化身 一级.png | S101 |
| S158 | file | Ui大礼包/熵冰化身 二级.png | S100 |
| S159 | file | Ui大礼包/熵冰回魂  4级.png | S055 |
| S160 | file | Ui大礼包/熵冰回魂  一级.png | S058 |
| S161 | file | Ui大礼包/熵冰回魂  三级.png | S056 |
| S162 | file | Ui大礼包/熵冰回魂  二级.png | S057 |
| S163 | file | Ui大礼包/熵冰回魂 0级.png | S059 |
| S164 | file | Ui大礼包/熵冰坚韧 0级.png | S052 |
| S165 | file | Ui大礼包/熵冰坚韧 1级.png | S051 |
| S166 | file | Ui大礼包/熵冰归序 0级.png | S064 |
| S167 | file | Ui大礼包/熵冰归序 4级.png | S060 |
| S168 | file | Ui大礼包/熵冰归序 一级.png | S063 |
| S169 | file | Ui大礼包/熵冰归序 三级.png | S061 |
| S170 | file | Ui大礼包/熵冰归序 二级.png | S062 |
| S171 | file | Ui大礼包/熵冰旋冲  0级.png | S033 |
| S172 | file | Ui大礼包/熵冰旋冲 一级.png | S032 |
| S173 | file | Ui大礼包/熵冰时线 0级.png | S096 |
| S174 | file | Ui大礼包/熵冰时线 一级.png | S097 |
| S175 | file | Ui大礼包/熵冰领域 0级.png | S108 |
| S176 | file | Ui大礼包/熵冰领域 4级.png | S109 |
| S177 | file | Ui大礼包/熵冰领域 一级.png | S112 |
| S178 | file | Ui大礼包/熵冰领域 三级.png | S110 |
| S179 | file | Ui大礼包/熵冰领域 二级.png | S111 |
| S180 | file | Ui大礼包/熵冰风暴 0级.png | S090 |
| S181 | file | Ui大礼包/熵冰风暴 一级.png | S089 |
| S182 | file | Ui大礼包/熵冰魔法 0级.png | S082 |
| S183 | file | Ui大礼包/熵冰魔法 10级.png | S073 |
| S184 | file | Ui大礼包/熵冰魔法 4级.png | S079 |
| S185 | file | Ui大礼包/熵冰魔法 5级.png | S078 |
| S186 | file | Ui大礼包/熵冰魔法 6级.png | S077 |
| S187 | file | Ui大礼包/熵冰魔法 7级.png | S076 |
| S188 | file | Ui大礼包/熵冰魔法 8级.png | S075 |
| S189 | file | Ui大礼包/熵冰魔法 9级.png | S074 |
| S190 | file | Ui大礼包/熵冰魔法 一级.png | S083 |
| S191 | file | Ui大礼包/熵冰魔法 三级.png | S080 |
| S192 | file | Ui大礼包/熵冰魔法 二级.png | S081 |
| S193 | file | Ui大礼包/熵序冰弹 0级.png | S124 |
| S194 | file | Ui大礼包/熵序冰弹 4级.png | S120 |
| S195 | file | Ui大礼包/熵序冰弹 一级 (1).png | S123 |
| S196 | file | Ui大礼包/熵序冰弹 三级.png | S121 |
| S197 | file | Ui大礼包/熵序冰弹 二级.png | S122 |
| S198 | file | Ui大礼包/熵核凝冰 0级.png | S072 |
| S199 | file | Ui大礼包/熵核凝冰 4级.png | S068 |
| S200 | file | Ui大礼包/熵核凝冰 5级.png | S067 |
| S201 | file | Ui大礼包/熵核凝冰 6级.png | S066 |
| S202 | file | Ui大礼包/熵核凝冰 一级.png | S071 |
| S203 | file | Ui大礼包/熵核凝冰 七级.png | S065 |
| S204 | file | Ui大礼包/熵核凝冰 三级.png | S069 |
| S205 | file | Ui大礼包/熵核凝冰 二级.png | S070 |
| S206 | file | Ui大礼包/熵蚀冰核 .png | S031 |
| S207 | file | Ui大礼包/熵衡之律 0级.png | S047 |
| S208 | file | Ui大礼包/熵衡之律 一级.png | S046 |
| S209 | file | Ui大礼包/熵逐冰息 0级.png | S114 |
| S210 | file | Ui大礼包/熵逐冰息 一级.png | S113 |
| S211 | file | Ui大礼包/熵隙跃迁 0级.png | S088 |
| S212 | file | Ui大礼包/熵隙跃迁 4级.png | S084 |
| S213 | file | Ui大礼包/熵隙跃迁 一级.png | S087 |
| S214 | file | Ui大礼包/熵隙跃迁 三级.png | S085 |
| S215 | file | Ui大礼包/熵隙跃迁 二级.png | S086 |
| S216 | file | Ui大礼包/自然熵变 0级.png | S048 |
| S217 | file | Ui大礼包/自然熵变 1级.png | S049 |
| S218 | file | Ui大礼包/自然熵变.png | S049 |
| S219 | file | Ui大礼包/逆熵冰鳞 0级.png | S107 |
| S220 | file | Ui大礼包/逆熵冰鳞 4级.png | S103 |
| S221 | file | Ui大礼包/逆熵冰鳞 一级.png | S106 |
| S222 | file | Ui大礼包/逆熵冰鳞 三级.png | S104 |
| S223 | file | Ui大礼包/逆熵冰鳞 二级.png | S105 |
| S224 | file | Ui大礼包/魔法抗性 0级.png | S045 |
| S225 | file | Ui大礼包/魔法抗性 4级.png | S041 |
| S226 | file | Ui大礼包/魔法抗性 一级.png | S044 |
| S227 | file | Ui大礼包/魔法抗性 三级.png | S042 |
| S228 | file | Ui大礼包/魔法抗性 二级.png | S043 |
| S229 | file | 一级 改.png | 自身 |
| S230 | file | 三级 改.png | 自身 |
| S231 | file | 二级 改.png | 自身 |
| S232 | file | 四级 改.png | 自身 |
| S233 | file | 抉择…….png | 自身 |
| S234 | file | 法条.png | 自身 |
| S235 | file | 灵魂容器.png | 自身 |
| S236 | zip_entry | 魔力条 成长条.zip :: 成长条 右 灰.png | 自身 |
| S237 | zip_entry | 魔力条 成长条.zip :: 成长条 左 灰.png | 自身 |
| S238 | zip_entry | 魔力条 成长条.zip :: 成长条 灰.png | 自身 |
| S239 | zip_entry | 魔力条 成长条.zip :: 成长条 右.png | 自身 |
| S240 | zip_entry | 魔力条 成长条.zip :: 成长条 左.png | 自身 |
| S241 | zip_entry | 魔力条 成长条.zip :: 成长条 (1).png | 自身 |
| S242 | zip_entry | 魔力条 成长条.zip :: 魔力块 紫 微.png | 自身 |
| S243 | zip_entry | 魔力条 成长条.zip :: 魔力块 紫 小.png | 自身 |
| S244 | zip_entry | 魔力条 成长条.zip :: 魔力块 紫 .png | 自身 |
| S245 | zip_entry | 魔力条 成长条.zip :: 魔力块 蓝 微.png | 自身 |
| S246 | zip_entry | 魔力条 成长条.zip :: 魔力块 蓝 小.png | 自身 |
| S247 | zip_entry | 魔力条 成长条.zip :: 魔力块 蓝.png | 自身 |
| S248 | zip_entry | 魔力条 成长条.zip :: 魔力块 耗尽.png | 自身 |
| S249 | zip_entry | 魔力条 成长条.zip :: 魔力块 蓝白 微.png | 自身 |
| S250 | zip_entry | 魔力条 成长条.zip :: 魔力块 蓝白 小.png | 自身 |
| S251 | zip_entry | 魔力条 成长条.zip :: 魔力块 蓝白.png | 自身 |
| S252 | file | 魔力条 成长条/成长条 (1).png | S241 |
| S253 | file | 魔力条 成长条/成长条 右 灰.png | S236 |
| S254 | file | 魔力条 成长条/成长条 右.png | S239 |
| S255 | file | 魔力条 成长条/成长条 左 灰.png | S237 |
| S256 | file | 魔力条 成长条/成长条 左.png | S240 |
| S257 | file | 魔力条 成长条/成长条 灰.png | S238 |
| S258 | file | 魔力条 成长条/魔力块 紫 .png | S244 |
| S259 | file | 魔力条 成长条/魔力块 紫 小.png | S243 |
| S260 | file | 魔力条 成长条/魔力块 紫 微.png | S242 |
| S261 | file | 魔力条 成长条/魔力块 耗尽.png | S248 |
| S262 | file | 魔力条 成长条/魔力块 蓝 小.png | S246 |
| S263 | file | 魔力条 成长条/魔力块 蓝 微.png | S245 |
| S264 | file | 魔力条 成长条/魔力块 蓝.png | S247 |
| S265 | file | 魔力条 成长条/魔力块 蓝白 小.png | S250 |
| S266 | file | 魔力条 成长条/魔力块 蓝白 微.png | S249 |
| S267 | file | 魔力条 成长条/魔力块 蓝白.png | S251 |

## 后续 IntelliJ IDEA 验证

此清单只证明文件、像素和人工视觉分类，不证明游戏内绑定或渲染正确。集成后应由主任务给出精确界面检查清单，并在 IntelliJ IDEA 中完成用户授权的构建/启动验证。此子任务没有运行构建、测试、Java 或 Minecraft。
