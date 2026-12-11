#!/usr/bin/env python3
"""Put the basmalah on its own line above every Quranic passage.

Run after tools/quran_in_adhkar.py, which is what puts the mushaf's basmalah in
front of each passage in the first place. That pass leaves it inline, so the
verse and the basmalah share a line and the basmalah reads as part of the
verse. This one moves it up a line and touches nothing else.

Idempotent: a passage that is already on its own line is left alone, so running
it twice changes nothing.

    python3 tools/quran_in_adhkar.py
    python3 tools/basmalah_newline.py
"""
import json
import pathlib
import re

APP = pathlib.Path(__file__).resolve().parent.parent / 'app/src/main'
ADHKAR = APP / 'assets/adhkar.json'

# letters only: marks, dagger alif and the small high signs all drop out
LET = re.compile('[^\u0621-\u063A\u0641-\u064A]')
TARGET = 'بسماللهالرحمنالرحيم'


def skeleton(t):
    t = (t.replace('\u0671', 'ا').replace('\u0622', 'ا')
          .replace('\u0623', 'ا').replace('\u0625', 'ا'))
    return LET.sub('', t)


def main():
    data = json.loads(ADHKAR.read_text(encoding='utf-8'))
    moved = already = 0
    for kind, items in data.items():
        if kind == 'source':
            continue
        for entry in items:
            text = entry['text']
            out, last = [], 0
            for m in re.finditer('﴿', text):
                head = text[last:m.start()]
                if head.endswith('\n'):
                    already += 1
                    last = m.start()
                    continue
                tail = head.rstrip()
                cut = max(tail.rfind('\n'), -1) + 1
                if skeleton(tail[cut:]).endswith(TARGET):
                    out.append(text[last:m.start()].rstrip() + '\n')
                    moved += 1
                    last = m.start()
            if out:
                entry['text'] = ''.join(out) + text[last:]
    ADHKAR.write_text(json.dumps(data, ensure_ascii=False, indent=1) + '\n', encoding='utf-8')
    print('passages with the basmalah moved onto its own line:', moved)
    print('passages already on their own line:', already)
    return 0


if __name__ == '__main__':
    raise SystemExit(main())
