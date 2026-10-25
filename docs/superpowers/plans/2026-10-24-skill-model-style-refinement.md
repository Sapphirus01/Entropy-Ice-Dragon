# Skill Model Style Refinement Implementation Plan

> **For agentic workers:** Follow subagent-driven-development within the existing workspace; explicit project prohibitions override build/test/commit steps.

**Goal:** Apply the requested avatar size/view change, bring five supplemental models into the approved eight-model style, and provide timeline animation choices.

**Architecture:** Retain existing rendering and model resource names. Author bounded layered crystal geometry and continuous face UVs over unchanged official atlases. Preserve old resources for comparison. No new gameplay or timeline timing.

**Tech Stack:** Existing Minecraft1.21.1 / NeoForge / Dragon Survival models; editable BBmodel, vanilla elements, Python/PIL and existing offline rasterizer.

**Spec:** ../specs/2026-10-24-skill-model-style-refinement.md

## Constraints and review focus

- No Gradle, Java, tests, game, dependencies, Git writes or version edits.
- Preserve avatar blur; first-person visibility must not turn world effects into a screen-locked overlay.
- Keep model dimensions/pivots, and leave all eight formal reference resources byte-identical.
- Actual current texture pixels must match embedded BBmodel previews; use geometry-sized, continuous UVs and material roles per face.
- View front/back/side and assembled forms; inspect small silhouette and partial-face hiding. No runtime claims from offline rendering.

## Tasks

- [x] Avatar: `EntropyAvatarCrystalRenderer.java`,1.30 multiplier and local first-person camera clearance; review all fragment call sites. Hit cracks keep their existing external-view restriction.
- [x] Models: `art/model-review/skill-style-refinement-2026-10-24/` contains authoring source, five BBmodels/plans, old copies, inspection and comparison; update only five corresponding entity-model JSONs.
- [x] Art review: actual-model old/new comparisons, coherent texture density, facet roles, retained dimensions envelope/pivots, preserved45 formal resources. Broadened exile arms and crack branches after visual review.
- [x] Delivery: update README and narrowly affected animation documentation; explain three concrete timeline motion alternatives and recommendation without claiming they are implemented.
- [ ] IDEA acceptance by user: compile/resource load; first-person angle and near-camera clearance; moving/rotating model look and max branches performance.
