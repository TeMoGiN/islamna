"""Report, and optionally apply, the split of records that hold two adhkar in one string.

The rule is the one in tools/generate_adhkar.py: a record is divided at its own
sentence boundary when the sentence after it opens a new supplication. Nothing is
added, removed or reworded; the text is only cut where the record already ends a
sentence.
"""
import json
import re
import sys

OPENERS = (
    'اللهم', 'اللَّهُمَّ', 'أعوذ', 'أَعُوذُ', 'أستغفر', 'أَسْتَغْفِرُ', 'سبحان', 'سُبْحَانَ',
    'الحمد', 'الْحَمْدُ', 'بسم الله', 'بِسْمِ اللَّهِ', 'حسبي', 'حَسْبِيَ', 'رضيت', 'رَضِيتُ',
    'لا إله', 'لاَ إِلَهَ',
)


def split_merged(text):
    parts = []
    rest = text
    while True:
        cut = None
        for match in re.finditer(r'\.\s+', rest):
            tail = rest[match.end():]
            if any(tail.startswith(opener) for opener in OPENERS):
                cut = match.end()
                break
        if cut is None:
            parts.append(rest)
            return [p.strip() for p in parts if p.strip()]
        parts.append(rest[:cut])
        rest = rest[cut:]


path = sys.argv[1]
apply = len(sys.argv) > 2 and sys.argv[2] == '--apply'
data = json.load(open(path, encoding='utf-8'))
total = 0
for setname, rows in data.items():
    if setname == 'source' or not isinstance(rows, list):
        continue
    hits = []
    for i, row in enumerate(rows):
        parts = split_merged(row['text'])
        if len(parts) > 1:
            hits.append((i, row, parts))
    if not hits:
        continue
    print('%s: %d of %d records hold more than one dhikr' % (setname, len(hits), len(rows)))
    for i, row, parts in hits:
        print('  record %d, repeat %s, %d parts' % (i, row['repeat'], len(parts)))
        for p in parts:
            print('     -', p[:70])
    total += len(hits)

print('total records affected:', total)

if apply:
    for setname, rows in data.items():
        if setname == 'source' or not isinstance(rows, list):
            continue
        out = []
        for row in rows:
            parts = split_merged(row['text'])
            if len(parts) == 1:
                out.append(row)
            else:
                for p in parts:
                    out.append({'text': p, 'repeat': row['repeat']})
        data[setname] = out
    json.dump(data, open(path, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    print('written:', path)
