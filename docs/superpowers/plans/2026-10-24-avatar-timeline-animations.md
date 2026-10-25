# Avatar and Timeline Animation Implementation Plan

> **For agentic workers:** Use subagent-driven-development for the disjoint tasks below; user project rules override test/build/commit steps.

**Goal:** Implement the approved avatar transient crystals and timeline branch presentation while preserving avatar blur unchanged.

**Architecture:** Independent client renderers consume existing cast/effect/display state and server-confirmed visual events. One new `EntropyDefenseVisualPayload` carries avatar/timeline events without changing the existing condensation/breath protocol. A bounded server cast observer sends progress to other players; the local player retains predicted casting. Assets are authored cuboid models using existing textures and editable Blockbench sources.

**Tech Stack:** Minecraft1.21.1, NeoForge21.1.218, DragonSurvival2.0.51, Java21, existing baked-model rendering.

**Spec:** ../specs/2026-10-24-avatar-timeline-animation-design.md

## Global Constraints

- No build/test/Java/game/Gradle/datagen/dependency/Git/version changes; IDEA owns runtime acceptance.
- Keep `client/event/EntropyIceAvatarVisualEvent.java` unchanged byte-for-byte.
- Preserve previous dirty edits and model selections; no original textures edited.
- Spell state, damage, invulnerability and teleport timing remain authoritative and unchanged.
- Read-only source/resource/diff inspection only; model creation is explicitly authorized.

## Review Focus

- Canceled/shortened casts must not replay a success or restart the same animation every frame.
- Damage notifications cannot affect the damage transaction or trigger recursive settlement events.
- Removed projection state must distinguish consumption/escape/expiry; login or unload is not an ending.
- Local and remote movement, view switching and teleport cannot mix tick and interpolated coordinates.
- Many projections and rapid hits must have bounded local visual state and obey hidden/exiled/dead visibility.

## Tasks

- [x] **1. Assets** — Three registered cuboid resources and editable Blockbench sources, origin(8,8,8), ≤16-unit envelope. Core23 / prong39 / crack31 cubes. Offline PNG and self-contained motion preview included; no bitmap changes.
- [x] **2. Avatar** — New `EntropyAvatarCrystalRenderer` with actual hit direction/intensity, actual stack increments and settlement events through shared `EntropyDefenseVisualPayload`. Original blur file unchanged. First-person near-body models suppressed; event and cache lifetimes bounded.
- [x] **3. Timeline** — New `EntropyTimelineCrystalRenderer`, narrow live-display hooks and independent crystal birth counter. Explicit consumption, escape, expiry/replacement notifications preserve positions and selected index. Original ghost formation/orbit/render range retained; replacement tails do not duplicate whole dragons.
- [x] **4. Integration** — One new packet registered in `Entropy_ice_dragon`; helper `EntropyCrystalPresentation` and `EntropyDefenseCastVisualService` provide local/observer casting. README and species animation prose updated. New model and packet references inspected.
- [x] **5. Source/art review and handoff** — Independent read-only source review, model preview inspection, allowed diff/reference/resource checks and original blur hash comparison. Findings addressed; full file list and IDEA scenarios in `2026-10-24-avatar-timeline-delivery.md`.
- [ ] **IDEA acceptance (user)** — Compile; native Blockbench/game inspection; shortened/canceled casts, rapid damage, stack saturation, ordinary/last projection consumption, safety-filtered escape, high-entropy expiry, replacement, visibility/unload, two observers, first/third person and maximum projection count. Not run by Codex.

## Execution ledger

- Plan created; user already authorized execution of the discussed schemes. Work remains in the existing workspace under its Git restrictions.
- Relative approved model sizes are normalized to the existing16-unit skill model convention; this is an implementation choice, not a new player-facing scale.
- Initial implementation agents encountered quota errors; root implemented the Java/assets. Later independent source and preview agents completed their assigned reviews.
- Review corrected capped formation interpolation, rapid recast release handling, replacement double-ghost rendering and accidental narrowing of original ghost visibility.
- Actual DS2.0.51 class inspection established that remote `MagicData` does not provide observer cast progress. Added server snapshots every5ticks with cast epoch, elapsed/duration and cancellation. Corrections blend over frames; extrapolation is bounded and stale updates retire.
- Offline previews prompted tangent shard orientation, inward natural closure and two-sided prong detailing. Static inspection found all three editable/runtime geometries and UVs aligned, with existing texture references intact.
- No Java, Gradle, tests, Minecraft, dependency changes, Git writes or version edits performed.
