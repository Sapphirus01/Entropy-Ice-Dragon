# Model Skill Animations Implementation Plan

> **For agentic workers:** Use subagent-driven-development for the independent tasks; preserve ownership boundaries and review integration before delivery.

**Goal:** Implement the five approved model-driven skill presentations after committing the previous art baseline.

**Architecture:** Client renderers draw resource-backed rigid parts using interpolated game time. Compact server-confirmed visual events distinguish success, absorbed damage and real breath pulses. Storm display positions and projectiles share authoritative orbit math.

**Tech Stack:** Java 21, Minecraft 1.21.1, NeoForge 21.1.218, resolved Dragon Survival 2.0.51, existing baked models/OBJ pipeline.

**Spec:** `docs/superpowers/specs/2026-10-23-model-skill-animations-design.md`

## Global Constraints

- No Gradle, Java, tests, builds, Minecraft, dependency updates or version changes.
- No dragon geometry/skin edits or added particle systems.
- Only the preceding reviewed baseline receives the requested commit/push.
- Keep runtime logs and unused art candidates local.
- Source/resource inspection does not establish runtime acceptance.

## Review Focus

- Interrupted/failed casts must never simulate inventory success.
- World changes, death and invisibility must retire client visual state.
- First-person centres stay clear and aim never waits for decorative easing.
- Storm left-click/refill slots do not lower finale count or duplicate launches.
- Server loading must not eagerly resolve client render classes.

## Tasks

- [x] Review and commit the previous formal art/skin resources (`ee05836`).
- [ ] Push baseline: two attempts failed with connection reset; the next escalation was not executed because automatic approval review exhausted its service quota.
- [x] Condensation/avatar: add `EntropySkillVisualPayload`, success/hit/settlement hooks and separate model renderers; retain HUD; inspect failure/cancel/expiry paths.
- [x] Breath assets: author reusable stepped vane and hollow-frame corner in `art/model-review/skill-animations-2026-10-23`; export isolated model resources using existing materials.
- [x] Breath renderer: add `EntropyBreathModelRenderer`, model registration, frame-interpolated deployment/release and server pulse response; keep 2/30 tick casts and existing channel logic.
- [x] Storm: supplement displays in final20ticks; synchronize formation, count and launch tangent; restrict finale to natural expiry and preserve damage/owner rules.
- [x] Inspect Java/resource references and diffs; document IDEA acceptance steps. Independent baseline review completed; implementation workers/review unavailable after service quota exhaustion. Implementation self-review only, no claim of independent approval.

## Execution notes

- Baseline commit: `ee05836`.
- Parallel implementation owns disjoint files. Root owns breath renderer, shared documentation and final integration; workers own storm, condensation/avatar/network, and new breath model resources respectively.
- Model dimensions are expressed relative to the existing fragment and scale assets; visual apparatus scales with the owning dragon. No changes to game collision sizes.
- TDD execution and native model/game checks are deferred under the explicit project rules. Do not claim these passed.
- Ruling: continue animation development after the failed push — the baseline is safely committed locally; remote connectivity/approval failure does not require repeating art work.
- Review fixes: preserve assigned storm ring slots when displays disappear; no added finale particles; keep release scale history except for a genuinely empty expiry fallback; rapid breath re-entry keeps its current opening; replace the piecewise spring with a continuous damped response.
