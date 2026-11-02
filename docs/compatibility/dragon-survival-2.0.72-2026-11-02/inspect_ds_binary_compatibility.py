"""Inspect existing classfiles and source Mixin anchors without executing Java.

Uses the project's existing standard-library classfile reader. Does not build,
load Java classes, install dependencies, or change either inspected artifact.
The compiled addon is a PRE-FIX snapshot, not validation of newly edited Java.
"""

import argparse
import collections
import hashlib
import json
from pathlib import Path
import re
import struct
import zipfile


ROOT = Path(__file__).resolve().parents[3]
PREFIX = "by/dragonsurvivalteam/dragonsurvival/"
reader = {"__name__": "classfile_reader"}
exec((ROOT / "art/ui-review/ui-followup-2026-11-01/inspect_classfile.py").read_text(), reader)
ClassFile = reader["ClassFile"]
instructions = reader["instructions"]


def code_references(parsed, attributes):
    if "Code" not in attributes:
        return
    raw = attributes["Code"]
    code = raw[8:8 + struct.unpack_from(">I", raw, 4)[0]]
    for offset, opcode, operands in instructions(code):
        if opcode not in (0x12, 0x13, 0x14, *range(0xB2, 0xBB)):
            continue
        index = operands[0] if opcode == 0x12 else struct.unpack(">H", operands[:2])[0]
        yield offset, opcode, parsed.resolve(index), parsed.pool[index]


class Archive:
    def __init__(self, path, addon):
        self.path = Path(path)
        self.jar = zipfile.ZipFile(path)
        self.names = set(self.jar.namelist())
        self.addon = addon
        self.cache = {}

    def get(self, owner):
        if owner in self.addon:
            return self.addon[owner]
        if owner not in self.cache:
            entry = owner + ".class"
            self.cache[owner] = ClassFile(self.jar.read(entry)) if entry in self.names else None
        return self.cache[owner]

    def resolve(self, owner, tag, name, descriptor, seen=None):
        seen = set() if seen is None else seen
        if owner in seen:
            return None
        seen.add(owner)
        parsed = self.get(owner)
        if parsed is None:
            return None
        for access, member, desc, _ in parsed.fields if tag == 9 else parsed.methods:
            if (member, desc) == (name, descriptor):
                return {"declaring_class": owner, "access": access}
        parents = ([parsed.resolve(parsed.super_class)] if parsed.super_class else [])
        parents += [parsed.resolve(interface) for interface in parsed.interfaces]
        for parent in parents:
            result = self.resolve(parent, tag, name, descriptor, seen)
            if result is not None:
                return result
        return None


def field_declarations(parsed):
    """Extract key/fieldOf call pairs, not complete Codec semantics."""
    result = []
    for _, _, _, attrs in parsed.methods:
        last_string = None
        for _, opcode, reference, entry in code_references(parsed, attrs):
            if opcode in (0x12, 0x13) and isinstance(entry, tuple) and entry[0] == 8:
                last_string = reference
            if any(word in reference for word in (" fieldOf ", " optionalFieldOf ")):
                result.append([last_string, reference])
    return result


def inspect_mixins(archives):
    result = []
    directory = ROOT / "src/main/java/by/sapphirus/entropy_ice_dragon/mixin"
    for source in sorted(directory.glob("*.java")):
        text = source.read_text(encoding="utf-8")
        imports = dict((fq.rsplit(".", 1)[1], fq.replace(".", "/"))
                       for fq in re.findall(r"import ([\w.]+);", text))
        match = re.search(r"@Mixin\(value = (\w+)\.class", text)
        if not match or not imports.get(match[1], "").startswith(PREFIX):
            continue
        owner = imports[match[1]]
        for injection in re.finditer(r"@(Inject|ModifyExpressionValue|WrapOperation)\(", text):
            block = text[injection.end():].split("private", 1)[0]
            method = re.search(r'method\s*=\s*"([^\"]+)"', block)
            if not method:
                continue
            signature = method[1]
            name, descriptor = signature.split("(", 1)
            descriptor = "(" + descriptor
            target = re.search(r'target\s*=\s*"L([^;]+);([^\"]+)"', block)
            target_ref = None
            if target:
                target_name, target_desc = target[2].split("(", 1)
                target_ref = target[1] + " " + target_name + " (" + target_desc
            required = re.search(r"require\s*=\s*(\d+)", block)
            row = {"mixin": source.name, "kind": injection[1], "owner": owner,
                   "method": signature, "target": target_ref,
                   "require": int(required[1]) if required else 1}
            for label, archive in archives.items():
                parsed = archive.get(owner)
                matching = [m for m in parsed.methods if m[1:3] == (name, descriptor)]
                count = sum(1 for m in matching for _, opcode, ref, _ in code_references(parsed, m[3])
                            if 0xB6 <= opcode <= 0xB9 and ref == target_ref)
                row[label] = {"method_found": len(matching) == 1,
                              "target_count": count if target_ref else None}
            result.append(row)
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("old_jar")
    parser.add_argument("new_jar")
    parser.add_argument("--output", required=True)
    args = parser.parse_args()
    classes = ROOT / "build/classes/java/main"
    addon = {p.relative_to(classes).as_posix()[:-6]: ClassFile(p.read_bytes())
             for p in classes.rglob("*.class")}
    old, new = Archive(args.old_jar, addon), Archive(args.new_jar, addon)
    references = collections.defaultdict(set)
    for caller, parsed in addon.items():
        for entry in parsed.pool:
            if not isinstance(entry, tuple) or entry[0] not in (9, 10, 11):
                continue
            owner = parsed.resolve(entry[1])
            _, name_index, desc_index = parsed.pool[entry[2]]
            name, descriptor = parsed.pool[name_index], parsed.pool[desc_index]
            resolved = old.resolve(owner, entry[0], name, descriptor)
            if owner.startswith(PREFIX) or (resolved and resolved["declaring_class"].startswith(PREFIX)):
                references[(owner, entry[0], name, descriptor)].add(caller)
    member_rows = []
    for (owner, tag, name, descriptor), callers in sorted(references.items()):
        member_rows.append({"owner": owner, "tag": tag, "name": name,
                            "descriptor": descriptor, "callers": sorted(callers),
                            "old": old.resolve(owner, tag, name, descriptor),
                            "new": new.resolve(owner, tag, name, descriptor)})
    schema_count, schema_changes = 0, []
    for entry in sorted(old.names & new.names):
        if not entry.startswith(PREFIX) or not entry.endswith(".class"):
            continue
        owner = entry[:-6]
        before, after = field_declarations(old.get(owner)), field_declarations(new.get(owner))
        schema_count += bool(before or after)
        if before != after:
            schema_changes.append({"class": owner,
                                   "removed": [v for v in before if v not in after],
                                   "added": [v for v in after if v not in before]})
    output = {
        "basis": "Existing pre-fix compiled addon classes; current source Mixin strings. No Java execution.",
        "limitations": "External inherited Minecraft/GeckoLib members are not resolved; Codec key scans do not execute decoding or prove semantics.",
        "artifacts": {label: {"path": str(archive.path),
                               "sha256": hashlib.sha256(archive.path.read_bytes()).hexdigest()}
                      for label, archive in (("old", old), ("new", new))},
        "member_reference_count": len(member_rows),
        "member_differences": [r for r in member_rows if r["old"] != r["new"]],
        "member_references": member_rows,
        "mixin_injections": inspect_mixins({"old": old, "new": new}),
        "codec_classes_with_field_declarations": schema_count,
        "codec_declaration_changes": schema_changes,
    }
    Path(args.output).write_text(json.dumps(output, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({"references": len(member_rows),
                      "differences": len(output["member_differences"]),
                      "mixin_injections": len(output["mixin_injections"]),
                      "codec_classes": schema_count,
                      "codec_declaration_changes": len(schema_changes)}))


if __name__ == "__main__":
    main()
