#!/usr/bin/env python3
"""Align every adhkar card in the app to its entry in the Hisn al-Muslim dataset.

The app's cards are not a one-to-one copy of the dataset: the Quls and the tahlil pair were
split into separate cards, and the evening set was generated from the bracketed evening
variants inside the morning entries. So the alignment is built here once and written to
/tmp/adhkar-align.json, and the verification pass reads it instead of guessing.

Usage: python3 tools/align_adhkar.py [--hisn /tmp/hisn/ar.json]
"""
import json, io, re, sys, difflib

STRIP = re.compile('[\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed\u0640]')
FOLD = str.maketrans({'ٱ':'ا','أ':'ا','إ':'ا','آ':'ا','ى':'ي','ة':'ه','ؤ':'و','ئ':'ي'})

def norm(t):
    t = STRIP.sub('', t).translate(FOLD)
    t = re.sub(r'[^\u0621-\u064a ]', ' ', t)
    return re.sub(r'\s+', ' ', t).strip()

def entries(hisn):
    out = []
    for si, sec in enumerate(hisn):
        for ei, e in enumerate(sec.get('array') or []):
            if isinstance(e, dict) and e.get('text'):
                out.append({'section': si, 'entry': ei, 'raw': e['text'], 'norm': norm(e['text'])})
    return out

def main():
    hisn_path = '/tmp/hisn/ar.json'
    args = sys.argv[1:]
    if '--hisn' in args:
        hisn_path = args[args.index('--hisn') + 1]
    app = json.load(io.open('app/src/main/assets/adhkar.json', encoding='utf-8'))
    hisn = entries(json.load(io.open(hisn_path, encoding='utf-8')))
    mapping, unmatched = {}, []
    for setname in [k for k in app if k != 'source']:
        mapping[setname] = {}
        for i, card in enumerate(app[setname]):
            a = norm(card['text'])
            if not a:
                unmatched.append((setname, i, 0.0))
                continue
            best, ratio = None, 0.0
            for h in hisn:
                # cheap prefilter: share at least two long words
                aw = set(w for w in a.split() if len(w) > 3)
                hw = set(w for w in h['norm'].split() if len(w) > 3)
                if len(aw & hw) < 2 and len(aw) > 3:
                    continue
                r = difflib.SequenceMatcher(None, a, h['norm']).ratio()
                # a card that only drops or adds the count words, or that quotes part of a
                # longer entry, still belongs to that entry: containment is a strong match
                if a in h['norm'] or h['norm'] in a:
                    r = max(r, 0.9)
                if r > ratio:
                    best, ratio = h, r
            if best is not None and ratio >= 0.75:
                mapping[setname][str(i)] = {'section': best['section'], 'entry': best['entry'], 'ratio': round(ratio, 3)}
            else:
                unmatched.append((setname, i, round(ratio, 3)))
    io.open('/tmp/adhkar-align.json', 'w', encoding='utf-8').write(json.dumps(mapping, ensure_ascii=False, indent=1))
    total = sum(len(app[k]) for k in app if k != 'source')
    print(f'cards {total}, aligned {total - len(unmatched)}, unmatched {len(unmatched)}')
    for u in unmatched:
        print('  unmatched', u)

if __name__ == '__main__':
    main()
