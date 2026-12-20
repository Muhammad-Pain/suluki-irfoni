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
