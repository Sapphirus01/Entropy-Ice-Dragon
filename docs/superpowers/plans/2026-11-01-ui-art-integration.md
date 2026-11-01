# Entropy Ice Dragon UI Art Integration Plan

> Execute in the existing workspace. AGENTS.md prohibits builds, tests, game launches, dependency changes, Git writes and version edits; those override skill defaults.

**Goal:** Classify every supplied image and ZIP entry, then integrate the supplied species portrait, stage heads, soul container, cast bar, effect icons and growth controls.

**Architecture:** Use the existing Dragon Survival species resource fields and custom soul icon loader. Keep addon assets in the addon namespace, preserve supplied colors and silhouettes, and record every source-to-runtime mapping. No new gameplay or global vanilla texture overrides.

**Tech Stack:** Minecraft 1.21.1, NeoForge 21.1.218, Dragon Survival 2.0.51 (CurseMaven 7296733); PNG/JSON, existing Python/Pillow for inventory and mechanical canvas adaptation only.

**Spec:** User's 2026-11-01 request; source directory `C:/Users/Administrator/Desktop/Assets/Entropy Ice Dragon` and inventory screenshot identifying the stage head.

## Constraints and review focus

- Source folder remains unchanged. Recheck source hashes before copying; preserve replaced runtime assets under the review directory.
- Stage skins are separate from growth icons: do not change the existing default skins.
- Casting bar progress and ability icon have fixed placement; preserve their slots.
- Growth progress uses `growth_crystal` with bottom-up filling, not unused upstream `bar_empty/bar_full` assets.
- Effect artwork maps to existing effect IDs; a fire-resistance drawing must not override vanilla fire resistance globally.
- Skill-level icons and mana block variants are classified but are outside the requested replacement list.
- Portrait was initially missing; the user supplied `抉择…….png` during the task. Its 49×294 upper-color/lower-gray atlas fits the existing hover/idle consumer exactly.

## Tasks

- [x] Inventory loose files and ZIP entries, hash-deduplicate and visually classify all unique images; produce contact sheets and searchable inventory.
- [x] Inspect exact DS 2.0.51 binary resource routes, sprite dimensions and normal/hover/full state semantics.
- [x] Integrate the four stage heads and soul model fallback; preserve four-stage skins.
- [x] Integrate the cast bar, 15 effect icons and six growth-control sprites with source mapping and previous-asset copies.
- [x] Integrate the user-supplied selection portrait and refresh the inventory after it was added.
- [x] Inspect resource references, hashes, dimensions, JSON and whitespace; independently review mappings and scope.
- [x] Deliver inventory, replacement manifest and concise IDEA acceptance steps in `art/ui-review/entropy-ui-2026-11-01/README.md`.
- [ ] User's IDEA acceptance: compile, resource reload and game rendering remain unverified.
