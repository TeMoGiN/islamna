# Release notes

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
