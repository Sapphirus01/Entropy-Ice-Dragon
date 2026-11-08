# Bilingual Completion Implementation Plan

> **For agentic workers:** Use subagent-driven-development for independent translation reviews; one writer merges the language files.

**Goal:** Fill confirmed missing display keys and make Chinese and English text accurately reflect the current implementation.

**Architecture:** Preserve resource/registry IDs and gameplay. Use paired language entries and translatable command components. Review translations against source behavior, retaining already correct text.

**Tech Stack:** Minecraft 1.21.1, NeoForge 21.1.x, Dragon Survival 2.0.x, Java 21, JSON language resources.

**Spec:** User request to resolve the findings in `docs/compatibility/localization-audit-2026-11-08/coverage.md` and `semantics.md`, including complete translations.

## Constraints

- Preserve existing uncommitted skill adjustments and user-owned README/version changes.
- Do not execute builds, tests, Java, Minecraft, dependency changes, or Git mutations; IDEA owns runtime verification.
- Keep existing namespaces and damage message IDs, including their current colon/dot spelling.
- Keep intentional empty skin choices; do not translate command syntax or resource IDs.

## Tasks

- [x] Add paired keys for 2 entities, 2 attributes, 2 `.player` death messages and 8 `.item` death messages.
- [x] Replace the four Chinese command feedback forms with translatable components, preserving numeric formatting and player name components; add localized clamp status.
- [x] Review all current text categories, revise inaccurate Chinese, and translate complete skill/species/trait descriptions into English.
- [x] Check JSON structure, duplicate keys, paired coverage, format arguments, hardcoded text, and source references without executing tests.
- [x] Record resolution status and the remaining IDEA/game language-switch acceptance steps.

Delivery: `docs/compatibility/localization-audit-2026-11-08/completion.md`. Both locales contain 495 keys. Static inspection is complete; IDEA compilation and bilingual game acceptance remain with the user.

## Review focus

- Death messages name the correct victim, source and custom-named item.
- Conditional bonuses and player-specific control differ from unconditional or mob-only effects.
- Percentages describe duration reduction versus speed increase accurately.
- Current armor/toughness, time thresholds and cooldowns agree with code.
- Disabled HUD messages remain dormant; localization does not re-enable them.
