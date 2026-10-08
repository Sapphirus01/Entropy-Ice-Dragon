# HUD 美术归档

## 当前定稿

`entropy-hud-v7/` 是当前认可并投入游戏使用的 HUD 美术版本：

- `entropy.png`：熵值 HUD，27×9 RGBA，依次为满格、右半格、空格。
- `entropy_ice.png`：熵冰层数 HUD，27×9 RGBA，依次为满格、右半格、空格。
- `preview.png`：两套图标的最近邻放大预览，不会被游戏加载。
- `comparison-v6-v7.png`：V6 与 V7 熵值图标对比，不会被游戏加载。

V7 保持熵值图标结构与整体饱和度，降低了蓝色与金色之间的视觉对比；熵冰图标沿用 V6 的最终配色和半格结构。

游戏实际加载的资源位于：

- [`entropy.png`](../../../../src/main/resources/assets/entropy_ice_dragon/textures/gui/custom/entropy.png)
- [`entropy_ice.png`](../../../../src/main/resources/assets/entropy_ice_dragon/textures/gui/custom/entropy_ice.png)

## V7 之前的归档

V1–V6、熵冰候选稿和旧兼容预览已统一冻结到 [`pre-v7/`](pre-v7/README.md)：

- `pre-v7/versions/`：V1–V6 的完整三帧图集、预览和版本对比。
- `pre-v7/concepts/`：熵冰晶体概念稿、精确 9×9 候选和选型对比。
- `pre-v7/legacy-compatibility/`：早期为旧链接保留的兼容预览。

这些历史资源只用于追溯设计过程，不会被游戏加载。
