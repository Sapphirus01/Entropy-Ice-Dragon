# 剩余 Buff 图标透明底与备份

用户于2026-11-01明确允许使用本地脚本逐像素处理，并要求备份。本次修改16张18×18旧图标的背景Alpha；RGB与画布尺寸完全保留，不进行生成式重绘或重新采样。

[修改后总览](after.png) · [前后对照](comparison.png) · [35张原图ZIP备份](buff-icons-before.zip) · [备份哈希清单](backup-manifest.json) · [逐文件修改记录](changes.json)

## 已修改文件

以下文件均位于`src/main/resources/assets/entropy_ice_dragon/textures/mob_effect/`。

| 图标名称 | 文件 |
|---|---|
| 解序脉冲 | `chaos_pulse.png` |
| 熵乱 | `entropy_chaos.png` |
| 熵时 | `entropy_time.png` |
| 核心侵蚀 | `core_strain.png` |
| 惩罚 | `penalty.png` |
| 熵逐冰息引导 | `entropy_exile_breath_control.png` |
| 熵逐 | `exile.png` |
| 熵冰领域施法 | `entropy_ice_area_cast.png` |
| 时缓 | `time_slow.png` |
| 熵序冰弹 | `entropy_order_missile.png` |
| 时停 | `time_stop.png` |
| 熵冰化身施法 | `entropy_ice_avatar_cast.png` |
| 熵冰凝聚 | `entropy_ice_condensation.png` |
| 熵冰时线施法 | `entropy_ice_timeline_cast.png` |
| 熵逆冰鳞施法 | `entropy_reverse_scale_cast.png` |
| 熵隙跃迁施法 | `entropy_rift_leap_cast.png` |

16个文件实际使用10种不同图案；同图的重复文件使用同一份Alpha处理规则。仅将每种图案中确认的底纹颜色设为透明，没有全局按亮度删深色。凝聚右侧紫晶、化身深蓝结构以及逆鳞的局部蓝色光晕保留。

**观感限制：**领域施法／时缓的原图主体密集、几乎占满画布，只清除了32个明确背景像素；剩余主体仍有近方形轮廓。为了保留原图，没有继续切掉无法可靠区分为背景的青蓝图案。时线施法的横向长条也属于原有主体。

已有透明背景的`core_stability.png`、`order_echo.png`、`residual_shell.png`、`thermal_seal.png`保持原样；上一轮从用户素材导入的15张Buff图标也保持原样。合计19张未改。

## 备份与核对

- `before/`保存处理前完整Buff目录的35张PNG，包含上一轮已导入的新图。
- `buff-icons-before.zip`包含相同35张PNG和`backup-manifest.json`，共36项。
- `backup-manifest.json`记录每个原文件SHA-256及大小；`changes.json`记录16张修改前后哈希、背景色掩码、透明像素数量和ZIP整体哈希。
- `remove_backgrounds.py`以备份为输入，只更新明确列出的16个运行PNG；如果发现本轮之外的图标修改，重跑会停止，避免覆盖。

已进行图片目视对照、RGB逐像素／尺寸一致性、备份ZIP与目录哈希、19张未改文件及前轮15张素材的只读核对。没有改Java、技能数据、版本或依赖，也没有执行Git写入、构建、测试或Minecraft。

请在IntelliJ IDEA负责的游戏流程中检查背包和HUD的图标透明边缘、深浅背景对比与光晕。现有Buff隐藏／显示规则不变。总览中的棋盘格仅为展示透明区域，不存在于运行PNG里。
