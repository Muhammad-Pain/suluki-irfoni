# Content governance for the Suluki Irfoni library

## Purpose
This policy governs Quranic vocabulary, Quran reading instruction, hadith, fiqh, tariqa literature, translations, commentaries, and audiobooks in the app.

## Required metadata
Every item must have:
- stable internal ID and content type;
- original author/compiler/reciter and attribution role;
- original title, language, publication/edition details;
- source URL or bibliographic citation;
- exact scope (whole work, chapter, excerpt, single narration);
- text/translation/audio rights status and license evidence;
- verification status, reviewer, and review date;
- any scholarly disagreement or uncertainty.

## Hadith record
Required fields: Arabic text; translation and translator; collection; book/chapter; hadith number and edition; Companion narrator; chain/isnad if available; grading label; grading scholar and cited source; notes on variant wordings. A collection's name alone is not a grading. Sahih al-Bukhari and Sahih Muslim are distinct from other collections whose narrations require individual grading. Where scholars differ, show the disagreement rather than choosing an unreferenced grade.

## Fiqh record
Required fields: issue; school; ruling category; relied-upon source and edition; evidence and method summary; relevant disagreement; date reviewed; reviewer. Separate educational summaries from fatwas. A single narration must not be displayed as a self-sufficient legal ruling.

## Tariqa and tazkiya record
Required fields: author; work; period; tradition/context; edition; translator; section/page; source; whether quoted, translated, summarized, or commented upon. Distinguish historical attribution from later attribution and mark disputed material.

## Audiobook record
Required fields: work and edition; reader/reciter; language; recording source; complete/excerpt status; license/permission; file/stream URL; chapter timings; download permission. TTS is labeled synthetic and must comply with the text license.

## User safety and data preservation
- No content import may trigger a destructive database migration.
- User notes, bookmarks, reading positions, and playback positions must remain intact through upgrades.
- Downloads are optional and removable individually; never silently clear user-created content.
- No religious content is labeled verified until source and rights review are complete.

## First-pass curated bibliography (catalog candidates, not yet imported full texts)
### Hadith
- Sahih al-Bukhari — Muhammad ibn Isma'il al-Bukhari.
- Sahih Muslim — Muslim ibn al-Hajjaj.
- Sunan Abi Dawud — Abu Dawud al-Sijistani.
- Jami' al-Tirmidhi — Muhammad ibn 'Isa al-Tirmidhi.
- Sunan al-Nasa'i — Ahmad ibn Shu'ayb al-Nasa'i.
- Sunan Ibn Majah — Muhammad ibn Yazid Ibn Majah.
- Al-Muwatta — Malik ibn Anas.
- Musnad Ahmad — Ahmad ibn Hanbal.

The last six are not to be treated as uniformly sahih collections. Individual reports need a cited grading or a clearly stated compiler methodology.

### Hanafi fiqh track candidates
- Mukhtasar al-Quduri — foundational study text.
- Nur al-Idah and Maraqi al-Falah — worship-focused study.
- Al-Hidayah — al-Marghinani.
- Bada'i al-Sana'i — al-Kasani.
- Radd al-Muhtar — Ibn 'Abidin.
- Al-Fatawa al-Hindiyya — collective Hanafi reference.

This is a curriculum shortlist, not a fatwa ranking. A qualified reviewer must select the actual edition and explain the level and scope.

### Classical tariqa / tazkiya candidates
- Al-Risala al-Qushayriyya — Abu al-Qasim al-Qushayri.
- Kashf al-Mahjub — Ali ibn Uthman al-Hujwiri.
- Al-Luma — Abu Nasr al-Sarraj.
- Ihya' 'Ulum al-Din — Abu Hamid al-Ghazali.
- 'Awarif al-Ma'arif — Shihab al-Din al-Suhrawardi.
- Selected works attributed to Abd al-Qadir al-Jilani, Baha al-Din Naqshband, and Jalal al-Din Rumi, with attribution and edition checked individually.

These are catalog candidates only. No complete text, modern translation, or audio is presumed reusable until rights are checked.

## Initial source and rights notes
- Sunnah.com documents an API for a portion of its checked hadith data and says API access requires a key. Its about page says it does not permit scraping or mass reproduction of whole collections. Integrate through authorized API access or another licensed corpus; do not scrape.
- Project Gutenberg lists its 1911 English translation of Kashf al-Mahjub as public domain in the USA. That statement does not establish worldwide status for every edition, translation, or audio performance.
- Arabic Collections Online describes itself as a public-domain Arabic digital library; check each scanned item's edition and rights before embedding.
- A modern publisher's typesetting, critical apparatus, translation, audio reading, or recording may have separate rights even when the classical author's original work is old.

## Verification workflow
1. Identify the exact work/edition/source.
2. Check text and audio rights separately.
3. Compare Arabic primary text against the selected edition.
4. Verify attribution, numbering, chain and grading (for hadith).
5. Have fiqh and spiritual-practice content reviewed by a qualified scholar for the stated school/context.
6. Publish with citations and a visible correction/report mechanism.
