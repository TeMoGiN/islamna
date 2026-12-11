#!/usr/bin/env python3
"""Shape the whole bundled Quran text through HarfBuzz with the bundled font.

Reports every character the text uses that the font has no glyph for, and every
ayah that shapes to a .notdef glyph, so a missing or fallback glyph is found by
machine instead of by eye. Run after any font or text change:

    python3 tools/audit_glyphs.py

Needs uharfbuzz (pip install uharfbuzz). Exits non-zero if anything is missing.
"""
import json
import pathlib
import sys

import uharfbuzz as hb

APP = pathlib.Path(__file__).resolve().parent.parent / 'app/src/main'
FONT = APP / 'res/font/amiri_quran.ttf'


def shape(font, text):
    buf = hb.Buffer()
    buf.add_str(text)
    buf.guess_segment_properties()
    hb.shape(font, buf)
    return buf.glyph_infos


def main():
    blob = hb.Blob.from_file_path(str(FONT))
    face = hb.Face(blob)
    font = hb.Font(face)

    index = json.loads((APP / 'assets/quran-index.json').read_text())
    ayahs = 0
    glyphs = 0
    chars = set()
    bad_ayahs = []

    for surah in index['surahs']:
        n = surah['n']
        for i, text in enumerate(json.loads((APP / ('assets/quran/%03d.json' % n)).read_text()), 1):
            ayahs += 1
            infos = shape(font, text)
            glyphs += len(infos)
            chars.update(c for c in text if not c.isspace())
            if any(g.codepoint == 0 for g in infos):
                bad_ayahs.append((n, i))

    adhkar = json.loads((APP / 'assets/adhkar.json').read_text())
    bad_extra = []
    for kind, items in adhkar.items():
        if kind == 'source':
            continue
        for i, item in enumerate(items):
            text = item['text']
            infos = shape(font, text)
            glyphs += len(infos)
            chars.update(c for c in text if not c.isspace())
            if any(g.codepoint == 0 for g in infos):
                bad_extra.append((kind, i))

    missing = [c for c in sorted(chars) if font.get_nominal_glyph(ord(c)) == 0]

    print('font:', FONT.name, 'glyphs in font:', face.glyph_count)
    print('ayahs shaped:', ayahs, 'glyphs shaped:', glyphs)
    print('distinct characters used:', len(chars))
    print('characters with no glyph:', len(missing),
          ' '.join('U+%04X' % ord(c) for c in missing[:20]))
    print('ayahs with a .notdef glyph:', len(bad_ayahs), bad_ayahs[:10])
    print('adhkar/dua strings with a .notdef glyph:', len(bad_extra), bad_extra[:10])
    return 1 if (missing or bad_ayahs or bad_extra) else 0


if __name__ == '__main__':
    sys.exit(main())
