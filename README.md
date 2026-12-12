# إسلامنا (Islamna)

برنامج إسلامي للصلوات والقرآن والأذكار بدون إعلانات ومجاني

An Arabic-first app for prayer times and remembrance: the five daily prayers
computed on the device, the adhkar from Hisn al-Muslim with a counter for each
dhikr, and the full Quran in the Uthmani script. The interface is Arabic by
default and fully translated into English.

No accounts, no ads, no tracking. Everything works without a connection. The one
exception is the update check: when the reader taps «التحقق من وجود تحديث» the
app asks GitHub for the latest release, and that is the only network call in it,
made only on that tap. The application id stays `com.temoogin.nadi` from the
app's earlier name (ندي) so that builds install over each other.

## Features

- **Prayer times** for the chosen place, computed on the device from latitude,
  longitude and time zone. Country and city pickers, ten calculation methods
  (Egyptian General Authority, Umm al-Qura, Muslim World League, ISNA, Karachi,
  Dubai, Kuwait, Qatar, Singapore, Turkey), asr by the standard or Hanafi rule,
  and a per-prayer minute adjustment.
- **Next-prayer countdown** that ticks every second and rolls to tomorrow's fajr
  after isha.
- **Prayer alert** with a choice of sound: a bundled adhan recording, the
  phone's own alarm sound, or silent, with a play control on each choice so the
  sound can be heard before it is committed to. The adhan plays in a foreground
  service with a Stop action, because a three-minute recording started as a
  notification sound cannot be stopped. Alerts are re-booked after each one
  fires and after a reboot.
- **Reminder before the prayer**: a quiet card ten minutes before each prayer by
  default, with the lead time set to off, 5, 10, 15 or 20 minutes. It uses the
  phone's own notification sound, never the adhan, and it follows the per-prayer
  minute offsets.
- **Check for updates**: asks the release feed for the latest version, compares
  it with the installed one, and when a newer release exists downloads its APK
  and hands it to Android's own installer. Nothing installs silently; the system
  install screen always comes up.
- **Dua sections**: جوامع الدعاء (13 duas) and أدعية نبوية (16 duas). These are a
  selection of entries from the licensed dataset named in `ADHKAR-DATA.md`, not a
  chapter of any book. The categories they come from are دعاء الهم والحزن,
  دعاء الكرب, دعاء قضاء الدين, دعاء من استصعب عليه أمر, الدعاء بعد التشهد الأخير
  قبل السلام, دعاء السفر, دعاء دخول المسجد, دعاء الخروج من المسجد, الدعاء قبل
  الطعام, الدعاء عند الفراغ من الطعام, الدعاء عند إفطار الصائم, من أدعية
  الاستسقاء, دعاء من رأى مبتلى, دعاء الخوف من الشرك, دعاء الغضب and
  دعاء صلاة الاستخارة. Every entry is verbatim from the dataset.
- **Adhkar**: morning, evening, sleep, waking, and after-prayer sets, each dhikr with its
  own counter, the set marking itself complete for the day, and counters
  resetting the next day.
- **Quran**: all 114 surahs, 6,236 ayahs, in two modes - a 604-page mushaf page
  view using the Madinah division with the Amiri Quran font, and the simple
  reader. The last place read and the last page are remembered.
- **الرقية الشرعية**: six Quran passages with their references, four ruqyah duas
  from the licensed dataset, and short practical guidance. The Quran text comes
  from the bundled Tanzil text; the Tanzil credit line is shown.
- **Dark theme** with a one-tap toggle, a separate palette in `values-night`
  rather than the light colours reused.
- **Reading size** control, one setting shared by the adhkar and the Quran, with
  seven steps.

## Building

```
export JAVA_HOME=...   # JDK 17
export ANDROID_HOME=... # SDK with build-tools 34.0.0
./gradlew assembleDebug
```

The update check reads its feed address from the string resource
`update_check_url` in `app/src/main/res/values/strings.xml`. It is empty in the
repository; point it at this project's own releases
(`https://api.github.com/repos/<owner>/<repo>/releases/latest`) and the row in
the drawer will check, download and hand the APK to the installer. With it empty
the row says plainly that it cannot check.

The project targets AGP 8.5.2, Gradle 8.7, compileSdk 34, minSdk 24. The
repository ships `gradlew` but not `gradle-wrapper.jar`; run Gradle 8.7 directly
if the wrapper jar is absent.

## Bundled data and its provenance

Two text assets and one audio file are generated or downloaded rather than
written by hand. Each has its own note recording the source, date and licence:

- `assets/adhkar.json`: Hisn al-Muslim text, from the MIT-licensed dataset
  github.com/YousefAsalya/Islamic-Pro-azkar-API. See `ADHKAR-DATA.md`.
- `assets/quran-index.json` and `assets/quran/NNN.json`: Tanzil Quran Text,
  Uthmani, used verbatim under the Tanzil terms, split one file per surah so a
  phone never has to parse the whole book at once. See `QURAN-DATA.md`.
- `res/raw/adhan.ogg`: the app author's own adhan recording, re-encoded to mono
  Vorbis at quality 3 so it fits in the APK. Used with his permission; it carries
  no third-party credit because it is not third-party material.
- `res/font/amiri_quran.ttf`: Amiri Quran, SIL Open Font License 1.1. See
  `FONT-LICENCE.md` and `licences/Amiri-OFL.txt`.
- `assets/quran-pages.json`: the 604-page and 30-juz division, generated from
  Tanzil's metadata by `tools/generate_pages.py`.

None of the bundled text or audio is covered by the GPL-3.0 grant that applies
to this app's code. Each is included under its own terms, recorded in the files
above.

## Licence

The code is licensed under the GNU General Public License v3.0. See `LICENSE`.

## Updates, and Play Protect

The app checks GitHub for a newer release and, if there is one, downloads the
APK and hands it to Android's installer, with the user's permission. That needs
`INTERNET`, `REQUEST_INSTALL_PACKAGES` and a `FileProvider` for the file.

Since 12 December 2026, Google Play Protect blocks every new build of this
package on the maintainer's phone, including builds that differ from a working
one only in text layout, and including a debug build of the same code. Builds
that install: 0.25.30 and 0.25.40. Everything after 0.25.40 is blocked at the
package level; see `RELEASE-NOTES.md` for the timeline and what was ruled out. A
Play Protect appeal has been filed.

Nothing else in the app touches the network: the Quran, the adhkar, the adhan
times and the ruqyah are all local.
