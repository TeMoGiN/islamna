#!/usr/bin/env python3
"""Source every Quranic passage in the adhkar from the app's own Tanzil asset.

Run after generate_adhkar.py:

    python3 tools/generate_adhkar.py
    python3 tools/quran_in_adhkar.py
    python3 tools/basmalah_newline.py

This pass reads the asset it writes, so it is a one-shot transform, not a
reusable filter: a second run cuts into the narration text that sits in front of
a basmalah. It therefore refuses to run when the asset already carries the
mushaf basmalah. Regenerate from the dataset first.

The Hisn al-Muslim dataset types its Quranic passages in ordinary Arabic
orthography, not the Uthmani text, and it writes the isti'adha inside the
passage. Neither belongs in this app: a verse has to read as the mushaf reads.

This pass, and nothing else:
  * drops the isti'adha from the adhkar that carry it
  * replaces every passage the dataset marks with its brackets with the same
    passage read from app/src/main/assets/quran/
  * puts the mushaf's own basmalah above each passage, replacing the copy the
    dataset typed where it typed one, so no passage ever shows two
  * splits an entry that bundles more than one surah into one entry per surah,
    each keeping its own repeat count

Every non-Quranic word is left as the dataset has it. The tool prints what it
did and exits non-zero if a passage cannot be found in the mushaf, so a silent
regression cannot ship.
"""
import json
import pathlib
import re
import sys

APP = pathlib.Path(__file__).resolve().parent.parent / 'app/src/main'
ADHKAR = APP / 'assets/adhkar.json'
QURAN = APP / 'assets/quran'

# Uthmani writes a small alef where ordinary orthography writes a full one, so
# it is mapped to alef rather than dropped when comparing.
DIAC = re.compile('[\u0610-\u061a\u064b-\u065f\u06d6-\u06ed\u0640]')
SEP = re.compile('[﴿﴾*۞۩.,:;]')


def letters(t):
    """Comparison form: marks gone, alef and ya unified, separators gone."""
    t = t.replace('\u0670', '\u0627')
    t = DIAC.sub('', t)
    for a, b in (('\u0671', '\u0627'), ('\u0623', '\u0627'), ('\u0625', '\u0627'),
                 ('\u0622', '\u0627'), ('\u0649', '\u064a'), ('\u0629', '\u0647')):
        t = t.replace(a, b)
    t = SEP.sub(' ', t)
    return re.sub(r'\s+', ' ', t).strip()


# The Uthmani text uses a small alef where ordinary orthography writes a full
# one and vice versa, and the two spellings of a word can differ by a waw or a
# ya as well. Comparing the consonants only, with the weak letters removed,
# identifies a passage without pretending the two orthographies agree.
WEAK = str.maketrans('', '', '\u0627\u0623\u0625\u0622\u0671\u0648\u064a\u0649\u0621\u0624\u0626')


def skeleton(t):
    return re.sub(r'\s+', ' ', letters(t).translate(WEAK)).strip()


def char_skeleton(ch):
    """The skeleton of a single character, so raw offsets can be mapped."""
    return letters(ch).translate(WEAK)


def sk_index(raw):
    """Skeleton of a text plus, for each skeleton character, the raw index."""
    sk, idx = [], []
    for i, ch in enumerate(raw):
        if ch == ' ':
            if sk and sk[-1] != ' ':
                sk.append(' ')
                idx.append(i)
            continue
        for c in char_skeleton(ch):
            sk.append(c)
            idx.append(i)
    return ''.join(sk), idx


def raw_span(ayah_text, sk_start, sk_end):
    """Raw text of [sk_start, sk_end) of an ayah's skeleton, marks kept."""
    index = []
    for i, ch in enumerate(ayah_text):
        for _ in char_skeleton(ch):
            index.append(i)
    if not index:
        return None
    start = index[max(0, sk_start)]
    end = index[min(len(index) - 1, sk_end - 1)] + 1
    # take the trailing marks with the last letter
    while end < len(ayah_text) and not char_skeleton(ayah_text[end]) and ayah_text[end] != ' ':
        end += 1
    return ayah_text[start:end].strip()


ISTI_L = letters('أعوذ بالله من الشيطان الرجيم')
BISMI_S = skeleton('بسم الله الرحمن الرحيم')


def load_quran():
    ayahs = {}
    for f in sorted(QURAN.glob('*.json')):
        surah = int(f.stem)
        for i, text in enumerate(json.loads(f.read_text(encoding='utf-8')), 1):
            ayahs[(surah, i)] = text
    return ayahs


def main():
    ayahs = load_quran()
    basmalah = ayahs[(1, 1)]
    NL = '\n'  # the basmalah stands on its own line above the passage
    last_ayah = {}
    for (s, a) in ayahs:
        last_ayah[s] = max(last_ayah.get(s, 0), a)

    # For every surah, the whole text joined, its skeleton, and a map from each
    # skeleton character back to the raw character it came from. A quoted
    # passage - a whole surah, a run of ayahs, or part of one ayah - is found by
    # its skeleton and cut out of the mushaf's own text, so nothing is added and
    # nothing is dropped.
    joined = {}
    for surah, last in last_ayah.items():
        raw = ' '.join(ayahs[(surah, i)] for i in range(1, last + 1))
        index = []
        sk = []
        for i, ch in enumerate(raw):
            if ch == ' ':
                if sk and sk[-1] != ' ':
                    sk.append(' ')
                    index.append(i)
                continue
            for c in char_skeleton(ch):
                sk.append(c)
                index.append(i)
        joined[surah] = (raw, ''.join(sk), index)

    PINNED = {('sleep', 12): (32, 1, 1)}  # "يقرأ الم تنزيل السجدة"

    def slice_raw(raw, index, at, length):
        start = index[at]
        # the skeleton drops weak letters, so step back over any that open the word
        while start > 0 and raw[start - 1] != ' ' and not char_skeleton(raw[start - 1]):
            start -= 1
        end = index[at + length - 1] + 1
        while end < len(raw) and raw[end] != ' ' and not char_skeleton(raw[end]):
            end += 1
        return raw[start:end].strip()

    PINNED = {('sleep', 12): (32, 1, 1)}  # "يقرأ الم تنزيل السجدة"

    def resolve(span):
        L = skeleton(span)
        if len(L) < 8:
            return None
        best = None
        for surah, (raw, sk, index) in joined.items():
            at = sk.find(L)
            if at >= 0:
                piece = slice_raw(raw, index, at, len(L))
                if piece and (best is None or len(piece) > len(best)):
                    best = piece
        if best is not None:
            return best

        # The dataset's orthography can differ by a letter or two from the
        # mushaf's. For a long passage, anchor both ends on text that does
        # match and take what lies between them from the mushaf.
        if len(L) >= 120:
            head, tail = L[:18], L[-24:]
            for surah, (raw, sk, index) in joined.items():
                at = sk.find(head)
                if at < 0:
                    continue
                j = sk.find(tail, at + len(head))
                if j < 0:
                    continue
                piece = slice_raw(raw, index, at, j + len(tail) - at)
                if piece and (best is None or len(piece) > len(best)):
                    best = piece
        return best

    data = json.loads(ADHKAR.read_text(encoding='utf-8'))
    LET = re.compile('[^\u0621-\u063A\u0641-\u064A]')

    def _skel(t):
        t = (t.replace('\u0671', 'ا').replace('\u0622', 'ا')
              .replace('\u0623', 'ا').replace('\u0625', 'ا'))
        return LET.sub('', t)

    done = 0
    for kind, items in data.items():
        if kind == 'source':
            continue
        for entry in items:
            for m in re.finditer('﴿', entry['text']):
                head = entry['text'][:m.start()].rstrip()
                last_line = head[max(head.rfind('\n'), -1) + 1:]
                # the mushaf's basmalah, not the plain one the dataset types inline:
                # the Uthmani wording carries the wasla alef, the dataset's does not
                if head.endswith('\n') or ('ٱ' in last_line
                                            and _skel(last_line).endswith('بسماللهالرحمنالرحيم')):
                    done += 1
    if done:
        print('This asset has already been through this pass (%d passages carry the mushaf basmalah).' % done)
        print('Running it again would cut into the narration text in front of the basmalah.')
        print('Regenerate first:  python3 tools/generate_adhkar.py')
        return 2
    stats = dict(passages=0, inserted=0, replaced=0, embedded=0, istiadha=0, split=[], unmatched=[])

    for kind, items in list(data.items()):
        if kind == 'source':
            continue
        out = []
        for index, entry in enumerate(items, 1):
            text = entry['text'].strip()

            # 1. the isti'adha, when the entry opens with it
            head = letters(text.split('﴿')[0])
            if head.startswith(ISTI_L):
                idx = text.index('﴿') if '﴿' in text else len(text)
                text = text[idx:].lstrip(' .،')
                stats['istiadha'] += 1

            # 2. an entry that is nothing but passages - the three Quls, say -
            #    becomes one entry per passage, each with its own counter
            groups = list(re.finditer(r'﴿(.*?)﴾', text, re.S))
            if len(groups) > 1:
                leftover = text
                for g in reversed(groups):
                    head_start = leftover.rfind('.', 0, g.start())
                    leftover = leftover[:head_start + 1] + leftover[g.end():]
                if not leftover.strip(' .،\n\t'):
                    pieces = []
                    for n, g in enumerate(groups):
                        start = groups[n - 1].end() if n else 0
                        pieces.append(text[start:g.end()].strip(' .،'))
                    stats['split'].append((kind, len(pieces)))
                else:
                    pieces = [text]
            else:
                pieces = [text]

            for piece in pieces:
                piece = piece.strip()
                # walk the passages in order, so the basmalah can be handled
                # span by span instead of once per entry
                out_text = ''
                cursor = 0
                for g in re.finditer(r'﴿(.*?)﴾', piece, re.S):
                    head = piece[cursor:g.start()]
                    loc = resolve(g.group(1))
                    if loc is None and (kind, index) in PINNED:
                        s_, first, last = PINNED[(kind, index)]
                        loc = ' '.join(ayahs[(s_, i)] for i in range(first, last + 1))
                    if loc is None:
                        stats['unmatched'].append(g.group(1)[:60])
                        out_text += head + g.group(0)
                        cursor = g.end()
                        continue
                    stats['passages'] += 1
                    sk_head, idx_head = sk_index(head)
                    if sk_head.rstrip().endswith(BISMI_S):
                        # the dataset typed a basmalah here: the mushaf's wording
                        # takes its place, and only its place
                        at = len(sk_head.rstrip()) - len(BISMI_S)
                        cut = idx_head[at]
                        while cut > 0 and head[cut - 1] != ' ':
                            cut -= 1
                        head = head[:cut].rstrip(' .،:') + ' '
                        stats['replaced'] += 1
                        out_text += head + NL + basmalah + NL + '﴿' + loc + '﴾'
                    elif not head.strip(' .،:\n\t'):
                        # the passage stands on its own: the mushaf's basmalah goes above it
                        stats['inserted'] += 1
                        out_text += basmalah + NL + '﴿' + loc + '﴾'
                    else:
                        # quoted inside a narration: the narration's own words
                        # run into it, so nothing is inserted
                        stats['embedded'] += 1
                        out_text += head + '﴿' + loc + '﴾'
                    cursor = g.end()
                out_text += piece[cursor:]
                tidy = re.sub(r'[^\S\n]+', ' ', out_text)
                tidy = re.sub(r'\n+', '\n', tidy)
                tidy = '\n'.join(line.strip() for line in tidy.split('\n')).strip()
                row = {'text': tidy, 'repeat': entry['repeat']}
                # the card's own note and the prayers it belongs to are not this
                # pass's business: they travel with the entry untouched
                for extra in ('note', 'prayers'):
                    if extra in entry:
                        row[extra] = entry[extra]
                out.append(row)
        data[kind] = out

    ADHKAR.write_text(json.dumps(data, ensure_ascii=False, indent=1) + '\n', encoding='utf-8')
    counts = {k: len(v) for k, v in data.items() if k != 'source'}
    print('entries:', counts)
    print('passages read from the mushaf:', stats['passages'])
    print('basmalah added above a passage:', stats['inserted'])
    print('dataset basmalah replaced by the mushaf one:', stats['replaced'])
    print('quoted inside a narration, no basmalah added:', stats['embedded'])
    print('basmalah on its own line above:', sum(1 for k, items in data.items() if k != 'source' for e in items if '\n' in e['text']))
    print('isti adha removed:', stats['istiadha'])
    print('entries split:', stats['split'])
    # every passage must end up with exactly one bismillah above it
    spans = with_one = without = doubled = 0
    for kind, items in data.items():
        if kind == 'source':
            continue
        for entry in items:
            for m in re.finditer(r'﴿', entry['text']):
                spans += 1
                before = entry['text'][max(0, m.start() - 90):m.start()].split()
                has = len(before) >= 4 and skeleton(' '.join(before[-4:])) == BISMI_S
                twice = len(before) >= 8 and skeleton(' '.join(before[-8:-4])) == BISMI_S
                if has and twice:
                    doubled += 1
                elif has:
                    with_one += 1
                else:
                    without += 1
    print('passages in the written file:', spans)
    print('  with exactly one basmalah above:', with_one)
    print('  with none:', without)
    print('  with two:', doubled)

    if stats['unmatched']:
        print('NOT FOUND IN THE MUSHAF:')
        for u in stats['unmatched']:
            print('   ', u)
        return 1
    return 0


if __name__ == '__main__':
    sys.exit(main())
