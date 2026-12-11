#!/usr/bin/env python3
"""Build app/src/main/assets/quran-pages.json from the Tanzil metadata.

Page and juz boundaries come from tanzil.net/res/text/metadata/quran-data.xml
(the <pages> and <juzs> sections), so the division is the standard 604-page
Madinah one and nothing is invented here. The ayah list is only references; the
text itself stays in assets/quran/NNN.json and is read per surah.
"""
import json
import os
import sys
import xml.etree.ElementTree as ET

META = sys.argv[1] if len(sys.argv) > 1 else '/tmp/quran/data.xml'
INDEX = sys.argv[2] if len(sys.argv) > 2 else 'app/src/main/assets/quran-index.json'
OUT = sys.argv[3] if len(sys.argv) > 3 else 'app/src/main/assets/quran-pages.json'

root = ET.parse(META).getroot()
pages = [(int(p.get('index')), int(p.get('sura')), int(p.get('aya'))) for p in root.find('pages')]
juzs = [(int(j.get('index')), int(j.get('sura')), int(j.get('aya'))) for j in root.find('juzs')]
index = json.load(open(INDEX, encoding='utf-8'))
names = {s['n']: s['name'] for s in index['surahs']}
counts = {s['n']: s['count'] for s in index['surahs']}

# the whole mushaf as one ordered list of references
flat = []
for s in sorted(counts):
    for a in range(1, counts[s] + 1):
        flat.append((s, a))
pos = {ref: i for i, ref in enumerate(flat)}

starts = [pos[(s, a)] for (_, s, a) in pages] + [len(flat)]
juz_start = [(j, pos[(s, a)]) for (j, s, a) in juzs]

out = []
for i, (number, _, _) in enumerate(pages):
    first, last = starts[i], starts[i + 1] - 1
    if first > last:
        continue
    juz = 1
    for j, at in juz_start:
        if at <= first:
            juz = j
    surahs = []
    for (s, _a) in flat[first:last + 1]:
        if not surahs or surahs[-1] != s:
            surahs.append(s)
    out.append({
        'p': number,
        'juz': juz,
        'surahs': [{'n': s, 'name': names[s]} for s in surahs],
        'first': list(flat[first]),
        'last': list(flat[last]),
    })

data = {
    'source': {
        'pages': 'tanzil.net/res/text/metadata/quran-data.xml (<pages>, 604 pages)',
        'juz': 'tanzil.net/res/text/metadata/quran-data.xml (<juzs>, 30 juz)',
        'downloaded': '2026-12-11',
        'terms': 'metadata is cc-by per the file header; the text it points at is the Tanzil text under its own terms',
    },
    'pages': out,
}
os.makedirs(os.path.dirname(OUT), exist_ok=True)
json.dump(data, open(OUT, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print('pages', len(out), 'bytes', os.path.getsize(OUT))
print('page 1', out[0])
print('page 2', out[1])
print('page 293', out[292])
print('page 604', out[-1])
