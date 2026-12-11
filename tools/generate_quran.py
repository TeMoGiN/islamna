#!/usr/bin/env python3
"""Build app/src/main/assets/quran.json from the Tanzil Uthmani text.

Source: tanzil.net, Quran text type "Uthmani" with pause marks, plain text with
aya numbers ("sura|aya|text"). Terms of Use: verbatim copies may be copied and
distributed, the text may not be changed, and the source must be indicated with
a link to tanzil.net. Recorded in QURAN-DATA.md and in the asset's source block.
Sura names come from tanzil.net/res/text/metadata/quran-data.xml (cc-by).
"""
import json
import os
import re
import sys
import xml.etree.ElementTree as ET

TXT = sys.argv[1] if len(sys.argv) > 1 else '/tmp/quran/uthmani.txt'
META = sys.argv[2] if len(sys.argv) > 2 else '/tmp/quran/data.xml'
OUT = sys.argv[3] if len(sys.argv) > 3 else 'app/src/main/assets/quran.json'

DIAC = re.compile(r'[\u0617-\u061A\u064B-\u0652\u0670\u06D6-\u06ED]')


def bare(s):
    return DIAC.sub('', s)


BASMALAH = 'بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ'
BASMALAH_BARE = bare(BASMALAH)


def split_basmalah(text):
    """Remove a leading basmalah from an ayah and return the rest.

    The Tanzil text we download prefixes the basmalah to ayah 1 of every surah
    except الفاتحة (where it is ayah 1) and التوبة (which has none). It is not part
    of those ayahs, so it is split off here once, and the index records that the
    surah has one, rather than every screen trying to match the string.
    """
    matched = 0
    for i, ch in enumerate(text):
        if DIAC.match(ch):
            continue
        if matched >= len(BASMALAH_BARE) or bare(ch) != BASMALAH_BARE[matched]:
            return None
        matched += 1
        if matched == len(BASMALAH_BARE):
            # skip the diacritics that belong to the basmalah's last letter
            rest = re.sub(r'^[\u0617-\u061A\u064B-\u0652\u0670\u06D6-\u06ED]+', '', text[i + 1:])
            return rest.lstrip(' .,،')
    return None


names = {}
root = ET.parse(META).getroot()
for s in root.iter('sura'):
    names[int(s.get('index'))] = s.get('name')

ayahs = {}
for line in open(TXT, encoding='utf-8'):
    line = line.strip()
    if not line or line.startswith('#') or '|' not in line:
        continue
    sura, aya, text = line.split('|', 2)
    ayahs.setdefault(int(sura), []).append(text.strip())

surahs = []
for n in sorted(ayahs):
    rows = ayahs[n]
    has_basmalah = False
    if n != 1 and n != 9 and rows:
        rest = split_basmalah(rows[0])
        if rest:
            rows = [rest] + rows[1:]
            has_basmalah = True
    surahs.append({'n': n, 'name': names.get(n, ''), 'basmalah': has_basmalah, 'ayahs': rows})

out = {
    'source': {
        'text': 'Tanzil Quran Text (Uthmani, with pause marks)',
        'url': 'https://tanzil.net/download/',
        'downloaded': '2026-12-11',
        'terms': 'verbatim copies may be distributed; text may not be changed; source must be indicated with a link to tanzil.net',
        'metadata': 'tanzil.net/res/text/metadata/quran-data.xml (cc-by)',
    },
    'surahs': surahs,
}
# One small file per surah plus a tiny index. Parsing 1.35 MB in one go on a
# low-memory phone is what made the reader fail to open; this keeps every parse
# to at most a few tens of kilobytes and lets the list work without the text.
base = os.path.dirname(OUT)
os.makedirs(os.path.join(base, 'quran'), exist_ok=True)
index = {'source': out['source'], 'surahs': []}
for s in surahs:
    name = 'quran/%03d.json' % s['n']
    with open(os.path.join(base, name), 'w', encoding='utf-8') as f:
        json.dump(s['ayahs'], f, ensure_ascii=False, separators=(',', ':'))
    index['surahs'].append({
        'n': s['n'], 'name': s['name'], 'count': len(s['ayahs']), 'basmalah': s['basmalah']
    })

with open(os.path.join(base, 'quran-index.json'), 'w', encoding='utf-8') as f:
    json.dump(index, f, ensure_ascii=False, separators=(',', ':'))

print('surahs', len(surahs), 'ayahs', sum(len(s['ayahs']) for s in surahs))
print('index bytes', os.path.getsize(os.path.join(base, 'quran-index.json')))
biggest = max(surahs, key=lambda x: len(''.join(x['ayahs'])))
print('largest surah file bytes approx', len(json.dumps(biggest['ayahs'], ensure_ascii=False).encode()))
