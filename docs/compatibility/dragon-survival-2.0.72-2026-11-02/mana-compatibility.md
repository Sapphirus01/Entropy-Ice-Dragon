# Mana compatibility changes

Date: 2026-11-02. Scope: compile against the existing Dragon Survival 2.0.51 dependency while adapting to its 2.0.72 runtime API. No dependency or build configuration changes.

## Evidence

Inspected the exact JAR class files with the existing read-only Python parser `art/ui-review/ui-followup-2026-11-01/inspect_classfile.py`; no Java or javap was invoked.

| Artifact | SHA-256 |
| --- | --- |
| Existing Gradle cache `curse.maven/dragons-survival-420799/7296733/.../dragons-survival-420799-7296733.jar` (2.0.51) | `B16904B6F5CC4ACDD6BC96FEDF9FA3A1C88575C67305D7CF6898C322676305FD` |
| `other/compatibility/dragon-survival-2.0.72-2026-11-02/DragonSurvival-1.21.1-v2.0.72-01.11.2026-all.jar` | `444090A31D9633B6784268FB2AD4719AB18AA30E8F619E8982C45F7EC15A5B37` |

- 2.0.51 has `ManaHandler.getCurrentMana(Player): float`; it returns the minimum of `MagicData.getCurrentMana()` and `ManaHandler.getMaxMana(Player)`. 2.0.72 removes this static method.
- Both versions retain public `MagicData.getData(Player)`, `MagicData.getCurrentMana()`, `ManaHandler.getMaxMana(Player)`, and `ManaHandler.replenishMana(Player, float)`.
- 2.0.72 introduces `MagicData.getAvailableMana()`: current mana less reserved mana, bounded below by zero. Its `getMaxMana` also excludes reserved mana. The tooltip must compare available mana with this available maximum; using raw current mana would understate restoration while mana is reserved. 2.0.51 has no `getAvailableMana()` method.
- The `SyncMana` constructor changes from `(float)` in 2.0.51 to `(float, boolean)` in 2.0.72. The second parameter is `fullSync`: true sets the client's complete current value; false adjusts it by a delta. These addon call sites send complete values, so they require true.
- 2.0.72 `ManaHandler.replenishMana` delegates to `MagicData.adjustMana`, then `setCurrentMana`; those methods do not send a packet themselves. The inspected `DragonAbilityInstance.tickActions` still invokes `ManaHandler.consumeMana(Player, float)` first for the initial payment, then separately for continuous payment.
- Resolving constant-pool operands to their referenced names makes the complete `DragonAbilityInstance.tickActions` instruction sequence identical between these two JARs (161 instructions); `hasEnoughMana` is also identical (11 instructions). Initial cost remains at offset 143 and initial `consumeMana` at 148; continuous `consumeMana` remains at 251. The existing ordinal-0 wrapper therefore still discounts only the initial cost at the original payment point. The preview modifier still discounts the same initial-cost expression before DS checks available mana. The adapter sends raw current mana as a full replacement after payment; it does not send the tooltip's available-mana value.

## Edited files

- `src/main/java/by/sapphirus/entropy_ice_dragon/compat/DragonSurvivalManaCompat.java` (new): caches the optional available-mana accessor and the supported public packet constructor. Reflection is limited to the two changed API surfaces; unsupported constructor signatures fail explicitly. Full-value packets use the runtime version's own codec and constructor.
- `src/main/java/by/sapphirus/entropy_ice_dragon/client/event/EntropyFoodTooltipEvent.java`: uses the adapter for available mana instead of the removed static getter.
- `src/main/java/by/sapphirus/entropy_ice_dragon/mixin/DragonAbilityCastingMixin.java`: uses the adapter at the existing post-payment sync point. Server-only payment, stored mana consumption, pulse handling, and charge timing are unchanged.
- `src/main/java/by/sapphirus/entropy_ice_dragon/service/EntropyFoodService.java`: uses the adapter at the existing food sync point. Server mutation, immediate food sync, periodic slow-food sync, and final-tick sync are unchanged.

Original versions of the three existing files are preserved under `before/` with their project-relative paths.

## Review and remaining IntelliJ checks

Only source/diff review, read-only class-file inspection, and file hashes were performed. No Gradle, Java, build, test, Minecraft launch, dependency change, or Git write command was run. These changes are not claimed to have passed compilation or gameplay acceptance.

In IntelliJ IDEA, compile with the existing dependency, then verify both supported runtime versions separately: food tooltips near full mana and with passive mana reservations; immediate and gradual mana recovery; stored-mana initial costs; Chaos Pulse charge timing; one-time server payment and client mana synchronization under multiplayer latency. In 2.0.72, confirm a full sync replaces the client value rather than adding it. Dedicated-server loading also remains to be checked.
