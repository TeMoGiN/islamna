# Bundled fonts

Five faces ship in `app/src/main/res/font/`. Four of them are offered in «خط المصحف»; the fifth, DigitalKhatt IndoPak, belongs to the IndoPak script and is not a choice.

| file | face | version | terms |
|---|---|---|---|
| `scheherazade_new.ttf` | Scheherazade New (SIL International) | 3.300 | SIL Open Font License 1.1 — `licences/OFL-ScheherazadeNew.txt` |
| `scheherazade_bold.ttf` | Scheherazade New Bold, weight 700 (SIL International) | v21, fetched 2026-12-13 from fonts.gstatic.com (Google Fonts build of the SIL release) | SIL Open Font License 1.1 — `licences/OFL-ScheherazadeNew.txt` |
| `noto_naskh_arabic.ttf` | Noto Naskh Arabic (Noto Project Authors) | 2.021 | SIL Open Font License 1.1 — `licences/OFL-NotoNaskhArabic.txt` |
| `digitalkhatt_indopak.otf` | DigitalKhatt IndoPak (Amine Anane, Tarteel Inc.) | 0.1 | SIL Open Font License 1.1 — `licences/OFL-DigitalKhattIndoPak.txt` |
| `lateef.ttf` | Lateef (SIL Global, silnrsi/font-lateef, via google/fonts ofl/lateef) | 4.400 | SIL Open Font License 1.1 — `licences/OFL-Lateef.txt` |
| `quran_face_new.ttf` | KFGQPC HAFS Uthmanic Script (King Fahd Glorious Quran Printing Complex) | 0.18 | KFGQPC Electronic End-User License Agreement, not the OFL — see below |

Amiri Quran was bundled until 1.0.16 and is gone: on a real phone it drew empty boxes inside words of the Uthmani text, and neither its character map, its shaping, nor any render made here reproduced it. The bundled file was byte-identical to the official AmiriQuran 1.003.

The four OFL faces permit bundling in an application, including a
commercial one, provided the licence travels with the font and the font is not
sold on its own; the app ships each licence text in `licences/`.

## Written permission, held by the author and being filed

The author of the app states that he has obtained permission for every font the
app uses, including the KFGQPC face above, which is not OFL and whose own
end-user agreement is more restrictive than a free licence.

That written permission is **held and is being filed**. When it arrives it goes
in this directory next to this file, and this section will name what it covers
and the date it was granted. Until then this paragraph is the record that the
permission exists, and the face stays in the app on that basis.

No artwork from tanzil.net or any other mushaf is copied: the page frame, the
ayah markers and the surah cartouche are drawn by the app itself.
