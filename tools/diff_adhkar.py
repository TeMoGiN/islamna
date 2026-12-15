#!/usr/bin/env python3
"""Word-level difference between each app card and the Hisn al-Muslim entry it aligns to.

Reads tools/adhkar-align.json (built by align_adhkar.py). Diacritics and orthographic
variants are folded away first, so what remains is a real difference in wording or count,
not a spelling convention. Prints one line per card that differs.
"""
import json, io, re, difflib

# U+0670 (superscript alef) is how the mushaf writes a long alef: fold it to alef rather
# than dropping it, or «سُبْحَٰنَ» reads as a different word from «سُبْحَانَ».
SUPERS = re.compile('\u0670')
STRIP = re.compile('[\u0610-\u061a\u064b-\u065f\u06d6-\u06ed\u0640]')
FOLD = str.maketrans({'ٱ':'ا','أ':'ا','إ':'ا','آ':'ا','ى':'ي','ة':'ه','ؤ':'و','ئ':'ي'})
COUNT = {'مائه','مئه','مره','مرات','عشر','ثلاث','ثلاثا','سبع','اربع','خمس','مائه','الف','يوم','اليوم','الليله','ليله','صباح','مساء'}

def toks(t):
    t = SUPERS.sub('ا', t)
    t = STRIP.sub('', t).translate(FOLD)
    t = re.sub(r'[\[\]\(\)﴿﴾]', ' ', t)
    t = re.sub(r'[^\u0621-\u064a ]', ' ', t)
    return [w for w in re.sub(r'\s+', ' ', t).split() if w]

def main():
    app = json.load(io.open('app/src/main/assets/adhkar.json', encoding='utf-8'))
    hisn = json.load(io.open('/tmp/hisn/ar.json', encoding='utf-8'))
    mapping = json.load(io.open('tools/adhkar-align.json', encoding='utf-8'))
    diffs = 0
    for setname, cards in mapping.items():
        for idx, m in sorted(cards.items(), key=lambda kv: int(kv[0])):
            a = toks(app[setname][int(idx)]['text'])
            src = hisn[m['section']]['array'][m['entry']]['text']
            s = toks(src)
            sm = difflib.SequenceMatcher(None, s, a)
            ops = [op for op in sm.get_opcodes() if op[0] != 'equal']
            real = []
            for tag, i1, i2, j1, j2 in ops:
                gone, came = s[i1:i2], a[j1:j2]
                # a difference made only of count words is the repeat field, not a defect
                if set(gone) <= COUNT | {''} and set(came) <= COUNT | {''}:
                    continue
                real.append((tag, ' '.join(gone), ' '.join(came)))
            if real and m['ratio'] >= 0.97:
                diffs += 1
                print(f'\n{setname}[{int(idx)}]  repeat={app[setname][int(idx)]["repeat"]}  align={m["ratio"]}')
                for tag, gone, came in real[:4]:
                    print(f'   {tag}: source «{gone[:70]}»  app «{came[:70]}»')
    print(f'\ncards with a real wording difference: {diffs}')

if __name__ == '__main__':
    main()
