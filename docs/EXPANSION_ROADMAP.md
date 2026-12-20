# Suluki Irfoni — expansion roadmap

This work is being developed on `feat/quran-learning-and-suluk-expansion`. The production `main` branch is not changed by this roadmap commit.

## Product goals

Expand the existing offline-first Android app without replacing its current Quran text, prayer content, tariqa lessons, audio, or user progress.

## Workstreams

### 1. Quran vocabulary academy
- Build a curated, expandable Quranic vocabulary corpus; do not impose a 1,000-word ceiling.
- Rank entries by Quranic frequency and learning value, while distinguishing surface forms from lemmas and roots.
- Each entry must include fully-vowelled Arabic, Tajik meaning, transliteration/pronunciation guidance, verified Quran references, and a clear part-of-speech / morphology label where available.
- Daily lessons, recall exercises, multiple-choice recognition, Arabic-to-Tajik and Tajik-to-Arabic practice, streaks, review queue, and spaced repetition.
- Show coverage as a measured estimate over the selected corpus, not as a guarantee that a learner understands the same percentage of complete ayah meanings.
- Do not fabricate word-level translations from whole-ayah translations. Use a traceable Quranic lexicon/corpus and review ambiguous meanings in context.

### 2. Quran reading course
- Progressive path: Arabic letters and letter shapes; articulation points (makharij); short vowels and sukun; tanwin; shaddah; madd; joined reading; waqf/ibtida; tajwid rules; guided ayah practice.
- Audio examples and repeat/listen controls where reliable recordings are available.
- Preserve the existing Tajwid lessons and connect them to the new learning path instead of duplicating them.

### 3. Post-prayer adhkar
- Add configurable, clearly sourced sequences with per-step targets, optional audio/haptic cues, automatic transition, pause/resume, and a visible manual override.
- Keep Quranic verses and transmitted adhkar text exact; identify the source and avoid presenting one tariqa's wird as universally obligatory.
- Make the requested Ayat al-Kursi → 33 SubhanAllah flow a selectable preset, not a hard-coded rule for every user.

### 4. Tasbih and ambient audio
- Add bead/tasbih sound options and adjustable pace (slow, medium, fast).
- Support hands-free automatic counting with a clear pause/stop control and screen-awake option.
- Ambient water/rain sounds remain optional and must stop reliably when leaving the screen.

### 5. Irfani learning and visual design
- Improve home/menu hierarchy, transitions, motion restraint, accessibility, and typography.
- Expand the learning library: adab, muraqaba, lataif, terminology, tariqa histories, silsilas, biographies, and structured daily study plans.
- Attribute teachings to their sources and distinguish book-specific tariqa practice from general Islamic guidance.

### 6. Khatm and duas
- Review and complete the Quran completion workflow and dua content with source attribution.
- Preserve existing khatm progress and allow users to resume.

## Data safety requirements

- Do not remove, reset, or rewrite existing user data.
- Before any Room schema change: inspect the current schema and backup/restore flow, add a non-destructive migration, and test migration from every supported prior version.
- Remove reliance on destructive fallback only after all supported migrations are implemented and tested; never ship a schema change that can silently drop user progress.
- Include DataStore settings in backup/restore validation.
- Keep the work on this feature branch until build and regression checks pass.

## Acceptance checks

- Existing lessons, zikr totals, journals, favorites, khatm progress, Quran reading position, and settings remain intact after upgrade.
- Vocabulary progress survives app restart and backup/restore.
- Daily review scheduling is deterministic and works offline.
- Automatic adhkar sequence can be paused, resumed, corrected, and exited without losing the current step.
- Audio does not overlap or continue after leaving its screen.
- Quran Arabic and citations are checked against the selected source corpus.
- Build, unit tests, and migration tests pass before merge.


### 7. Hadith library and narrator research
- Build a searchable library of rigorously sourced narrations, beginning with Sahih al-Bukhari and Sahih Muslim, then carefully curated narrations from the Sunan collections, Muwatta Malik, Musnad Ahmad, and other recognized compilations.
- Never label an entire collection "all sahih": collections differ in their inclusion criteria. For every narration store collection, book/chapter, stable hadith number/edition, Arabic matn, narrator/Companion attribution, isnad when available, grading, grading scholar/source, and a link to the cited edition.
- Distinguish "sahih by collection author's conditions", "graded sahih by named hadith scholar", "hasan", "da'if", and "grading disputed". Do not silently collapse multiple scholarly gradings into one.
- Add narrator profiles and a simple isnad view only when verified structured data exists; do not infer narrator reliability or invent missing chains.
- Hadith search, topic collections, bookmarks, daily hadith, and offline reading should work without presenting isolated narrations as standalone fatwas.
- Respect provider API terms and reproduction limits. Sunnah.com explicitly offers an API for part of its checked data and prohibits scraping/mass reproduction of its collections; request authorized API access or use independently licensed datasets.

### 8. Fiqh learning library
- Provide a structured course with purification, prayer, fasting, zakat, hajj, halal/haram, family transactions, ethics, and contemporary questions.
- Present the Hanafi school as a clearly labeled study track if that is the selected local curriculum; include comparative views from other Sunni schools where reliable references are available.
- Each ruling must show school, relied-upon reference, chapter/page or stable digital citation, level (introductory lesson / scholarly disagreement / fatwa), and review date.
- Explain evidence and legal methodology in accessible language. Do not derive a ruling from one hadith in isolation and do not present the app as a mufti.
- Include a glossary for usul al-fiqh, qiyas, ijma, sunnah, wajib, fard, makruh, and other technical terms.

### 9. Classical tariqa and tazkiya library
- Build a catalog of classical works and biographies, with author, period, original language, school/tariqa context, subject, edition/translator, source, and rights status.
- Initial research catalog candidates: al-Risala al-Qushayriyya (Abu al-Qasim al-Qushayri), Kashf al-Mahjub (Ali al-Hujwiri), al-Luma (Abu Nasr al-Sarraj), Ihya Ulum al-Din (Abu Hamid al-Ghazali), Awarif al-Maarif (Shihab al-Din al-Suhrawardi), and selected works of Abd al-Qadir al-Jilani, Baha al-Din Naqshband, and Jalal al-Din Rumi.
- Classify works by topic and tradition; do not imply that all works represent every tariqa or that every attribution is undisputed.
- Provide chapter summaries and study notes authored for this app, with citations to the underlying work and clear separation between quotation, translation, and commentary.

### 10. Audiobook and listening experience
- Add an audio library alongside the reading library: stream or download only audio that is public domain, openly licensed for the intended use, or explicitly permitted by the rights holder.
- Support background playback, lock-screen controls, playback speed, sleep timer, chapter/track navigation, bookmarks, resume position, offline downloads, and optional synchronized text.
- Clearly identify the reader/reciter, edition, language, source URL, license/permission, and whether the recording is complete or excerpted.
- For works without authorized recordings, provide a read-aloud/TTS option only where the text license permits it; label synthetic narration and never imply it is an author's or scholar's voice.

### 11. Additional learning and daily-use tools
- Add a personal study planner, reading goals, notes/highlights, cross-references between Quran, hadith and fiqh, glossary, searchable source index, and revision reminders.
- Add guided Arabic grammar (nahw/sarf) linked to the Quran vocabulary course.
- Add accessibility options: adjustable Arabic font, font size, contrast, right-to-left correctness, reduced motion, and audio-only operation.
- Add optional local export/import of user data and a clear backup verification flow.
- Add a "source quality" indicator to every content item: verified primary text, checked translation, scholarly commentary, app-authored explanation, or unreviewed candidate.

## Scholarly and licensing governance
- Keep primary text, translation, commentary, and app-authored notes as separate fields and separately credited assets.
- No fabricated hadith, isnad, narrator attribution, scholarly quote, fiqh ruling, book text, or audio recording.
- A content item cannot ship as "verified" until its source, edition, rights status, and reviewer/check status are recorded.
- Copyright status is checked per edition, translation, audio performance, and jurisdiction; an old author's death does not automatically make a modern edition or recording free to reproduce.
- Use official APIs or permissioned/openly licensed corpora. Where redistribution is not permitted, link to the authorized source rather than copying the content into the app.
