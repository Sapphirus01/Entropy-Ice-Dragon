# entropy_ice_scale

Target size budget: 16.5 x 21.5 x 2.7 Blockbench units (16 units = one block). User approved the proportions on 2026-09-20.

Format: Minecraft Java item, 32x32 material, per-face UV, translucent runtime rendering. Pivot convention: [8,8,8], local tip along +Y. No animation data; motion remains controlled by the existing display/entity code.

Design assumptions: solid low-poly crystal, symmetric back with the same material family; geometry is original and not copied from external models. Front/back relief and the midrib deliberately share a symmetric crystal thickness. Width and height are about 25% larger than the old rotated bounds.

Source of truth: plan.json. Generated with the installed blockbench-model-bridge scripts/plan_to_bbmodel.py; checked with scripts/validate_bbmodel.py. model.bbmodel carries the runtime display transforms and embedded texture in addition to the relative texture file.

Inspection status: static structure, UV and geometry review only. No available Blockbench UI; user approved static-only integration. Open model.bbmodel in Blockbench to accept/refine the result. Re-generating with the skill script will require re-adding the display transforms and embedded texture before release.
