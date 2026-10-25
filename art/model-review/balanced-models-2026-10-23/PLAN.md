# Balanced Entropy Ice Dragon Models Implementation Plan

> **For agentic workers:** Use subagent-driven-development or executing-plans to implement this plan task-by-task. Repository restrictions override Git/build/test workflow defaults.

**Goal:** Build and integrate eight editable skill models matching the user's approved concept while preserving runtime sizes and four-scale randomization.

**Architecture:** Author native Blockbench geometry and pixel textures in this directory. Export through the existing NeoForge OBJ/composite resource routes; retain item display transforms and predicates. Render actual exported geometry and textures for review.

**Tech Stack:** Free-format Blockbench JSON, native pixel PNGs, OBJ/MTL, existing Node/Python art tooling; no dependency changes.

**Spec:** `../balanced-design-2026-10-23/DESIGN.md`, with the user's latest attachment overriding the refined concept. The approved attachment is `../balanced-design-2026-10-23/process/initial-concept.png`.

## Global Constraints

- No Gradle, Java, Minecraft, tests/builds, dependency changes or Git mutations. Do not edit `.idea`, wrapper, build/run or version files.
- Do not overwrite existing unrelated modifications. Snapshot every runtime file that this work replaces.
- Preserve IDs, axes/pivots, item display transforms, scale predicates 1/3/4/5, fragment predicate 2, gameplay and randomization code.
- Target sizes in BB units: icicle 4.4×24×4.4, chaos 3.608×28×3.608, missile 8×8×18.5, fragment 7.778175×11×7.778175, scales 16.5×21.5×2.7.
- Icicles, fragment and scales use the existing [8,8,8] center convention; missile uses [0,0,0]. Icicles point +Y, missile +Z, scale tips downward.
- The approved image contains pale gold at the ordinary icicle root and missile tail: preserve restrained marks. It supersedes the prior no-gold frost refinement.
- Models must have continuous volume and broad textured planes, sharp tips, limited rear accents, matte pixel textures and no floating gems/glass cage.
- Keep four scales visibly distinct in large color areas. User's previous pairwise palette-structure difference threshold is at least 20%.
- No automatic commits/pushes. Native application and in-game acceptance remain pending until actually performed.

## Review Focus

- Narrow projectile envelopes: preserve solid volume head-on and at 10 degrees off-axis; inspect actual rotation views.
- Image-generated alternate views are not consistent geometry: choose coherent hidden sides and document assumptions.
- Mesh/UV export: normals must point outward, polygons must be triangulated or convex quads, per-corner UVs must match native textures.
- Resource reload and item particles: route to the new opaque resources; particle textures must be opaque and not sample unused atlas space.
- Existing dirty workspace: compare untouched-file hashes and keep rollback snapshots; never re-run historical exporters over new artwork.

## Task 1: Editable models and materials

- [x] Copy the exact approved reference into this directory and record its SHA-256.
- [x] Create `author-models.mjs`, eight `models/<asset>/model.bbmodel` plus `plan.json`, `notes.md` and material PNGs, and `source-manifest.json`.
- [x] Use editable cuboids where practical; a small number of closed mesh prisms may form acute folded tips without losing thickness inside the fixed envelopes. Record this necessary free-format/OBJ choice.
- [x] Check source structure, bounds, texture binding, solid silhouettes, distinct scale color areas and correspondence to the approved design.

## Task 2: Backup and runtime integration

- [x] Record current status and baseline hashes, and save changed runtime resources to `before/`.
- [x] Create `export-runtime.mjs` reading only this revision's editable models. Update eight model routes and native atlases/particle textures through existing OBJ/composite loaders.
- [x] Preserve display transforms/predicates and all Java behavior; remove glass children only from the replaced resource definitions, keeping old files in the backup/history.
- [x] Record output paths/hashes in `manifest.json`; guard repeat exports against overwriting newer external edits.

## Task 3: Actual previews, independent review and handoff

- [x] Render `preview.png`, interactive `preview.html`, and multiview/rotation review from exported OBJ and runtime PNGs. Do not use concept imagery as the model preview.
- [x] Inspect the actual eight models and fix visual mismatches while retaining the approved concept.
- [x] Read-only review of source/resource mapping, dimensions, normals, UVs and preservation evidence; independent worker review was unavailable and is not claimed.
- [x] Write `README.md` listing exact changes, current editables, backup, preview, reproduction steps and IDEA checks. Record limits honestly.

## Rulings and progress

- Work in the current workspace with a new isolated art directory and file snapshots. AGENTS prohibits Git mutations, so no worktree/commit workflow applies.
- User has approved the design and asked for implementation; proceed without another design or execution permission gate.
- Do not alter FULL_BRIGHT or other Java rendering behavior in this art-resource task; surface finish will be changed through geometry and opaque matte textures. Record the remaining lighting limitation.

- Completed: eight editable sources, 45 runtime replacements and backups, actual OBJ previews, axis-aware turntables, native pixel/UV/topology checks and handoff documentation.
- Ruling: helper agents became unavailable mid-task; root completed the geometry rewrite and final review. No independent approval is claimed.
- Ruling: connected UI tools reported no available browser, and native app control is unavailable; source/schema and exported-artwork checks are complete, while Blockbench GUI and IDEA game acceptance remain explicit follow-up checks.
