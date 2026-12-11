#!/usr/bin/env python3
"""Writes the two reminder lines from the app's own Quran asset.

The text is never typed by hand: it is cut out of surah 18 verse 24 exactly as the
mushaf shows it, so the notification and the mushaf agree character for character.

Source: app/src/main/assets/quran/018.json (the bundled mushaf text).
Regenerate with: python3 tools/make_adhkar_verses.py
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app/src/main/assets/quran/018.json")
OUT = os.path.join(ROOT, "app/src/main/assets/adhkar_reminder.json")

verse = json.load(open(SRC, encoding="utf-8"))[23]  # 18:24

# the two phrases, found by their first word inside the verse
i = verse.index("وَٱذْكُر")
j = verse.index("وَقُلْ")
first = verse[i:j].strip()
second = verse[j:].strip()

data = {
    "surah": 18,
    "ayah": 24,
    "lines": [first, second],
    "source": "app/src/main/assets/quran/018.json",
    "note": "Cut from the bundled mushaf text; do not edit by hand.",
}
with open(OUT, "w", encoding="utf-8") as f:
    json.dump(data, f, ensure_ascii=False, indent=2)
print("wrote", OUT)
print("line1:", first)
print("line2:", second)
print("chars:", len(first), len(second))
