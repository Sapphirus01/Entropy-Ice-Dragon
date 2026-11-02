# Temporal dragon projection renderer compatibility

Date: 2026-11-02. Scope: `TemporalDragonProjectionRenderer.java` only.

## Evidence

- Existing compile artifact: Dragon Survival 2.0.51, CurseForge file `7296733`, at `C:/Users/Administrator/.gradle/caches/modules-2/files-2.1/curse.maven/dragons-survival-420799/7296733/996ecb9bfaed07eca7d8ac8cc74a98a1fcd5cdef/dragons-survival-420799-7296733.jar`. SHA-256: `B16904B6F5CC4ACDD6BC96FEDF9FA3A1C88575C67305D7CF6898C322676305FD`.
- Target artifact: Dragon Survival 2.0.72, CurseForge file `9398330`, at `other/compatibility/dragon-survival-2.0.72-2026-11-02/DragonSurvival-1.21.1-v2.0.72-01.11.2026-all.jar`. SHA-256: `444090A31D9633B6784268FB2AD4719AB18AA30E8F619E8982C45F7EC15A5B37`.
- Class declarations and instruction references were read with the existing Python standard-library parser `art/ui-review/ui-followup-2026-11-01/inspect_classfile.py`; no JVM was started.
- Matching upstream source was inspected at commit [`7623d8435bd5dad4a05f9fb55a964a1941f79194`](https://github.com/DragonSurvivalTeam/DragonSurvival/tree/7623d8435bd5dad4a05f9fb55a964a1941f79194). Local audit-only copies of `MovementData.java`, `DragonRenderer.java`, `DragonModel.java`, and `DragonAnimationState.java` are under the existing `other/compatibility/.../upstream-source` cache. They are evidence, not addon source or distributable assets.

The old artifact exposes three public double fields: `headYawLastFrame`, `headPitchLastFrame`, and `bodyYawLastFrame`. The new artifact exposes equivalent `headYawLastTick`, `headPitchLastTick`, and `bodyYawLastTick` fields instead. In both artifacts, `MovementData.set(...)` copies the prior current angles to these fields (bytecode offsets 5, 13, and 21). A direct reference to any old field therefore risks `NoSuchFieldError` at the newer runtime.

The old `DragonModel.applyMolangQueries(...)` reads the last-frame body yaw, head yaw, and head pitch at bytecode offsets 154, 177, and 200. Removing the history override entirely would change the old-version projection's procedural animation input. The adapter retains it.

In the new source, `DragonModel.applyMolangQueries(...)` and `DragonRenderer.setupRender(...)` / `getModelOffset(...)` use current `MovementData` angles when `dragon.isInInventory` is true, bypassing the persistent `dragon.animationState`. The existing projection inventory flag therefore still allows the requested facing and pitch overrides without altering that animation history. New bone offset, rotation, and freshness caches also skip inventory renders (`postRender`, `renderCubesOfBone`, `updateBoneRotation`). Existing restoration of public `BONE_POSITIONS` remains needed for the older renderer.

## Change

- Replaced nine direct field reads/writes with a private `MovementPoseHistory` snapshot in the existing renderer. Its three reflected fields are resolved once, preferring the tick names and falling back to the frame names; only public doubles are accepted. Unknown layouts fail explicitly rather than silently dropping pose isolation.
- Snapshot capture occurs before any state mutation. Temporary current-angle, historical-angle, flight-rotation and inventory-state mutations now occur inside the existing `try/finally`.
- Retained pitch transform, scale, tint, render-type selection, animation controller use, matrix push/pop, and restoration of current angles, movement/dragon flight rotations, inventory state and bone positions. Historical angles are restored after the non-reflective cleanup.
- Original file backup: `before/src/main/java/by/sapphirus/entropy_ice_dragon/entity/client/TemporalDragonProjectionRenderer.java`. Original and backup SHA-256 both equal `4B3BCC1BCD02B975565BBBEA7B9CD220F762C5C3D193372FB9BDCFCFA853A137`.

## Acceptance boundary

Only read-only source, artifact and diff inspection was performed. No Gradle, Java, build, test, Minecraft, dependency update, generated-file edit, or Git-state-changing command was run.

In IntelliJ IDEA, compile against the existing 2.0.51 dependency, then validate the resulting addon in the intended 2.0.72 environment. Exercise the timeline-crystal ghost, area attack projections, living projections and orbiting mirror images. Confirm facing/pitch, tint, scale and attack playback; turn/move the owner while projections are present and after they disappear; check the owner's head/body/flight pose and bone-driven effects for jumps. Confirm the log has no missing-field failure. Runtime rendering and visual acceptance remain unverified.
