# The spoken pre-prayer reminder

Twice before each of the five prayers the app shows its reminder card: ten minutes before,
and again five minutes before. On the second one, and only then, it also speaks one short
sentence naming the prayer, unless the phone is silent or in do-not-disturb.

## What is bundled

Five clips, one per prayer, in the voice Adel chose from the four samples sent to him.
Each clip says «صلاة <الاسم> قادمة بعد قليل».

| File | Prayer | Says | Length |
| --- | --- | --- | --- |
| `assets/reminders/fajr.ogg` | Fajr | صلاة الفجر قادمة بعد قليل | 3.80 s |
| `assets/reminders/dhuhr.ogg` | Dhuhr | صلاة الظهر قادمة بعد قليل | 3.80 s |
| `assets/reminders/asr.ogg` | Asr | صلاة العصر قادمة بعد قليل | 3.80 s |
| `assets/reminders/maghrib.ogg` | Maghrib | صلاة المغرب قادمة بعد قليل | 3.80 s |
| `assets/reminders/isha.ogg` | Isha | صلاة العشاء قادمة بعد قليل | 3.80 s |

## Source and conversion

The five clips were delivered as WAV, mono, 44100 Hz, 16-bit, time-stretched to an
identical 3.80 s each and loudness-normalised to -16 LUFS and -1.5 dBTP, about 335 KB
each. They are bundled as Ogg Vorbis, mono, 44100 Hz, quality 4: 35-38 KB each, 182 KB
for all five instead of 1.6 MB. Nothing else was changed: no trimming, no gain, no
re-recording, so the matched pace and level of the delivered set is what plays.

Earlier sets are not bundled. The first was performed prayer by prayer and drifted in tone
and pace between the five; Adel caught it. Later batches were superseded in turn until he
picked the isha take as the tone reference. Every clip shipped here is built on that take:
same voice, each time-matched to its 3.80 s, so the pace is identical across the five.
Only this set ships.

The spoken text is the app's own string `reminder_voice_body`, filled with the prayer
name from the same `fajr`/`dhuhr`/`asr`/`maghrib`/`isha` keys the alarm and the widget
use, so the card and the voice cannot drift apart.

## When it speaks, and when it does not

Both reminders are booked on the same exact-alarm path as the adhan, at the prayer's own
time minus the lead in Settings (ten minutes by default) and minus five minutes, so they
survive deep sleep. When they fire:

- the card is always shown, at both times, and
- the clip plays once, on the five-minute one, only when the ringer is on normal **and**
  do-not-disturb is off.

Silent, vibrate and do-not-disturb all hold the voice back. Both cards still arrive, so a
quiet phone gets the reminder without speech.

A prayer whose clip is missing from the build is not silent by accident: `hasClip` is
checked before anything starts, and the card carries the sentence instead.
