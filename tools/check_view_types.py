#!/usr/bin/env python3
"""Catch findViewById type mismatches before they crash a screen.

A layout that changes a button into a TextView while the Kotlin still asks for a
MaterialButton throws ClassCastException the moment the screen opens, and no
compiler catches it. This walks every layout, records the real class of each id,
then checks every findViewById<T>(R.id.x) in the sources.

    python3 tools/check_view_types.py

Exits non-zero on any mismatch.
"""
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

APP = pathlib.Path(__file__).resolve().parent.parent / 'app/src/main'
A = '{http://schemas.android.com/apk/res/android}'

ids = {}
for layout in (APP / 'res/layout').glob('*.xml'):
    for el in ET.parse(layout).getroot().iter():
        name = el.get(A + 'id')
        if name:
            ids[name.replace('@+id/', '')] = el.tag.split('.')[-1]

problems = []
for source in (APP / 'java').rglob('*.kt'):
    text = source.read_text()
    for m in re.finditer(r'findViewById<([A-Za-z0-9_.]+)>\(R\.id\.([A-Za-z0-9_]+)\)', text):
        wanted, rid = m.group(1).split('.')[-1], m.group(2)
        actual = ids.get(rid)
        if actual is None:
            problems.append('%s: R.id.%s is in no layout' % (source.name, rid))
        elif wanted not in ('View', 'ViewGroup') and wanted != actual and not (
                # a request for a superclass is safe; the crash comes from asking
                # for a subclass the layout does not provide
                wanted in ('TextView', 'Button') and actual in ('MaterialButton', 'AppCompatButton', 'Button')
        ):
            problems.append('%s: R.id.%s asked for %s, layout has %s'
                            % (source.name, rid, wanted, actual))

for p in problems:
    print('MISMATCH', p)
print('%d layouts, %d ids, %d mismatches' % (len(list((APP / 'res/layout').glob('*.xml'))), len(ids), len(problems)))
sys.exit(1 if problems else 0)
