# Changelog

## 0.28.16

- الورد اليومي: صناديق الهدف الخمسة بقت بلون الصفحة الكريمي وبإطار ذهبي رفيع زي إطار الصفحة،
  والأرقام جواها حبر غامق مقروء، والمختار بس هو الأخضر.
- زرار «حفظ» أخضر بنص كريمي، زي نص الصندوق المختار.

## 0.28.14

- أذكار ما بعد الصلاة: كل ذكر في كارت لوحده — الاستغفار ×٣، ثم «اللهم أنت السلام» ×١،
  والتسبيح ثلاثة كروت (سبحان الله ٣٣، الحمد لله ٣٣، الله أكبر ٣٣) ثم تمام المائة ×١.
- عدد «لا إله إلا الله وحده لا شريك له، اللهم لا مانع لما أعطيت» صار ١، وليس ٣.
- ملاحظات وقت الذكر خرجت من نص الذكر وبقت تحت الكارت: «عقب كل صلاة» لآية الكرسي،
  «عشر مرات بعد المغرب والفجر» ليحيي ويميت، «بعد السلام من صلاة الفجر» للهم إني أسألك.
- الذكران الخاصان بصلاة معيّنة يظهران بعد صلاتهما فقط: يحيي ويميت بعد المغرب والفجر،
  واللهم إني أسألك بعد الفجر. والباقي بعد الخمس كلها.
- تصحيح فاصلة لاتينية في نص، ومولد الأذكار بقى يقرأ عدد الذكر من بيانات المصدر.

## 0.28.13

- The spoken reminder now says «صلاة <الاسم> بعد قليل», without «قادمة», in the matched
  five-clip set Adel approved. The voice notification's text matches the spoken wording.
- Five clips, 152 KB in total. See REMINDER-VOICE.md.

## 0.28.12

- Reminder card ten minutes before each prayer, as before, and again five minutes before.
- Spoken reminder on the five-minute one: one short sentence naming the prayer, played on
  the alarm stream by its own service, in the voice chosen from the samples.
- The voice stays quiet when the phone is silent, on vibrate or in do-not-disturb; the
  cards still arrive.
- Five clips bundled as Ogg Vorbis, 180 KB in total. See REMINDER-VOICE.md.

## 0.25.3

- The corner medallion no longer paints a background square. It filled its own
  square with the paper colour, which is near-black in the night palette, so on
  any screen where a lighter surface reached that corner it showed as a black
  rounded block under the ornament. The frame now stops its rules where they
  meet the medallion's quarter disc, so the corner needs no mask.
- The mushaf page keeps its four medallion views and gives each the paper colour
  as a plain background, since that screen is paper behind them in both palettes.
- «جوامع الدعاء» and «أدعية نبوية» each get a full-width row of their own, at the
  same text size as their neighbours. Button order unchanged.
- The mushaf's basmalah now stands on its own line above each Quranic passage in
  the adhkar instead of sharing the verse's first line. 18 passages carry it that
  way; 3 quoted inside a narration stay inline. tools/basmalah_newline.py does it
  and is idempotent; tools/quran_in_adhkar.py now refuses to run twice, because a
  second run cut into the narration text in front of a basmalah.

## 0.24.0

- Mushaf header: the juz and page labels keep their split placement and now sit
  at the same 34 dp text inset as the body, inside the frame, instead of on the
  frame's vertical rules. Their earlier centred look was the empty-view gravity
  bug, not a design.
## 0.23.0

- Fixed the kaf that read as a lam at the end of a line. The glyph was never
  missing: marks in Amiri Quran carry ink up to 0.648 em past their advance, and
  the text view clipped it. The view now reaches to the frame's inner rule while
  the text keeps its 34 dp inset, leaving 13 dp of slack inside the view.
- Body set to simple break strategy, no hyphenation, and not clipped to padding.
- Foot rule: juz and page labels hug the two ends with a spacer between them, so
  the centre medallion stays clear; the rule's height comes from its drawn ratio.
- tools/audit_glyphs.py: shapes the whole Quran text through HarfBuzz and fails
  if any character has no glyph.
## 0.22.0

- The tezhip frame is now a container (TezhipFrame) and every screen uses it:
  the home and categories screen, the adhkar reading screens, Ruqyah, the simple
  reader and the surah list. The rules are drawn by the view and the corner
  medallions sit over the content, so the frame stays put while content scrolls.
- Adhkar and dua text is set in Amiri Quran; counters, progress and numerals stay
  in the interface font. Font ladder and scrolling inside the frame unchanged.
- The simple reader draws ayah numbers in the same rosette as the page view.
## 0.21.0

- Mushaf page view redrawn with the Ottoman-style ornament set: four corner
  medallions plus straight rules, surah band, basmalah panel, ayah rosettes in
  two widths, and a foot rule carrying the juz and the page number.
- Quran text keeps a 17.5sp floor; a page that does not fit scrolls inside the
  frame instead of shrinking further.
- Text clears the frame rules, and the basmalah and surah name shrink to sit
  inside their panels on any screen width.
- Amiri Quran now sets the simple reader too, so both Quran modes match.
- The source line under the surahs and the Ruqyah credit are gone. Every source
  is listed on the home screen under المصادر with its licence and link, as
  Tanzil's terms require.
- Adhan recording provenance: the app author's own recording, used with his permission. (An earlier line here credited Wikimedia Commons, File:Beautiful adhan.ogg, CC0; that was wrong — the bundled file is 191 s mono, the Commons file is 154 s stereo, so they are not the same recording.)
## 0.18.0

- Font size controls inside the mushaf page view, in its own header. The header
  and footer stay fixed while the page body scrolls when the chosen size does
  not fit on one screen, and a vertical scroll is never read as a page turn.

## 0.17.0

- Mushaf page view: the 604-page Madinah division from Tanzil's page and juz
  metadata, one page on screen, swipe or buttons to turn, a frame, a surah
  cartouche, juz and page numbers, and ayah rosettes. Amiri Quran (SIL OFL) is
  bundled for it. The simple reader stays as the second mode.
- The basmalah is now split out of ayah 1 for every surah except الفاتحة and
  التوبة, in the generated assets, so no screen shows it inside a verse.

## 0.16.0

- Dark theme with a one-tap toggle and its own palette, applied to every screen.
- الرقية الشرعية: Quran passages with references from the bundled text, the
  ruqyah duas the licensed dataset carries, and short practical guidance.

## 0.15.0

- Two dua sections: جوامع الدعاء with 13 entries and أدعية نبوية with 16, both
  selected verbatim from the licensed adhkar dataset.

## 0.14.0

- Waking adhkar added as a fifth set, from the same licensed dataset.
- Tasbih removed at the user's request, with its screen, strings and saved count.

## 0.13.0

- Fixed the Quran reader crashing on open: its layout put two children inside
  one ScrollView, which Android rejects at inflation time. The reader is now a
  single TextView in a single ScrollView, and the whole screen is wrapped so a
  failure shows the error and offers to share it.

## 0.12.0

- Quran assets split: a 5 KB index plus one file per surah, so the list opens
  without parsing the whole book and a surah is loaded only when it is opened.
  Load failures now show a message on screen instead of a blank page.
- Prayer times shown on a 12-hour clock with ص/م, in the list, the next-prayer
  card and the alert.

## 0.11.0

- Reading size control: seven steps, shared by the adhkar sets and the Quran
  reader, saved on the device.
- Qibla removed at the user's request: the screen, the bearing maths, the
  compass view and the main-screen button are all gone.

## 0.10.0

- High latitudes: when the sun never reaches the twilight angle, fajr and isha
  use the one-seventh-of-the-night rule and are labelled as such on screen and
  in the alert. Where the sun does not rise or set at all, the app says so
  instead of showing a made-up time.

## 0.9.0

- Per-prayer minute adjustments, applied to the displayed times and to the
  scheduled alerts.

## 0.8.0

- Adhan sound picker: the bundled adhan recording (the author's own, used with
  his permission), the phone's alarm sound, or silent. Each choice is its own
  notification channel.
- Adhkar sets for sleep and after-prayer, alongside morning and evening.
- Tasbih counter with 33, 99 and 100 targets.
- Qibla bearing from the chosen city, computed from coordinates.

## 0.7.0

- Bundled adhan recording and sound channels.

## 0.6.1

- Quran reader: surah list, ayah view, last-position memory, and the Tanzil
  credit line required by the text's terms.

## 0.5.0

- Adhkar text replaced with the MIT-licensed Hisn al-Muslim dataset, generated
  into an asset with its provenance recorded.
- Counter display reads "٢ من ٣".
- Per-prayer alerts.

## 0.2.0

- Morning and evening adhkar with per-dhikr counters and per-day completion.

## 0.1.0

- Prayer times, next-prayer countdown, country and city pickers, ten calculation
  methods, asr rule picker.
