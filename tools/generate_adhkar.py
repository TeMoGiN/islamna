#!/usr/bin/env python3
"""Build app/src/main/assets/adhkar.json from a licensed Hisn al-Muslim dataset.

Source: github.com/YousefAsalya/Islamic-Pro-azkar-API, data/ar.json (MIT licence),
category "أذكار الصباح والمساء", commit d793023e3b69c91674023f692425950c8ebbb64d
(2026-05-10). Provenance and licence status are recorded in ADHKAR-DATA.md.

Text is taken from the dataset. Where the dataset gives the evening wording in
a bracketed note ("[وإذا أمسى قال: ...]"), that note supplies the evening text.
Where the note is abbreviated with "...", the evening text is the morning text
with the same substitution the note begins with (أصبحنا -> أمسينا, أصبحت ->
أمسيت, ما أصبح بي -> ما أمسى بي). Nothing else is changed.
"""
import json
import os
import re
import sys

SRC = sys.argv[1] if len(sys.argv) > 1 else '/tmp/hisn/ar.json'
OUT = sys.argv[2] if len(sys.argv) > 2 else 'app/src/main/assets/adhkar.json'

data = json.load(open(SRC, encoding='utf-8'))


def category(name_part):
    return [c for c in data if name_part in c.get('category', '')][0]

DIAC = re.compile(r'[\u0617-\u061A\u064B-\u0652\u0670\u06D6-\u06ED]')


def bare(s):
    """Detection only: the text is vocalised, the markers are not."""
    return DIAC.sub('', s)


WORDS = [('مائة', 100), ('مِائَة', 100), ('عشر', 10), ('سبع', 7), ('أربع', 4), ('ثلاث', 3)]


def count_of(text, default):
    """The count the entry states in words; the dataset's own count field is not reliable."""
    b = bare(text)
    for w, n in WORDS:
        if bare(w) in b:
            return n
    return default


def strip_counts(s):
    def drop(m):
        seg = m.group(0)
        b = bare(seg)
        has_count = (any(bare(w) in b for w, _ in WORDS) or 'مرة' in b or 'مرات' in b
                     or 'إذا أصبح' in b or 'إذا أمسى' in b)
        return ' ' if (has_count and len(seg) <= 45) else seg
    s = s.replace('\uFF08', '(').replace('\uFF09', ')')
    # the dataset wraps each dhikr in (( )), which would otherwise pair with the
    # first inner ")" and swallow the text, so unwrap first
    s = s.replace('((', ' ').replace('))', ' ')
    s = re.sub(r'\([^)]{0,60}\)', drop, s)
    s = re.sub(r'\[[^\]]*\]', '', s)
    s = re.sub(r'\s+', ' ', s).strip(' .')
    # a dhikr wrapped in a single pair of parentheses around the whole text
    while s.startswith('(') and s.endswith(')') and s.count('(') == 1 and s.count(')') == 1:
        s = s[1:-1].strip(' .')
    return s


def evening_of(text):
    """The bracketed evening wording, when the dataset supplies it."""
    parts = []
    for n in re.findall(r'\[([^\]]*)\]', text):
        if 'أمسى' not in n:
            continue
        n = n.split('قال:', 1)[-1].strip()
        if n.endswith('...'):
            return None
        parts.append(re.sub(r'\s+', ' ', n).strip(' .'))
    if not parts:
        return None
    joined = ' '.join(parts)
    return joined if len(joined) > 40 else None


def derive_evening(morning):
    s = morning
    s = s.replace('أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ', 'أَمْسَيْنَا وَأَمْسَى الْمُلْكُ')
    s = s.replace('هَذَا الْيَوْمِ', 'هَذِهِ اللَّيْلَةِ').replace('مَا بَعْدَهُ', 'مَا بَعْدَهَا')
    s = s.replace('أَصْبَحْتُ', 'أَمْسَيْتُ')
    s = s.replace('أَصْبَحَ بِي', 'أَمْسَى بِي')
    s = s.replace('أَصْبَحْنا', 'أَمْسَيْنَا')
    return s


# Some dataset records hold two adhkar in one string, separated by a full stop and
# nothing else, because the book prints them as one numbered item. On screen they read
# as one paragraph, which is wrong: they are two supplications. The rule below divides
# an entry at its own sentence boundary when the next sentence opens a new supplication,
# and gives each part the record's own count. No wording is added, removed or changed:
# the text is only cut where the record itself already ends a sentence.
OPENERS = (
    'اللهم', 'اللَّهُمَّ', 'أعوذ', 'أَعُوذُ', 'أستغفر', 'أَسْتَغْفِرُ', 'سبحان', 'سُبْحَانَ',
    'الحمد', 'الْحَمْدُ', 'بسم الله', 'بِسْمِ اللَّهِ', 'حسبي', 'حَسْبِيَ', 'رضيت', 'رَضِيتُ',
    'لا إله', 'لاَ إِلَهَ',
)


def split_merged(text):
    """The parts of one record that are really several adhkar, in order."""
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
            return [p for p in parts if p.strip()]
        parts.append(rest[:cut])
        rest = rest[cut:]


def expand(text, repeat):
    """One record as the rows the screen shows, split where it holds more than one."""
    return [{'text': part.strip(), 'repeat': repeat} for part in split_merged(text)]


morning, evening = [], []
for e in category('الصباح')['array']:
    text = e['text']
    repeat = count_of(text, e.get('count') or 1)
    m = strip_counts(text)
    note = evening_of(text)
    # Use the dataset's own evening wording when it carries the whole dhikr;
    # when it is abbreviated ("...") or only a fragment, derive it from the
    # morning text with the same substitution the note begins with.
    ev = note if (note and len(note) >= 0.6 * len(m)) else derive_evening(m)
    b = bare(text)
    morning_only = 'إذا أصبح' in b and 'أمسى' not in b
    evening_only = 'إذا أمسى' in b and 'أصبح' not in b
    if evening_only:
        evening.extend(expand(m, repeat))
    elif morning_only:
        morning.extend(expand(m, repeat))
    else:
        morning.extend(expand(m, repeat))
        evening.extend(expand(ev, repeat))

# The other two sets the app ships. The dataset states counts in the same way,
# and these categories carry no morning/evening variants, so each entry goes in
# as it stands.
def plain(name_part):
    items = []
    for e in category(name_part)['array']:
        text = e['text']
        items.extend(expand(strip_counts(text), count_of(text, e.get('count') or 1)))
    return items


sleep = plain('أذكار النوم')
waking = plain('أذكار الاستيقاظ')
after_prayer = plain('الأذكار بعد السلام من الصلاة')

# Two sections that are a selection of entries rather than a whole category.
# Each pair is (dataset category, position in that category); nothing is edited.
JAWAMI = [
    ('دعاء الهم والحزن', 0), ('دعاء الهم والحزن', 1),
    ('دعاء الكرب', 0), ('دعاء الكرب', 1), ('دعاء الكرب', 2), ('دعاء الكرب', 3),
    ('دعاء قضاء الدين', 0),
    ('دعاء من استصعب عليه أمر', 0),
    ('الدعاء بعد التشهد الأخير قبل السلام', 4),
    ('الدعاء بعد التشهد الأخير قبل السلام', 6),
    ('الدعاء بعد التشهد الأخير قبل السلام', 8),
    ('الدعاء بعد التشهد الأخير قبل السلام', 9),
    ('الدعاء بعد التشهد الأخير قبل السلام', 10),
]

PROPHETIC = [
    ('دعاء السفر', 0),
    ('دعاء دخول المسجد', 0),
    ('دعاء الخروج من المسجد', 0),
    ('الدعاء قبل الطعام', 0), ('الدعاء قبل الطعام', 1),
    ('الدعاء عند الفراغ من الطعام', 0), ('الدعاء عند الفراغ من الطعام', 1),
    ('الدعاء عند إفطار الصائم', 0), ('الدعاء عند إفطار الصائم', 1),
    ('من أدعية الاستسقاء', 0), ('من أدعية الاستسقاء', 1), ('من أدعية الاستسقاء', 2),
    ('دعاء من رأى مبتلى', 0),
    ('دعاء الخوف من الشرك', 0),
    ('دعاء الغضب', 0),
    ('دعاء صلاة الاستخارة', 0),
]


def selected(pairs):
    items = []
    for cat_name, position in pairs:
        e = category(cat_name)['array'][position]
        text = e['text']
        items.extend(expand(strip_counts(text), count_of(text, 1)))
    return items


# The ruqyah duas that genuinely exist in the dataset. Anything used in ruqyah
# that is not here (بسم الله أرقيك, اللهم رب الناس أذهب البأس) is absent from the
# dataset and is therefore absent from the app rather than typed from memory.
RUQYAH = [
    ('الدعاء للمريض في عيادته', 0),
    ('دعاء الفزع في النوم و من بُلِيَ بالوحشة', 0),
    ('الدعاء إذا نزل مترلا في سفر أو غيره', 0),
    ('ما يعوذ به الأولاد', 0),
]

ruqyah = selected(RUQYAH)
jawami = selected(JAWAMI)
prophetic = selected(PROPHETIC)

out = {
    'source': {
        'book': 'حصن المسلم من أذكار الكتاب والسنة — سعيد بن علي بن وهف القحطاني',
        'dataset': 'github.com/YousefAsalya/Islamic-Pro-azkar-API',
        'file': 'data/ar.json',
        'chapter': 'أذكار الصباح والمساء',
        'commit': 'd793023e3b69c91674023f692425950c8ebbb64d',
        'commit_date': '2026-05-10',
        'licence': 'MIT',
    },
    'morning': morning,
    'evening': evening,
    'sleep': sleep,
    'waking': waking,
    'jawami': jawami,
    'ruqyah': ruqyah,
    'prophetic': prophetic,
    'after_prayer': after_prayer,
}

os.makedirs(os.path.dirname(OUT), exist_ok=True)
json.dump(out, open(OUT, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
print('morning', len(morning), 'evening', len(evening), 'sleep', len(sleep), 'after_prayer', len(after_prayer), 'waking', len(waking), 'jawami', len(jawami), 'prophetic', len(prophetic), 'ruqyah', len(ruqyah))
for k in ('jawami', 'prophetic', 'ruqyah'):
    for i, it in enumerate(out[k]):
        print(f"  {k}[{i}] x{it['repeat']} {it['text'][:85]}")
