# Restrained model materials

**Goal:** Apply the user's chosen small revision: slightly reduce saturation and remove busy surface ornament, especially on the four ice scales.

**Scope:** Preserve all eight models' geometry, UVs, alpha, sizes, item routes, random appearance behavior, Java rendering, and project version. Work from existing editable native pixel sources.

**Approach:** Keep an immutable before snapshot. Simplify the scale front/back drawing layers and remove the small shell medallions from the missile and fragment. Mix each RGB color 12% toward its luminance without changing alpha. Synchronize editable PNGs, embedded BBmodel textures, and the existing runtime atlas layout through a texture-only exporter.

- [x] Snapshot current selected models/materials, runtime textures, manifest, and previews.
- [x] Revise the native material layers and export only the texture whitelist.
- [x] Update the editable model textures and revision metadata.
- [x] Render a same-camera before/after comparison from actual runtime OBJ and PNG assets.
- [x] Inspect geometry/UV/alpha, texture/atlas consistency, recorded hashes, and the Git diff scope with read-only checks.
- [x] Document changed files and the remaining IntelliJ visual checks.

Final resource inspection: 8 models, 42 native materials, 19 runtime textures, 29 unchanged geometry/routing files, and 70 matching output hash records. PNG comparison and current overview inspected; `git diff --check` returned 0. No baseline hashes were collected for unrelated pre-existing dirty files, so no byte-for-byte preservation claim is made for those files.

No Gradle, Java, game, test, dependency, Git write, or project-version operation is part of this task.
