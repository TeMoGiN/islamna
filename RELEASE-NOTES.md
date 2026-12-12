# Release notes

## The configuration that works, and must stay fixed

Confirmed on the phone on 12 December 2026: the in-app check found 1.0.2,
downloaded it, installed it over 1.0.1, and «نبذة عننا» showed 1.0.2. The update
path is now the delivery route: a build is published, the release is announced,
and the app updates itself.

Three things make that work together, and none of them should be changed on a
whim:

1. **Package `com.temoogin.islamna`.** A new identity, after Play Protect blocked
   every build of the old one.
2. **Signed with the debug keystore** (`2e39a493…d300`), which is the only
   certificate Play Protect lets install. It is backed up in the private
   `TeMoGiN/islamna-keys` repository and must never be lost.
3. **The in-app updater**, which reads this repository's release list, ignores
   the old v0.25.x generation, and compares the newest v1-or-above tag with its
   own versionName.

A change to any one of the three breaks the update path: a different key means
uninstall-and-wipe, a different package starts over, and a different version
scheme makes the check blind.

## v1.0.1 - the same app, signed with the debug key

The only change from 1.0.0 is the signing key. Play Protect blocked 1.0.0, which
was signed with the release key, and installed 1.0.1, which is signed with the
debug key every build that ever installed has carried. So the certificate was the
flagged thing: not the package, the permissions, the code or the build shape.

**The debug keystore is now this app's permanent signing identity.** Its
certificate is `2e39a493…d300`; it lives at `~/.android/debug.keystore` and a
copy, with the release key, in the private `TeMoGiN/islamna-keys` repository. If
it is lost, no future build can be installed over an existing one. `1.0.1` cannot
be installed over `1.0.0` and vice versa: same package, different key, so the old
one has to be uninstalled first, which wipes its data.

## v1.0.0 - the same app under a new package name

`com.temoogin.islamna`, versionCode 1, signed with the release key.

Play Protect blocked every build of `com.temoogin.nadi` after 0.25.40, whatever
the code, the permissions, the certificate or the build shape, so the package
itself was the problem. A new package is a new identity to Google. This is that
app: the same source, the same screens, the same Quran, adhkar, adhan and fonts.

Two things are new besides the name:

- **Signing.** This is signed with the release key (`CN=Adel Saeed, O=Islamna,
  C=EG`, SHA-256 `2c95a0ca6518499fbe1037ed5ba837badb1396968f323b0ad2c32a4471d77048`),
  not the debug key the 0.25.x builds used. Future builds must use the same key,
  or Android will refuse to install them over this one.
- **The update check reads this app's own releases.** The repository holds both
  generations: the old tags are v0.25.x, this app's tags start at v1. Reading
  the repository's newest release would compare 1.0.0 with 0.25.40 and could
  never find a newer build, so the check lists the releases, ignores anything
  below v1, and takes the highest of what is left. When a v1.0.1 exists it is
  found; when 2.0.0 exists it wins the comparison.

His old app keeps its data until he uninstalls it; the new package starts empty
because Android gives it its own storage.

## The Play Protect block: what happened, in order

Recorded because it is the evidence, and because it should not be rediscovered
by hand later.

- **About 10:15 on 12 December 2026** — 0.25.40 installed on the maintainer's
  phone and ran.
- **From about 10:22 the same day** — every build attempted was blocked by Play
  Protect on that phone: 0.25.41, 0.25.42, 0.25.43, 0.25.44, then 0.25.45 (the
  0.25.30 commit rebuilt with only the reading work on top) and 0.25.46 (the
  same current code built as a debug build, the shape 0.25.30 has).

Ruled out, one at a time, by building and testing rather than by argument:

- **The signing certificate** — 0.25.30 and every later build share the same
  debug certificate, and 0.25.30 installs.
- **The permissions** — 0.25.30 declares `INTERNET` and
  `REQUEST_INSTALL_PACKAGES`, downloads its own update and installs it, and is
  not blocked.
- **The source** — 0.25.45 differs from 0.25.30 in the reading layout and a fonts
  screen, nothing else: no permission, no component, no network call, no
  dependency.
- **The shape of the APK** — 0.25.46 is a debug build: debuggable, three dex
  files, no R8, no resource renaming, byte-for-byte the same kind of artefact as
  0.25.30. Blocked as well.

What is left is a block at the package level that began on Google's side around
10:20 that morning. Nothing in the source, the permissions, the certificate or
the build shape lifts it. **0.25.40 is the last build that installs**, and a Play
Protect appeal has been filed.

If a new build is ever needed for a real reason, build it normally and expect the
block: on that phone it will need "Install anyway" and that should be said up
front, not discovered.

## v0.25.44 - the 0.25.30 updater, on the current code

The update path is the one 0.25.30 shipped: `INTERNET` and
`REQUEST_INSTALL_PACKAGES`, the APK downloaded inside the update dialog with its
own progress bar, and the file handed to Android's installer through a
FileProvider. That is the mechanism that worked on his phone.

Everything from the last days of work is on top of it: one reading size across
the mushaf, the adhkar, the ruqyah screen and the home list; short adhkar centred
and bold; a sentence per line; the four Quran faces; the adhkar without the
ornate brackets.

## Superseded: the "no INTERNET" theory

For a while the record here said that declaring `INTERNET` at all got the
package blocked by Play Protect on the maintainer's phone, and that 0.25.40 was
therefore the last good build. Three builds after 0.25.40 were blocked:
0.25.41/0.25.42 (INTERNET plus a background download) and 0.25.43 (INTERNET plus
a single HTTPS request, nothing downloaded, no service).

That theory is wrong. 0.25.30 — which declares `INTERNET` and
`REQUEST_INSTALL_PACKAGES`, downloads the APK inside its own update dialog and
installs it through a FileProvider — runs on the same phone with its automatic
update working and no Play Protect warning. So the permission set is not the
cause, and 0.25.40 is not the last good build. 0.25.44 is built on 0.25.30's
update mechanism.

What is still not established is why the builds in between were blocked. The
signing certificate was ruled out early (0.25.39 carried the same debug
certificate as the builds that install, and was blocked anyway).

## v0.25.42 - the update check, with a way in

Same as 0.25.41 with one fix: the menu row that starts the check was missing, so
the check had no entry point. It is back in «المزيد».

The app asks GitHub whether a newer version exists, and if there is one it
downloads the APK in the background into the phone's Downloads folder, with a
progress notification that keeps running when he leaves the screen. Nothing is
installed: no REQUEST_INSTALL_PACKAGES, no PackageInstaller session, no
FileProvider. He opens the file from Downloads and installs it himself.

## v0.25.40 - no internet permission at all

One variable, to find out what Play Protect is objecting to: the INTERNET
permission is gone, and with it everything that used it — the version check, the
release-page link, the update strip on the home screen and the update row in the
menu. The app is now completely offline, which is what it always claimed to be.

Everything else is exactly as it was in 0.25.39: the adhan service, the
full-screen adhan, the exact alarms, the notifications, the boot receiver, the
coarse location, and the same signing certificate.

## v0.25.39 - the revert test

Same app as 0.25.38 — one reading size everywhere, short adhkar centred and bold,
a sentence per line, and no self-installer — signed with the debug certificate
that every build up to 0.25.33 carried, to find out whether Play Protect's block
follows the certificate.

This build can install over 0.25.33 but not over 0.25.34 to 0.25.38, which were
signed with the release key: those need one uninstall first.

## v0.25.38 - the app no longer installs anything

The self-updater is gone. The app still checks for a new version — by itself when
it opens, and from the menu — but when there is one it says so and opens the
release page in the browser. He downloads the APK there and installs it himself.

Removed with it: the download service, the install session, the installer intent,
the file provider that existed to hand over the APK, and the
`REQUEST_INSTALL_PACKAGES` permission. The app now declares no permission that
lets it install or replace another app, and holds no code that could.

Why: Play Protect blocked the release-keyed build as a harmful app. An app that
can install apps, sideloaded from outside Play, is exactly what that protection
blocks, and no permission juggling changes that. Trading the in-app install for a
browser tap is the honest way out.

## v0.25.37 - the short dhikr sits in the middle

A dhikr or ayah that fits in one or two lines at the reader's own size is now
centred in its card and set in bold, so it sits in the middle of the page instead
of hanging at the right edge with half the card empty. Anything that needs three
lines or more keeps the right-aligned flow, because centring a full passage reads
worse.

## v0.25.36 - a dhikr that holds two sentences

«اللَّهُمَّ عَافِنِي فِي بَدَنِي... لاَ إِلَهَ إِلاَّ أَنْتَ. اللَّهُمَّ إِنِّي أَعُوذُ بِكَ
مِنَ الْكُفْرِ وَالْفَقْرِ...» is one dhikr in حصن المسلم, not two: the source has both
sentences in a single entry, recited three times. What made it read as a run-on was
the layout, so a sentence that ends with a full stop now starts a new line. Five
entries in the adhkar carry a full stop; all five now breathe.

## v0.25.35 - one permission fewer

The app no longer declares `UPDATE_PACKAGES_WITHOUT_USER_ACTION`, the permission
that was there for a silent install. It was never confirmed to work, and its name
alone tells any security scanner that this app can replace packages without
asking. With it gone the updater does what it does best and what was verified:
download in the background, notification, the installer opens by itself, one tap
to install.

The code that would use a silent session is still there and still guarded: if the
permission is ever granted to this app, it is used, and if it is not, the
one-tap installer path runs. Nothing about the updater breaks without it.

## v0.25.34 - the build is signed properly

Every build up to now was signed with the Android debug key. It was the same key
every time, so updates installed over each other, but a debug certificate is not
a secret and Play Protect treats such an app the way it treats any unknown
sideload.

This release is signed with a release key made for this app: CN=Adel Saeed,
O=Islamna, 4096-bit RSA, valid until 2056, and the debug flag is off. That key
must never be lost: without it the app can never be updated again except by
uninstalling first. Its password and a copy of the keystore are kept in the
vault.

Because the signing key changes, this one cannot install over the old build.
Uninstalling first is the only way, and that clears the bookmarks and the dhikr
counts; the adhkar, the Quran and the settings themselves come back as they were.

## v0.25.33 - one size everywhere, and a download that finishes

**مقاس الخط بقى واحد في كل التطبيق.** الدرجة اللي تختارها في المصحف هي نفسها في
الأذكار والرقية وقائمة الصلوات في الرئيسية. خمسة عشر درجة، من ١٢sp لحد ٤٤sp.

**التحميل بيكمل في الخلفية.** التحديث بينزل في خدمة شغالة في الخلفية، فلو خرجت من
الصفحة أو من التطبيق أو شلته من قائمة التطبيقات، التنزيل بيكمل. في شريط تقدّم في
الإشعار، ولما يخلص الإشعار بيفتح شاشة التثبيت.

## v0.25.32 - four faces, and a bigger text

**اختيار الخط.** A new screen, «خط المصحف», from the side menu: four faces, each
shown with the same ayah in that face, and the current one marked «مختار». The
choice is remembered. The faces are named by number only, خط ١ to خط ٣ and
«خط new», because the face itself is the thing to look at.

**Text size.** The Quran page has its own range now, fifteen steps instead of
seven, from a small text up to a size that fills the screen. The smallest is
12sp and the largest 44sp; the page's own base size still follows how many ayat
the page holds.

The three faces from aliftype, SIL and Noto are OFL 1.1 and are credited on the
sources screen with their licence texts in `licences/`.

## v0.25.31 - the update announces itself

The app now says when there is a new version without being asked. When it opens
with a connection it asks the release feed quietly in the background, and if a
newer version exists a gold strip appears under the prayer card: the version
number and one tap to update. The tap runs the same download-and-install flow as
the menu row, including Android's install permission the first time.

The check never blocks the screen. It runs on its own thread, keeps its answer
so the strip appears on the next open without the network, asks at most once
every six hours, and says nothing at all when there is no connection. After
installing the new version the strip disappears by itself.

The About text now says this plainly: the network is used for one thing, the
update check, and it asks by itself when the app opens as well as when asked.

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
