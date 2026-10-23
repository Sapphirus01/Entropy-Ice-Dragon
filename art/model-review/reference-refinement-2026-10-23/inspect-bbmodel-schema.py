"""Inspect native model JSON; does not launch Blockbench or run project tests."""
import hashlib
import importlib.util
import json
from pathlib import Path
import sys

sys.dont_write_bytecode = True
root = Path(__file__).resolve().parent
validator = Path("C:/Users/Administrator/.codex/skills/blockbench-model-bridge/scripts/validate_bbmodel.py")
spec = importlib.util.spec_from_file_location("bbcheck", validator)
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)
rows = []
for model in sorted((root / "models").glob("*/model.bbmodel")):
    errors, warnings = module.validate_model(json.loads(model.read_text(encoding="utf-8")))
    rows.append({
        "path": model.relative_to(root).as_posix(),
        "sha256": hashlib.sha256(model.read_bytes()).hexdigest(),
        "errors": errors,
        "warnings": warnings,
    })
report = {
    "validator": str(validator),
    "validator_sha256": hashlib.sha256(validator.read_bytes()).hexdigest(),
    "models": rows,
    "passed": len(rows) == 8 and all(not row["errors"] for row in rows),
    "scope": "File structure inspection only; no Blockbench GUI or Minecraft run",
}
(root / "blockbench-schema-check.json").write_text(
    json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
)
print(json.dumps({"models": len(rows), "passed": report["passed"], "warnings": sum(len(row["warnings"]) for row in rows)}))
sys.exit(0 if report["passed"] else 1)
