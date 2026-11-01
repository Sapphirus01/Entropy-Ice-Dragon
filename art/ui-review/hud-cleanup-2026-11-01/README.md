# 状态文字与创造物品栏调整

按用户两项要求做小范围修改；不改数值、技能效果或贴图文件。

## 修改文件

- `src/main/java/by/sapphirus/entropy_ice_dragon/client/gui/hud/EntropyHud.java`：停止调用右上角状态文字层。熵／冰数值行、结晶和冰核状态、化身结算提示、料理／锁相／切换效果倒计时、预览文字不再绘制；熵值条、熵冰条、阈值标记和食物／施法的闪烁预览继续绘制。
- `src/main/java/by/sapphirus/entropy_ice_dragon/service/EntropyTransitionService.java`：取消归序回响、解序脉冲的动作栏文字；效果发放和持续时间保留。
- `src/main/java/by/sapphirus/entropy_ice_dragon/service/EntropyFoodService.java`：取消冰核稳定、恒温封印到期前的动作栏通知；料理效果及到期恢复逻辑保留。
- `src/main/java/by/sapphirus/entropy_ice_dragon/item/EIDCreativeModeTabs.java`：分类图标改为指定熵冰龙种族的龙魂容器；从该分类的内容列表去掉旧“熵冰龙”展示物品。旧物品注册及资源保留，兼容已有物品堆栈。

`before/` 和 `before.zip` 保存本轮修改前的四份 Java 文件，`changes.json`记录路径及前后哈希。未修改根 README 中用户已有的改动，未修改版本或进行 Git 写操作。

## IDEA 验收

静态差异和调用路径已核对；未运行构建、测试或 Minecraft。

在 IntelliJ IDEA 编译并启动后，确认右上文字消失，食物／施法仍使熵值格闪烁；跨越高低熵时有对应 Buff、没有动作栏播报；稳定／封印料理正常到期。打开创造物品栏，确认分类页签为熵冰龙龙魂容器，列表里没有旧龙头物品，其他食物和冰锥仍在。
