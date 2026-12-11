#!/usr/bin/env python3
"""Keep the 100-repeat entries together at the end of their set.

His rule: inside each adhkar set, the entries whose repeat count is 100 go
together at the end. Everything else keeps the order it already has, so the
opening of a set (Ayat al-Kursi and the Quls) never moves.

Idempotent: a set that already ends with its 100s comes back unchanged.

    python3 tools/basmalah_newline.py
    python3 tools/order_by_repeat.py
"""
import json
import pathlib

APP = pathlib.Path(__file__).resolve().parent.parent / 'app/src/main'
ADHKAR = APP / 'assets/adhkar.json'


def main():
    data = json.loads(ADHKAR.read_text(encoding='utf-8'))
    for kind, items in data.items():
        if kind == 'source':
            continue
        hundred = [e for e in items if str(e['repeat']).strip() == '100']
        rest = [e for e in items if str(e['repeat']).strip() != '100']
        if not hundred:
            continue
        moved = items[-len(hundred):] != hundred
        data[kind] = rest + hundred
        print('%-12s %d entries with repeat 100%s' % (kind, len(hundred), ', moved to the end' if moved else ', already at the end'))
    ADHKAR.write_text(json.dumps(data, ensure_ascii=False, indent=1) + '\n', encoding='utf-8')
    return 0


if __name__ == '__main__':
    raise SystemExit(main())
