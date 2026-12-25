#!/usr/bin/env python3
"""Applies teacher corrections from review_sheet.csv back into pack.json."""
import csv
import json
import sys
from pathlib import Path

def main():
    root = Path(__file__).resolve().parents[2]
    pack_path = root / "app/src/main/assets/content/pack.json"
    csv_path = Path(sys.argv[1]) if len(sys.argv) > 1 else root / "tools/content/review_sheet.csv"
    pack = json.loads(pack_path.read_text(encoding="utf-8"))
    by_id = {it["id"]: it for it in pack["items"]}
    updated = 0
    with csv_path.open("r", encoding="utf-8-sig") as f:
        for row in csv.DictReader(f):
            it = by_id.get(row["id"])
            if not it:
                continue
            ok_val = (row.get("OK") or "").strip().lower()
            corr = (row.get("Correction") or "").strip()
            if corr:
                if it["kind"] == "READ_ALOUD":
                    it["text"] = corr
                else:
                    it["prompt"] = corr
            if ok_val in ("yes", "ok", "true", "1"):
                it["reviewed"] = True
                updated += 1
    pack_path.write_text(json.dumps(pack, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Marked {updated} items as reviewed=true")

if __name__ == "__main__":
    main()
