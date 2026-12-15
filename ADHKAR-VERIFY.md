# Verification pass on the 115 adhkar cards

Adel asked for every card checked against إسلام ويب (islamweb.net) and إسلام واي
(islamway.net) for wording, diacritics and count, so that nothing in the app is wrong. This
file records the method, what has been checked, what each source can actually be checked
against, and what is still open.

## What the app holds

115 cards in eight sets: morning 26, evening 24, sleep 15, waking 4, jawami 13, prophetic
15, ruqyah 4, after-prayer 14. The text comes from the Hisn al-Muslim dataset recorded in
`ADHKAR-DATA.md`; the evening set was generated from the bracketed evening variants inside
the morning entries of that dataset.

## Tools built for this pass

- `tools/align_adhkar.py` matches every card to its Hisn entry and writes
  `tools/adhkar-align.json`. Result: 107 of 115 aligned; the 8 without a match are the six
  Quls cards, waking card 4 (mushaf orthography against the dataset's plain spelling) and
  evening card 5 (the bracketed variant).
- `tools/diff_adhkar.py` compares each aligned card with its entry word by word, with
  diacritics and mushaf spelling folded away, and prints every real difference. Output is in
  `tools/adhkar-diff.txt`.

## What the diff found

Among the cards whose text matches their entry closely enough to compare word for word:
**no wording difference**. Every flag raised was the mushaf's spelling against the dataset's
plain spelling - «سُبْحَٰنَ» against «سُبْحَانَ», «هَٰذَا» against «هَذَا», «إِلَىٰ» against
«إِلَى», «مَلَٰئِكَة» against «ملائكة». Those are not errors and the text is left as it is.

55 cards were aligned by containment rather than by close text match (mostly the morning and
evening pairs, the sleep pair, the after-prayer splits) and 8 have no dataset match at all.
Those 63 need their إسلام ويب page read by hand.

## What each source offers

**إسلام ويب (islamweb.net).** Usable. Its المكتبة carries the adhkar chapters with the full
wording and the hadith chapter for each dhikr, for example
`https://www.islamweb.net/ar/library/index.php?ID=26079&page=listing` (أذكار الصباح والمساء,
26 entries), `.../content/402/1520/` (رياض الصالحين, باب ما يقوله عند النوم) and
`.../content/402/1058/` (باب الحث على سور وآيات مخصوصة). Comparison is a page read per card.

**إسلام واي (islamway.net). No readable text route, and this is recorded rather than
skipped.** Checked on 2026-12-15:
- `https://ar.islamway.net/book/38/` is حصن المسلم itself, the same book the app is built
  from, but it is offered only as two PDFs
  (`https://books.islamway.net/1/608/15_SAQhtani_HossnMoslimM.pdf`, 2.78 MB, and a larger
  one). The PDF downloads, and `pdftotext` extracts 125 KB of text that is unusable: the
  Arabic comes out as mangled letter substitutions («فهدا قحنصر احثصرلأ»), so the booklet is
  a font-encoded scan, not a text PDF.
- The أذكار الصباح والمساء pages on the site are audio lessons
  (`ar.islamway.net/lesson/23406`, `.../lesson/95542`), a collection page with no text
  (`ar.islamway.net/collection/15774`) and PDF booklets (`ar.islamway.net/book/21365`).
- `ar.islamway.net/azkar` and `ar.islamway.net/azkar/1` return no content at all.

So every card stands as **unchecked against إسلام واي, reason: no readable text route**, until
a text copy of the book on that site is found. This applies to all 115 cards, not a subset.

## Still open

1. Read the إسلام ويب page for each of the 63 cards that the diff could not settle, and record
   wording, count and diacritics against the app with the URL.
2. Build the differences table, card by card, with what the source says against what the app
   says, fixing what is unambiguous and listing for Adel anything where the sources disagree.
3. Then resume the virtues: sleep (3 lines of 15), waking, jawami, prophetic, ruqyah.

## Fixed in this pass

The two evening cards that carried almost no diacritics (evening 6 and evening 18) are now
vocalized by analogy with their morning counterparts; `ADHKAR-DATA.md` records that the marks
are ours, not the dataset's.

## First source comparison: morning and evening against إسلام ويب

Source read: إسلام ويب's own أذكار الصباح والمساء article, 24 morning entries and 20 evening
entries, each with its wording, its count and the hadith it comes from.
`https://www.islamweb.net/ar/article/178309/`

Where the app and إسلام ويب disagree, card by card. Nothing below has been changed in the
data: each is either a disagreement between the two sources, or a difference that would
change what the card says, and those are Adel's to settle.

| card | app says | إسلام ويب says | note |
|---|---|---|---|
| morning 20 and evening 20, the ten-times tahlil | «لا إله إلا الله وحده لا شريك له، له الملك وله الحمد، وهو على كل شيء قدير» ×10 | «لا إله إلا الله وحده، لا شريك له، له الملك، وله الحمد، **يحيي ويميت**، وهو على كل شيء قدير» (عشر مرات)، رواه ابن حبان | The app's ×10 card carries the ×100 wording with a ten count. The ten-times form with «يحيي ويميت» is also the one al-Albani graded صحيح from Abu Ayyub in صحيح الترمذي. Hisn al-Muslim prints the plain form for both counts, so the two sources disagree and the card stands as it is. |
| morning 9 and 10, evening 9 and 10 | two cards: «اللهم عافني في بدني…» ×3 and «اللهم إني أعوذ بك من الكفر والفقر…» ×3 | one entry: «اللهم عافني في بدني، اللهم عافني في سمعي، اللهم عافني في بصري، لا إله إلا أنت، اللهم إني أعوذ بك من الكفر والفقر، اللهم إني أعوذ بك من عذاب القبر، لا إله إلا أنت» (ثلاث مرات)، رواه أبو داود | The app split one dhikr into two cards and gave each the full three. A reader who counts both cards says the whole dhikr six times. |
| morning 4, evening 4 | «أصبحنا وأصبح الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له… رب أسألك خير ما في هذا اليوم…» | «أصبحنا وأصبح الملك لله، والحمد لله ولا إله إلا الله وحده لا شريك له، له الملك وله الحمد، وهو على كل شيء قدير، أسألك خير ما في هذا اليوم…» | Same dhikr, slightly different joins and a «له الملك وله الحمد» the app's Hisn text carries too; no substantive difference, recorded for completeness. |
| morning 13, evening 13 | «اللهم عالم الغيب والشهادة فاطر السموات والأرض…» | «اللهم فاطر السموات والأرض، عالم الغيب والشهادة…» | Word order only; the app follows Hisn. |
| morning 20, evening 20 (the three-times tasbih count) | «سبحان الله وبحمده: عدد خلقه، ورضا نفسه، وزنة عرشه، ومداد كلماته» ×3 | «سبحان الله عدد خلقه، سبحان الله رضا نفسه، سبحان الله زنة عرشه، سبحان الله مداد كلماته» (ثلاث مرات)، رواه مسلم | Different construction of the same dhikr: the app says «وبحمده» once and lists the four, إسلام ويب repeats «سبحان الله» four times. The hadith of Juwairiya supports the app's form; recorded, not changed. |
| morning 25, evening 23 | «أستغفر الله وأتوب إليه» ×100 | «أستغفر الله» (مائة مرة)، رواه ابن أبي شيبة | The app's addition «وأتوب إليه» is the well-known Bukhari form; إسلام ويب prints the shorter one for the hundred. Recorded. |

Two cards in the app have no entry in this إسلام ويب list at all: the salawat ×10 (morning 22,
evening 21) and «سبحان الله وبحمده» ×100 (morning 23, evening 22 - إسلام ويب carries
«سبحان الله وبحمده. أو: سبحان الله العظيم وبحمده» with «مائة مرة أو أكثر», which does cover it).
They are checked against their hadith in ADHKAR-FADL.md instead.

## Rulings on the six differences (parent, 2026-12-15)

1. **The ten-times tahlil stays as it is.** Two narrations exist for this dhikr: the plain
   wording «لا إله إلا الله وحده لا شريك له، له الملك وله الحمد، وهو على كل شيء قدير»,
   which is Ahmad's narration through مجمع الزوائد 16986 - «من قالها عشر مرات حين يصبح كتب
   له بها مائة حسنة…» - and the wording that adds «يحيي ويميت», which is Abu Ayyub's
   narration in صحيح ابن حبان and صحيح الترغيب. **The app follows the plain one, and the
   virtue line on the card is the virtue of that same narration**, so the card and its line
   belong together. Swapping the wording would leave a line quoting a hadith the card no
   longer carries. Recorded; no change.
2. **The «عافني» pair was merged.** It is one dhikr in إسلام ويب, so it is one card now, with
   count 3: «اللهم عافني في بدني، اللهم عافني في سمعي، اللهم عافني في بصري، لا إله إلا أنت،
   اللهم إني أعوذ بك من الكفر والفقر، اللهم إني أعوذ بك من عذاب القبر، لا إله إلا أنت».
   Morning is 25 cards and evening 23. A reader who did both cards said it six times instead
   of three. The wording is the app's existing diacritized text joined in إسلام ويب's order,
   because إسلام ويب prints it undiacritized. The virtue-line positions were remapped and
   `LAYOUT_ADHKAR` bumped to 4, which clears today's counts once.
3, 4, 5. **No change.** The app follows Hisn al-Muslim, and the hadith supports the app's
   form: the Juwairiya hadith for «سبحان الله وبحمده عدد خلقه…», and the same narration for
   the two orderings and the joins.
6. **No change.** «أستغفر الله وأتوب إليه» is the Bukhari form; إسلام ويب prints the shorter
   one for the hundred.

Sets still to compare against إسلام ويب: sleep, waking, jawami, prophetic, ruqyah,
after-prayer. The same article does not cover them; each needs its own إسلام ويب page.

## Sleep: compared against إسلام ويب

Source: إسلام ويب's answer listing the adhkar of sleep with their hadiths, ten entries.
`https://www.islamweb.net/ar/fatwa/4514/`

Agreed with the app, entry by entry: باسمك ربي وضعت جنبي (sleep 4), the Quls with the نفث
three times (sleep 1), the last two of al-Baqarah (sleep 3), «اللهم أسلمت نفسي إليك» (sleep
15), آية الكرسي at the bedside (sleep 2), «باسمك اللهم أموت وأحيا» (sleep 8, إسلام ويب prints
the same dhikr in the other order, both in al-Bukhari).

Three differences:

| card | app says | إسلام ويب says | note |
|---|---|---|---|
| sleep 7, «اللهم قني عذابك يوم تبعث عبادك» | once | «ثلاث مرات»، رواه أبو داود، عن حفصة | The count differs. Not changed: Hisn prints the dhikr without a count of three, and choosing one is Adel's. |
| sleep 9, «سبحان الله والحمد لله والله أكبر» | ×4 | «فكبرا ثلاثاً وثلاثين، وسبحا ثلاثاً وثلاثين، واحمدا ثلاثاً وثلاثين»، وفي رواية «التكبير أربعاً وثلاثين» | Four has no support in either source; the sunna is thirty-three of each with thirty-four takbir. Not changed, because the card's shape - one card for the three phrases - does not say which of them the count belongs to. |
| sleep 10 and 11, «اللهم رب السماوات السبع…» and «اللهم أنت الأول…» | two cards, each ×7 | one dhikr: «اللهم ربّ السماوات، وربّ الأرض، وربّ العرش العظيم… أنت الأول فليس قبلك شيء، وأنت الآخر… اقض عنا الدين وأغنني من الفقر» | Same pattern as the «عافني» pair: one dhikr split in two, each card carrying the full seven, so a reader says it fourteen times. Not changed yet - it is the same kind of fix Adel ruled on for «عافني», and the same ruling would apply here. |

## Four-source checks

Method from Adel (2026-12-15): no difference is decided on one source. Each is checked
against Hisn al-Muslim (the dataset and the printed text), إسلام ويب, الدرر السنية,
المكتبة الشاملة / صحيح الترغيب, and the hadith itself, and the majority wording wins - unless
the sources split by narration rather than by printing, in which case that is said plainly
instead of one being forced.

### 1. The ten-times tahlil (morning 20, evening 20) - the test case

| source | wording | hadith it comes from | grading |
|---|---|---|---|
| Hisn al-Muslim, entry 92 (dataset `ar.json` [0][17]; printed text at `https://www.imadislam.com/hisnulmuslim/027.htm`) | «لا إله إلا الله وحده لا شريك له، له الملك وله الحمد، وهو على كل شيء قدير» عشر مرات، أو مرة واحدة عند الكسل | النسائي، عمل اليوم والليلة 24 | صحيح الترغيب |
| Hisn al-Muslim, the after-prayer entry (dataset [26][6]) | the same with «يحيي ويميت», عشر مرات بعد صلاة المغرب والصبح | ابن حبان | - |
| إسلام ويب، أذكار الصباح والمساء `https://www.islamweb.net/ar/article/178309/` | with «يحيي ويميت», عشر مرات | رواه ابن حبان | - |
| الدرر السنية `https://dorar.net/h/qebFkGrO` | with «يحيي ويميت», عشر مرات، في دبر صلاة الفجر | أبو ذر | - |
| إسلام سؤال وجواب 439549 `https://islamqa.info/ar/answers/439549/` | states that the tahlil in the morning and evening adhkar came in **two forms** | - | - |
| صحيح الترغيب والترهيب ص320 (المكتبة الشاملة) | the يحيي ويميت form belongs to the adhkar said after Fajr, Asr and Maghrib | أبو ذر | حسن لغيره |

**The split is by narration, not by printing.** The plain wording is the morning-and-evening
dhikr (Hisn 92, النسائي); the «يحيي ويميت» wording is the ten said after Fajr and Maghrib
(Abu Dharr, ابن حبان; Hisn's own after-prayer entry prints it that way). The app's card sits
in the morning and evening sets, so the plain wording is the right one for that slot, and its
virtue line - Ahmad's narration through مجمع الزوائد 16986 - belongs to the same wording.
**No change**, and the virtue line does not move.

### 2. The «عافني» merge - was إسلام ويب's order the order the other sources print?

| source | order | grading |
|---|---|---|
| Hisn al-Muslim (dataset [0][7]) | «اللهم عافني في بدني، اللهم عافني في سمعي، اللهم عافني في بصري، لا إله إلا أنت. اللهم إني أعوذ بك من الكفر، والفقر، وأعوذ بك من عذاب القبر، لا إله إلا أنت» (ثلاث مرات) | - |
| إسلام ويب 178309 | identical order, ثلاث مرات | - |
| سنن أبي داود 5090 (the hadith itself, `https://alsa7i7.com/hadith/abudawud/5090`) | identical order, from عبد الرحمن بن أبي بكرة عن أبيه | حسن الإسناد (الألباني) |
| surahquran.com's collection of the same hadith | identical order | - |

**The merge is right and the order is right**: four sources print the same order, so the card
as merged stands. **No change.**

### 3. Sleep 7, «اللهم قني عذابك يوم تبعث عبادك» - one or three?

| source | count | grading |
|---|---|---|
| إسلام ويب 4514 `https://www.islamweb.net/ar/fatwa/4514/` | «ثلاث مرات»، أبو داود عن حفصة | - |
| الدرر السنية `https://dorar.net/h/n3HwZ2PI` | the narration carries «ثلاث مرار» but the ruling reads **«صحيح دون قوله: ثلاث مرار»** | the three is not established |
| سنن أبي داود 5045 (Hafsa) | authentic, and the text graded authentic is the dhikr without the three | صحيح |
| Hisn al-Muslim | prints the dhikr with no count of three | - |

**Majority and grading both point to once.** إسلام ويب is alone in the three, and the grading
marks the three as an addition. **No change** - the app's count of one is the sound one.

### 4. Sleep 9, «سبحان الله والحمد لله والله أكبر» - the shape, not just the count

| source | what it prescribes |
|---|---|
| Hisn al-Muslim, sleep entry (dataset [1][7]) | one unit: «سبحان الله (ثلاثاً وثلاثين) والحمد لله (ثلاثاً وثلاثين) والله أكبر (أربعاً وثلاثين)» |
| صحيح البخاري 6318، باب التكبير والتسبيح عند المنام `https://sunnah.com/bukhari:6318` | علي وفاطمة: التسبيح ثلاث وثلاثون، والتحميد ثلاث وثلاثون، والتكبير أربع وثلاثون |
| صحيح مسلم 2727 (islamweb `https://www.islamweb.net/ar/library/content/1/4978/`) | the same counts |
| إسلام ويب، العرض الموضوعي «التسبيح عند النوم» `https://www.islamweb.net/ar/library/index.php?ID=26071&page=listing` | «فكبرا الله أربعاً وثلاثين واحمدا ثلاثاً وثلاثين وسبحا ثلاثاً وثلاثين فإن ذلك خير لكما مما سألتماه» |
| الدرر السنية `https://dorar.net/h/GplOuysh` | the same, at bedtime |

The app's card says the three phrases once and counts them four times, which matches nothing.
**Recommended shape, for Adel to accept or refuse:** one card, count 1, text «سبحان الله،
والحمد لله، والله أكبر», and the counts in the book-note slot the tahlil cards already use:
«ثلاثاً وثلاثين، ثلاثاً وثلاثين، وأربعاً وثلاثين». That keeps the whole unit in one card, as
every source prints it, without inventing a count for the three phrases together. Not applied.

### 5. Sleep 10 and 11, «اللهم رب السماوات السبع…» and «اللهم أنت الأول…»

| source | shape |
|---|---|
| Hisn al-Muslim, sleep entry (dataset [1][8]) | **one** dhikr containing both halves, in the app's order |
| إسلام ويب، أذكار النوم `https://www.islamweb.net/ar/fatwa/4514/` (entry 9) | the same single dhikr, same order: «اللهم ربّ السماوات، وربّ الأرض، وربّ العرش العظيم… أنت الأول فليس قبلك شيء، وأنت الآخر… اقض عنا الدين وأغنني من الفقر» |
| صحيح مسلم وأبو داود والترمذي والنسائي وابن ماجه (cited by إسلام ويب for that entry) | one dhikr, from أبو هريرة |

Both sources print it as one dhikr, so the app's two cards are a split of a single entry, each
carrying the full seven. **Recommendation:** merge into one card of seven, joined in the order
the cards already sit, which is the order both sources print. Not applied.

## Applied: the sleep tasbih split and the sleep pair merge (2026-12-15)

Both were ruled on by Adel.

**Sleep 9 became three counted cards**, not one card with a note, because this is a counting
app and the numbers are the point of the dhikr: «سبحان الله» ×33, «الحمد لله» ×33, «الله
أكبر» ×34 - the sunna as Hisn and the two Sahihs give it (البخاري 6318، مسلم 2727). The
whole unit is named once, in the first card's note only: «التسبيح ثلاثاً وثلاثين، والتحميد
ثلاثاً وثلاثين، والتكبير أربعاً وثلاثين». To flip back to one card with a note, replace the
three entries with the single Hisn entry and put the counts in the note; it is one commit
either way.

**Sleep 10 and 11 became one card of seven**, joined in the order they already sat, which is
the order Hisn [1][8] and إسلام ويب's fatwa 4514 both print.

**Sleep is 16 cards** (15, minus one for the merge, plus two for the split). The ruling
message said 17; the arithmetic gives 16, and the file records 16.

`LAYOUT_ADHKAR` is 5 now, so today's counts clear once. The virtue lines were re-pointed by
finding the card each line belongs to, not by shifting numbers: آية الكرسي (card 2), the last
two of al-Baqarah (card 3), «اللهم أسلمت نفسي إليك» (card 16).

## The extra sources Adel added: what each can actually be used for

Checked 2026-12-15, so the table can say plainly what was checked against what.

- **دار الإفتاء المصرية (dar-alifta.org).** Usable where a fatwa prints the wording or the
  count. It has fatwas on the times of the morning and evening adhkar
  (`https://www.dar-alifta.org/ar/fatwa/details/20149/`) and on related points, but no
  card-by-card adhkar text; each card therefore needs a fatwa that quotes it, and a card with
  no such fatwa is marked unchecked against دار الإفتاء rather than skipped.
- **الأزهر الشريف (azhar.eg, service.azhar.eg).** Its fatwa bank is readable
  (`http://service.azhar.eg/Services/FatawaBank/Home?mode=bank`), but a search of it turns up
  fatwas about adhkar rather than a full adhkar text, so the same rule applies: usable where
  a fatwa quotes the wording, otherwise unchecked with the reason. `alazhar.gov.eg` returned
  no search results at all.
- **إذاعة القرآن الكريم المصرية.** No text surface found yet; it is a broadcast service. Until
  a readable page is found it counts as unusable for wording, and that is what the table will
  say.

## Waking: compared against إسلام ويب and the hadith

| card | app says | sources | result |
|---|---|---|---|
| waking 1 | «الحمد لله الذي أحيانا بعد ما أماتنا وإليه النشور» | صحيح البخاري 6318 (باب التكبير والتسبيح عند المنام), the same wording in both narrations | agrees |
| waking 2 | «لا إله إلا الله وحده لا شريك له… سبحان الله، والحمد لله، ولا إله إلا الله، والله أكبر، ولا حول ولا قوة إلا بالله العلي العظيم، رب اغفر لي» | Hisn al-Muslim, waking entry (dataset [2][1]), word for word | agrees with Hisn |
| waking 3 | «الحمد لله الذي عافاني في جسدي، ورد علي روحي، وأذن لي بذكره» | إسلام ويب `https://www.islamweb.net/ar/fatwa/60335/`: سنن الترمذي عن أبي هريرة, «وحسنه الشيخ الألباني», same wording | agrees |
| waking 4 | آل عمران 190 إلى آخر السورة | Quran text | to be checked against the mushaf, not against an adhkar site - the app carries the mushaf's orthography |

No difference in the waking set. Waking 4 is the only card in the app that is pure Quran
text with no dhikr wording around it, so its check belongs to the mushaf source recorded in
ADHKAR-DATA.md.

## After-prayer: what the set contains, and the three tahlil cards

The set holds fourteen cards and its shape is Hisn's after-prayer chapter, split into one
card per dhikr. Three cards begin with the same tahlil and are **not** duplicates - each
continues differently, and the plain one is the hundredth of the tasbih:

- card 3: «لا إله إلا الله وحده لا شريك له… قدير، اللهم لا مانع لما أعطيت، ولا معطي لما منعت،
  ولا ينفع ذا الجد منك الجد»
- card 4: «… قدير. لا حول ولا قوة إلا بالله، لا إله إلا الله، ولا نعبد إلا إياه، له النعمة
  وله الفضل وله الثناء الحسن، لا إله إلا الله مخلصين له الدين ولو كره الكافرون»
- card 8: the plain tahlil alone, which is the hundredth declaration that completes the
  33 + 33 + 33, and its virtue line names the whole act for that reason.

Card 13 is the ten-times tahlil **with** «يحيي ويميت», and its note says «عشر مرات بعد صلاة
المغرب والصبح» - which is exactly the slot the four-source check found for that wording, and
is the strongest evidence that the app already carries both narrations in the right places:
the plain form in the morning and evening sets, the «يحيي ويميت» form after Maghrib and Fajr.

## Ruqyah: started, not finished

Four cards. Two checked so far:

- **ruqyah 4**, «أعيذكما بكلمات الله التامة من كل شيطان وهامة ومن كل عين لامة»: the wording is
  the hadith of Ibn Abbas in صحيح البخاري 3371, سنن أبي داود 4737 (كتاب السنة, باب في القرآن)
  and صحيح الترمذي, all three with the same words the card carries. **Agrees.**
- **ruqyah 2**, «أعوذ بكلمات الله التامات من غضبه وعقابه، وشر عباده، ومن همزات الشياطين وأن
  يحضرون»: the wording is سنن الترمذي 3528, from عمرو بن شعيب عن أبيه عن جده, in the chapter on
  what to say when frightened in sleep. The card's words match the hadith, and the grading is
  **حسن** - al-Albani in صحيح الجامع 701, and «حسن لغيره» in صحيح الترغيب 1601 (dorar.net's
  الموسوعة الحديثية). **Agrees.** One thing for the table: the hadith gives this dhikr for
  «إذا فزع أحدكم في النوم», so a reader meeting it in the ruqyah set is not told when it is
  said. A book note saying so would be the same kind of note the sleep cards already carry;
  I have not added it, because it is a change to the card and his call.

- **ruqyah 1**, «لا بأس طهور إن شاء الله»: the hadith of Ibn Abbas in صحيح البخاري 3616 (كتاب
  المناقب، باب علامات النبوة) and 5656 (كتاب المرضى، باب عيادة الأعراب), and إسلام ويب carries
  it in فتح الباري on that chapter. The card's words are the hadith's words. **Agrees.**
- **ruqyah 3**, «أعوذ بكلمات الله التامات من شر ما خلق»: صحيح مسلم 2708, the hadith of خولة بنت
  حكيم - «من نزل منزلاً ثم قال: أعوذ بكلمات الله التامات من شر ما خلق لم يضره شيء حتى يرتحل
  من منزله ذلك» - with إسلام ويب's explanation at `https://www.islamweb.net/ar/fatwa/72333/`
  and alukah on the same narration. **Agrees.** Its virtue was already recorded in the evening
  set from إسلام ويب 4514.

**The ruqyah set is closed: four cards, four agreements, no difference.**

That is where the pass stands: morning, evening, sleep, waking and after-prayer are compared
and recorded; ruqyah is half done; jawami and prophetic are untouched.

## Jawami and prophetic: the machine pass

Against Hisn al-Muslim, word for word with diacritics and mushaf spelling folded away:

- **jawami, all 13 cards**: exact match, no difference in any of them.
- **prophetic, 15 cards**: 13 exact. Two need a hand read before anything is said about them:
  - **prophetic 2**, resolved by hand: it is the dua for entering the mosque. Hisn prints
    «أعوذ بالله العظيم، وبوجهه الكريم، وسلطانه القديم، من الشيطان الرجيم» and then prints
    «[بسم الله، والصلاة]» as a bracketed variant (the same shape seen in the text copy at
    islamicbook.ws). ألوكة and إسلام ويب 3741 give the dua without that opening at all. The app
    follows the dua without it, which is what the two published sources print. **Variant, not
    an omission** - the table lists it as one.
  - **prophetic 7** - «الحمد لله حمداً كثيراً طيباً مباركاً فيه، غير مودَّع، ولا مستغنًى عنه
    ربنا»: Hisn prints «غير [مكفي ولا] مودَّع» with «مكفي ولا» inside brackets, which in Hisn's
    own typography marks a variant reading rather than part of the text, so the app following
    the shorter one is following the source's main line. **Variant, not an error.**

Everything else in both sets is word for word what the dataset holds, so the remaining work on
them is citation and variant work, not correction.

## Bedtime card 12: why the published counter said seven

The source entry is Hisn al-Muslim 107. The source dataset stores `count: 1`. The old
`count_of()` searched for Arabic number words anywhere, and matched the word for seven in
"Lord of the seven heavens". The initial bundled asset at 14c8b43 already had the bad count.
eeb0ea1 copied it to both halves; 539f284 preserved it when the card was rejoined. It is
an app-data error, not a separate narration.

- Sahih Muslim 2713a: https://sunnah.com/muslim:2713a
- Sunan Abu Dawud 5051: https://sunnah.com/abudawud:5051
- Jami al-Tirmidhi 3481 (the seven is part of the invocation): https://sunnah.com/tirmidhi:3481
- IslamWeb 4514, item 9: https://www.islamweb.net/ar/fatwa/4514/
- Hisn al-Muslim 107: https://www.imadislam.com/hisnulmuslim/028.htm

Keep the combined card and wording, set the completion target to one, and don't present
one as a prescribed numeric repetition. Card positions and `LAYOUT_ADHKAR` stay unchanged.
The counter caps a previously stored count at the current target for display only; it
does not reset or rewrite any stored count.

A regenerated comparison across all eight sets changed no card wording and no set sizes.
Only three generated targets differed: the old sleep tasbih target 4 (already replaced in
0.28.17 by 33/33/34) and the two generated fragments of this card (both 7 to 1). The release
asset, which differs from raw generator output because of curated changes, was edited only
at sleep card 12. Do not replace it with wholesale regenerated output. The source's explicit
seven recitations for `حسبي الله` is not the same parsing problem; the grading is tracked
separately. These checks are not a new independent hadith audit of all repetition counts.

Separate grouping question, not changed: sleep cards 5 and 6 are consecutive parts of one
dua in Muslim as quoted in IslamWeb and in Nasai. Both already count once and reading them
in order recites the complete dua once. See https://www.islamweb.net/ar/library/content/405/3879/%D8%A8%D8%A7%D8%A8-%D9%85%D9%86%D9%87
and https://www.islamweb.net/ar/library/content/406/10858/%D9%86%D9%88%D8%B9-%D8%A2%D8%AE%D8%B1.
