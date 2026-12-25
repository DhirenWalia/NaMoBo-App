#!/usr/bin/env python3
"""Exports NaMoBo content items to a CSV review sheet for teachers."""
import csv
import json
from pathlib import Path

def main():
    root = Path(__file__).resolve().parents[2]
    pack = json.loads((root / "app/src/main/assets/content/pack.json").read_text(encoding="utf-8"))
    out_path = root / "tools/content/review_sheet.csv"
    with out_path.open("w", newline="", encoding="utf-8-sig") as f:
        writer = csv.writer(f)
        writer.writerow(["id", "class", "subject", "language", "prompt", "options", "answer", "hint", "explanation", "OK", "Correction", "Comment"])
        for it in pack["items"]:
            prompt = it.get("text") if it["kind"] == "READ_ALOUD" else it.get("prompt", "")
            opts = " | ".join(it.get("options", []))
            writer.writerow([
                it["id"], it["class"], it["subject"], it["lang"], prompt,
                opts, it.get("answer", ""), it.get("hint", ""), it.get("explanation", ""),
                "", "", ""
            ])
    print(f"Exported {len(pack['items'])} rows to {out_path}")

if __name__ == "__main__":
    main()
