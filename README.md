# 熵冰龙

## 开发环境
1. Java版本：21
2. 构建工具：Gradle 8.8
3. IDE：IntelliJ IDEA
4. IDE 插件:
   - Lombok 
   - Code Complexity
5. Gradle 插件:
   - spotless

## 版本历史
| 版本     | 变化                                       |
|:-------|:-----------------------------------------|
| 0.6.0  | 实现了熵冰时线的代码逻辑框架                           |
| 0.5.16 | 修复了错误关闭Level导致的bug                       |
| 0.5.15 | 重构了Effect代码                              |
| 0.5.14 | 将Event、Entity和Player的公用方法抽离出来，重构了代码      |
| 0.5.13 | 重构了EntropyIceAvatarEffect                |
| 0.5.12 | 修复EntropyIceScale技能在多人游戏中，不同玩家药水效果混合的bug |
| 0.5.11 | 重构项目结构，使用Map实现了玩家伤害隔离                    |
| 0.5.10 | 重构项目结构，添加readme和基础开发插件                   |
| 0.5.8  | 增强技能 "Entropy Ice"                       |
| 0.1.0  | 初始化项目                                    |