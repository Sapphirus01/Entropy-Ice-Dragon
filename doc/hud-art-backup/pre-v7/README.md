# V7 之前的 HUD 美术归档

本目录冻结 V7 定稿之前的全部 HUD 美术资源。整理时只移动文件，没有重新编码或修改图片内容；共保留 36 个原有文件，其中 35 张为 PNG。

## 目录结构

- `versions/`：V1–V6 的版本成品。
- `concepts/entropy-ice-candidates/`：熵冰图标的概念稿、精确 9×9 候选稿和对比图。
- `legacy-compatibility/entropy-hud-v2-preview.png`：与 V2 预览内容相同的早期兼容副本。
- `SHA256SUMS.txt`：归档内全部图片与说明文件的 SHA-256 校验清单。

## 版本记录

- [`entropy-hud-v1/`](versions/entropy-hud-v1/)：第一版设计。
- [`entropy-hud-v2/`](versions/entropy-hud-v2/)：第二版设计；规整菱形熵值与三尖晶簇熵冰图标。
- [`entropy-hud-v3/`](versions/entropy-hud-v3/)：第三版设计；保留第二版规整菱形熵值，并采用 D2 低对比断裂斜晶熵冰图标。
- [`entropy-hud-v4/`](versions/entropy-hud-v4/)：第四版设计；满格与空格沿用第三版，半格中心列仅保留 2 个核心亮态像素。
- [`entropy-hud-v5/`](versions/entropy-hud-v5/)：第五版设计；沿用第四版结构和半格规则，小幅提高熵冰图标饱和度，亮度与明暗跨度保持不变。
- [`entropy-hud-v6/`](versions/entropy-hud-v6/)：第六版设计；再次提高熵冰图标饱和度，结构、半格规则和明暗跨度保持不变。

每个版本目录均保留 `entropy.png`、`entropy_ice.png` 和 `preview.png`；V5、V6 还分别保留与上一版的对比图。

## 候选稿

[`entropy-ice-candidates/`](concepts/entropy-ice-candidates/README.md) 保存从概念图到真实 9×9 像素稿的完整选型过程。D 款第二套配色最终进入 V3，并经过 V4–V6 的半格与饱和度修订。

本目录中的资源只用于历史追溯，不会被游戏加载。
