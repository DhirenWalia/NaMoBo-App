#!/usr/bin/env python3
"""Validates NaMoBo content pack.json against Section 11.4 rules."""
import json
import re
import sys
from pathlib import Path

ID_RE = re.compile(r"^(MAT|ENG|HIN|EVS)-C[1-5]-[A-Z]{2,4}-\d{4}$")
DEVANAGARI_RE = re.compile(r"[\u0900-\u097F]")
WORD_COUNT_LIMITS = {1: (2, 5), 2: (3, 8), 3: (6, 15), 4: (10, 25), 5: (10, 25)}

def main():
    root = Path(__file__).resolve().parents[2]
    pack_path = root / "app/src/main/assets/content/pack.json"
    topics_path = root / "app/src/main/assets/content/topics.json"

    pack = json.loads(pack_path.read_text(encoding="utf-8"))
    topics_data = json.loads(topics_path.read_text(encoding="utf-8"))
    valid_topics = {(t["subject"], t["code"]) for t in topics_data["topics"]}

    errors = []
    seen_ids = set()
    seen_prompts = set()
    combo_counts = {}
    ra_counts = {}

    for i, item in enumerate(pack.get("items", [])):
        iid = item.get("id", "")
        if not ID_RE.match(iid):
            errors.append(f"[{i}] Bad ID: {iid}")
        if iid in seen_ids:
            errors.append(f"Duplicate ID: {iid}")
        seen_ids.add(iid)

        cls = item.get("class")
        subj = item.get("subject")
        lang = item.get("lang")
        kind = item.get("kind")
        fmt = item.get("format")
        topic = item.get("topic")
        diff = item.get("difficulty")

        if cls not in (1, 2, 3, 4, 5):
            errors.append(f"{iid}: invalid class {cls}")
        if (subj, topic) not in valid_topics:
            errors.append(f"{iid}: unknown topic ({subj}, {topic})")
        if diff not in (1, 2, 3, 4, 5):
            errors.append(f"{iid}: invalid difficulty {diff}")

        if kind == "READ_ALOUD":
            text = item.get("text", "").strip()
            if not text:
                errors.append(f"{iid}: missing text")
            words = [w for w in re.split(r"\s+", text.replace("।", "").replace("॥", "")) if w]
            lo, hi = WORD_COUNT_LIMITS[cls]
            if not (lo <= len(words) <= hi):
                errors.append(f"{iid}: read-aloud word count {len(words)} outside [{lo},{hi}]: {text}")
            if lang == "hi" and not DEVANAGARI_RE.search(text):
                errors.append(f"{iid}: Hindi read-aloud missing Devanagari")
            if lang == "en" and DEVANAGARI_RE.search(text):
                errors.append(f"{iid}: English read-aloud has Devanagari")
            norm_p = re.sub(r"\s+", " ", text.lower())
            if (lang, norm_p) in seen_prompts:
                errors.append(f"{iid}: duplicate read-aloud text: {text}")
            seen_prompts.add((lang, norm_p))
            key = (cls, lang)
            ra_counts[key] = ra_counts.get(key, 0) + 1
        else:
            prompt = item.get("prompt", "").strip()
            max_len = 60 if cls in (1, 2) else 120
            if not prompt or len(prompt) > max_len:
                errors.append(f"{iid}: prompt length {len(prompt)} > {max_len}: {prompt}")
            if lang == "hi" and not DEVANAGARI_RE.search(prompt) and not DEVANAGARI_RE.search(item.get("ttsText", "")):
                errors.append(f"{iid}: Hindi item missing Devanagari in prompt/ttsText")
            if lang == "en" and DEVANAGARI_RE.search(prompt):
                errors.append(f"{iid}: English item has Devanagari: {prompt}")
            if fmt in ("MCQ", "PATTERN", "ODD_ONE_OUT", "SEQUENCE"):
                opts = item.get("options", [])
                ans = item.get("answer", "")
                if len(opts) not in (3, 4) or len(set(opts)) != len(opts):
                    errors.append(f"{iid}: options must be 3-4 distinct values: {opts}")
                if ans not in opts:
                    errors.append(f"{iid}: answer '{ans}' not in options {opts}")
            elif fmt == "NUMBER":
                ans = item.get("answer", "")
                if not ans.isdigit() or not (0 <= int(ans) <= 9999):
                    errors.append(f"{iid}: NUMBER answer invalid: {ans}")
            else:
                errors.append(f"{iid}: unknown format {fmt}")

            norm_p = re.sub(r"\s+", " ", prompt.lower())
            if (cls, subj, lang, norm_p) in seen_prompts:
                errors.append(f"{iid}: duplicate prompt: {prompt}")
            seen_prompts.add((cls, subj, lang, norm_p))
            key = (cls, subj, lang)
            combo_counts[key] = combo_counts.get(key, 0) + 1

    # Verify minimum counts per Section 11.2
    for cls in range(1, 6):
        for (subj, lang) in [("MATHS", "en"), ("MATHS", "hi"), ("EVS", "en"), ("EVS", "hi"), ("ENGLISH", "en"), ("HINDI", "hi")]:
            c = combo_counts.get((cls, subj, lang), 0)
            if c < 30:
                errors.append(f"Combo (C{cls}, {subj}, {lang}) has only {c} items (need >= 30)")
        for lang in ("en", "hi"):
            c = ra_counts.get((cls, lang), 0)
            if c < 20:
                errors.append(f"Read-aloud (C{cls}, {lang}) has only {c} items (need >= 20)")

    print(f"Total items: {len(pack.get('items', []))}")
    print(f"Quiz/Puzzle combos: {len(combo_counts)}, min={min(combo_counts.values()) if combo_counts else 0}")
    print(f"Read-aloud combos: {len(ra_counts)}, min={min(ra_counts.values()) if ra_counts else 0}")
    if errors:
        print(f"VALIDATION FAILED ({len(errors)} errors):")
        for e in errors[:30]:
            print("  -", e)
        sys.exit(1)
    print("VALIDATION PASSED: 0 errors")

if __name__ == "__main__":
    main()
