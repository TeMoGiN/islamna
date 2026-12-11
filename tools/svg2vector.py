#!/usr/bin/env python3
"""Convert the handoff SVGs (paths only) into Android VectorDrawable XML.

The SVGs carry literal colours; this maps each literal to the tezhip_* colour
resource named in tokens.json, so one set of drawables serves both the light and
the dark colourway through values/ and values-night/.

Usage: svg2vector.py <tokens.json> <svg dir> <out dir> <name>=<file.svg> ...
"""
import json
import re
import sys
import xml.etree.ElementTree as ET

tokens = json.load(open(sys.argv[1], encoding='utf-8'))
svg_dir, out_dir = sys.argv[2], sys.argv[3]
pairs = [a.split('=', 1) for a in sys.argv[4:]]

# literal (light palette) -> resource name
literal_to_res = {}
for key, res in tokens['android_res_names'].items():
    literal_to_res[tokens['light'][key].upper()] = res

NS = '{http://www.w3.org/2000/svg}'

def colour(value, default=None):
    if not value or value == 'none':
        return None
    v = value.strip().upper()
    if v in literal_to_res:
        return '@color/' + literal_to_res[v]
    return v

def convert(name, path):
    tree = ET.parse(path)
    root = tree.getroot()
    vb = root.get('viewBox', '0 0 100 100').split()
    w, h = float(vb[2]), float(vb[3])
    paths = []
    for el in root.iter():
        if el.tag != NS + 'path':
            continue
        d = el.get('d')
        if not d:
            continue
        fill = colour(el.get('fill'), '#000000')
        stroke = colour(el.get('stroke'))
        width = el.get('stroke-width')
        rule = el.get('fill-rule')
        attrs = ['android:pathData="%s"' % d.replace('"', '&quot;')]
        attrs.append('android:fillColor="%s"' % (fill or '@android:color/transparent'))
        if rule == 'evenodd':
            attrs.append('android:fillType="evenOdd"')
        if stroke:
            attrs.append('android:strokeColor="%s"' % stroke)
            attrs.append('android:strokeWidth="%s"' % (width or '1'))
            cap = el.get('stroke-linecap')
            join = el.get('stroke-linejoin')
            if cap == 'round':
                attrs.append('android:strokeLineCap="round"')
            if join == 'round':
                attrs.append('android:strokeLineJoin="round"')
        paths.append('    <path\n        ' + '\n        '.join(attrs) + ' />')

    def num(v):
        f = float(v)
        return str(int(f)) if f == int(f) else str(f)

    xml = ('<?xml version="1.0" encoding="utf-8"?>\n'
           '<!-- Generated from the Ottoman ornament handoff by tools/svg2vector.py.\n'
           '     Colours are resources so the dark colourway is a values-night swap. -->\n'
           '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
           '    android:width="%sdp"\n    android:height="%sdp"\n'
           '    android:viewportWidth="%s"\n    android:viewportHeight="%s">\n%s\n</vector>\n'
           % (num(w), num(h), num(w), num(h), '\n'.join(paths)))
    out = '%s/%s.xml' % (out_dir, name)
    open(out, 'w', encoding='utf-8').write(xml)
    return out, len(paths)

for name, fname in pairs:
    out, n = convert(name, '%s/%s' % (svg_dir, fname))
    print('%-28s %2d paths  -> %s' % (fname, n, out))
