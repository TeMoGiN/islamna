# Release notes

## v0.25.45 - 0.25.30 with the reading work only

Built from the 0.25.30 commit itself, not from a later tree. The update code is
untouched: `UpdateCheck.kt`, `update_paths.xml` and the manifest are exactly what
0.25.30 shipped, so the app updates the way it updates today.

Ported on top, and nothing else:

- one reading size, shared by the Quran page, the adhkar, the ruqyah screen and
  the prayer list, with a wider range and a floor and ceiling on each screen so
  a row of the prayer list cannot push its own time off the edge
- a sentence per line: a full stop starts a new line
- the ornate brackets around a quoted surah are drawn as plain text in the adhkar
- text that follows the closing bracket of a passage starts on its own line
- a short dhikr, two lines or fewer at the size he is reading at, is centred and
  bold; a longer one keeps the right-aligned flow
- the four Quran faces and the fonts screen (Amiri Quran, Scheherazade New, Noto
  Naskh Arabic, and the new face), each under SIL OFL 1.1 with its licence text
  in `licences/`

Not ported, because they came after 0.25.30 and are not reading work: the update
banner on the home screen, the background download service and its notification
channel, and the later rewrite of the update check.

## v0.25.30 - the basmalah on its own line

In «أذكار النوم» the hadith that quotes the three surahs carries the basmalah
that opens each surah, and the text had it glued to the end of the verse before
it: it read as part of that verse and wrapped wherever the line had room, so it
came out split and uncentred.

The basmalah that opens a passage now stands on its own line, centred, and the
passage under it keeps the column's alignment. One shared helper lays it out, so
the same rule holds on every adhkar screen and on the ruqyah screen. The basmalah
quoted inside a sentence, with no passage under it, is left where it is.

## v0.25.29 - the first published build

The first build whose update check has somewhere to look, and the round of work
that followed the first look at 0.25.7.

**Hijri date.** Today's Hijri date now sits under «أوقات الصلاة اليوم» on the
home screen, in Arabic month names with Arabic-Indic digits and «هـ». It comes
from the phone's own Umm al-Qura calendar, not from arithmetic in the app, and
the English interface shows the same date in Latin digits.

**The prayer alert, on a locked phone.** When the phone is locked or the screen
is off, the adhan takes the screen: the prayer's name, the place, the time, and
two buttons, «إيقاف الأذان» and «فتح التطبيق». When the phone is in his hand it
arrives as a banner instead. On Android 14 and later the app checks whether the
system still allows a full-screen alert, says so on the settings screen when it
does not, and falls back to a banner rather than failing silently.

**The reminder before prayer.** Ten minutes before each prayer, by default, on
its own notification channel at high importance, so it is a banner over whatever
is on screen and never a full screen. It does not compete with the adhan: if the
prayer arrives while the reminder is still up, the adhan takes the top of the
screen.

**Adhkar reminders.** Four daily reminders, waking, morning, evening and sleep,
each with its own time and its own switch, on a high-importance channel, opening
the matching adhkar set. The reminder lines are the two verses from سورة الكهف
(الكهف ٢٤), read from the bundled text, not typed.

**The finished dhikr.** A dhikr whose repetitions are done now shows a wash over
its own card rather than a different card: pale green in daylight, a quiet lift
at night, with the words staying the brightest thing on the panel.

**Settings.** اللغة, شكل الوقت and شاشة الأذان open a chooser in the app's own
style and change nothing until a choice is made; backing out leaves the setting
as it was. A row whose value was a whole sentence no longer collapses its label
into a column of letters, and the explanation now sits under the title where it
belongs.

## v0.25.7 - first public release

The first tagged build: an Arabic-first app for prayer times, adhkar and the
full Quran, working entirely offline.

**Prayer times.** Computed on the device from the chosen place, ten calculation
methods, standard or Hanafi asr, per-prayer minute offsets, a countdown to the
next prayer, and the times for the day listed under the home screen.

**Prayer alert and reminder.** The alert plays the adhan recording, the phone's
own alarm sound, or nothing. The recording plays in a foreground service with a
Stop action, since a notification-channel sound cannot be stopped once started.
A quiet reminder comes ten minutes before each prayer by default, with the lead
time set to off, 5, 10, 15 or 20 minutes; it uses the notification sound, never
the adhan, and it follows the per-prayer offsets.

**Adhkar.** Morning, evening, waking, sleep, jawami al-dua, prophetic duas,
after-prayer and ruqyah sets. Every entry has a counter that stops at its target,
a finished entry takes a pale green panel and «تم ✓», and the counts reset with
the day. Quranic passages carry the basmalah centred on its own line with the
verse beneath it.

**Quran.** All 114 surahs and 6,236 ayahs in the Uthmani script, in two modes: a
604-page mushaf page view drawn by the app with the Amiri Quran font, and a
simple reader. The last place read and the last page are remembered.

**Interface.** Arabic by default with a full English translation, a dark theme
with its own palette, a reading-size control shared by the adhkar and the Quran,
and a drawer holding the settings, the sources and the update check.

**Sources.** Every bundled text, font and recording is recorded with its origin,
date and licence in `ADHKAR-DATA.md`, `QURAN-DATA.md`, `FONT-LICENCE.md` and the
المصادر screen inside the app.

### Notes for maintainers

- The update check has no feed until `update_check_url` is set; see the README.
- The application id is `com.temoogin.nadi` from the app's earlier name, kept so
  that builds install over each other.
- The repository ships `gradlew` without `gradle-wrapper.jar`; run Gradle 8.7
  directly, or add the wrapper jar.
- The release build reads its signing details from `~/.nadi-signing.properties`,
  outside the repository, so no key material is committed.
