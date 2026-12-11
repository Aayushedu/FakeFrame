# Fake Frame — Offline Malayalam Database Progress

- **Updated (UTC):** 2026-12-11T07:48:40Z
- **Paused:** `False`
- **Git:** branch=`main`, commit=`2fc6b25`, dirty=`True`

## Checkpoints

### CP00 — Inspect source and create a backup `[DONE]` (completed)
- **Last update:** 2026-12-11T07:07:07Z
- **Completed:**
  - Verified existing Kotlin/Compose Fake Frame baseline (FakeFrame/)
  - Preserved FakeFrame-Android-Source.zip as pre-DB backup FakeFrame_backup_pre_db.zip
  - Copied original build_malayalam_movies_2000_2026.py unchanged to tools/
  - Initialized local git checkpoint commit without global config changes
- **Artifacts:**
  - `../FakeFrame_backup_pre_db.zip`
  - `tools/build_malayalam_movies_2000_2026.py`
  - `tools/checkpoint_manager.py`
- **Validation:**
  - Baseline APK FakeFrame-debug.apk (12,984,910 bytes) and 16/16 unit tests already verified
- **Next action:** Run CP01 to verify Python, SQLite, JDK, Gradle, Git, disk space, and IMDb/Wikidata endpoints

### CP01 — Verify Python and development tools `[DONE]` (completed)
- **Last update:** 2026-12-11T07:08:05Z
- **Completed:**
  - Verified Python 3.12.10, SQLite 3.49.1, JDK 17.0.21, Git 2.55.0, Gradle 8.11.1
  - Confirmed 153+ GB free disk space
  - Verified https://datasets.imdbws.com/ HTTP 200 + Accept-Ranges: bytes and Wikidata API HTTP 200
- **Validation:**
  - Toolchain and HTTP Range support verified cleanly
- **Next action:** Implement resumable downloader and execute CP02

### CP02 — Download IMDb datasets `[DONE]` (completed)
- **Last update:** 2026-12-11T07:15:43Z
- **Completed:**
  - Downloaded and gzip-verified all 6 IMDb TSV files
  - title.ratings.tsv.gz (8,802,999 bytes)
  - title.basics.tsv.gz (231,973,907 bytes)
  - title.crew.tsv.gz (84,565,554 bytes)
  - title.akas.tsv.gz (527,551,595 bytes)
  - name.basics.tsv.gz (314,263,489 bytes)
  - title.principals.tsv.gz (794,739,514 bytes)
- **Artifacts:**
  - `C:\Users\aayus\.gemini\antigravity\scratch\FakeFrame_imdb_work\raw`
- **Validation:**
  - All 6 .tsv.gz files matched Content-Length and passed streaming gzip decompression; total raw size = 1,961,897,058 bytes (1961.90 MB)
- **Next action:** Run CP03 extraction of 2000-2026 >=500-vote IMDb movie candidates + Malayalam AKA hints

### CP03 — Extract Malayalam movie candidates `[DONE]` (completed)
- **Last update:** 2026-12-11T07:17:54Z
- **Completed:**
  - Scanned 13,058,755 IMDb title rows -> 47,628 movies (2000-2026, >= 500 votes)
  - Captured IMDb AKA signals: 240 with Malayalam script/AKA lang, 38,085 with region=IN (kept only as candidate signals, not proof)
- **Artifacts:**
  - `C:\Users\aayus\.gemini\antigravity\scratch\FakeFrame_imdb_work\stage\imdb_candidates.json`
  - `C:\Users\aayus\.gemini\antigravity\scratch\FakeFrame_imdb_work\stage\imdb_extract_summary.json`
- **Validation:**
  - Extracted 47,628 candidate pool with directors, top-5 cast, character names, ratings, votes, runtime
- **Next action:** Run CP04 Wikidata original-language verification and theme/character/actor enrichment

### CP04 — Verify languages and enrich metadata `[DONE]` (completed)
- **Last update:** 2026-12-11T07:48:19Z
- **Completed:**
  - Verified original spoken language via Wikidata P364: 671 confirmed Malayalam originals
  - Separated 29 uncertain candidates into uncertain_malayalam_report.json (never promoted from translated AKA titles)
  - Excluded 98 dubbed/non-Malayalam films that carried a Malayalam AKA/mlwiki link
- **Artifacts:**
  - `C:\Users\aayus\.gemini\antigravity\scratch\FakeFrame_imdb_work\stage\classified_records.json`
  - `C:\Users\aayus\.gemini\antigravity\scratch\FakeFrame_imdb_work\stage\uncertain_malayalam_report.json`
- **Validation:**
  - Confirmed=671, Uncertain=29, Dubbed/Non-ML-Excluded=98
- **Next action:** Run CP05 clean, validate, spoiler-filter clues, and deduplicate records

### CP05 — Clean, validate, and deduplicate records `[DONE]` (completed)
- **Last update:** 2026-12-11T07:48:37Z
- **Completed:**
  - Cleaned and deduplicated confirmed Malayalam movies -> 671 playable records
  - Removed 0 duplicates and skipped 0 records lacking safe eligible clues
- **Artifacts:**
  - `C:\Users\aayus\.gemini\antigravity\scratch\FakeFrame_imdb_work\stage\clean_malayalam_records.json`
- **Validation:**
  - Playable count = 671 (with characters disabled: 671)
  - Zero genre/synopsis clues and zero title-spoiler clues verified
- **Next action:** Run CP06 to build, index, VACUUM, and integrity-check app/src/main/assets/movies.db

### CP06 — Generate and optimize SQLite database `[DONE]` (completed)
- **Last update:** 2026-12-11T07:48:40Z
- **Completed:**
  - Generated indexed, VACUUMed SQLite asset at app/src/main/assets/movies.db (671 rows)
  - Indexes created: idx_movies_filter, idx_movies_title_year, idx_movies_votes
- **Artifacts:**
  - `app/src/main/assets/movies.db`
- **Validation:**
  - PRAGMA integrity_check = ok; row count = 671; SQLite size = 634,880 bytes (620.0 KB); sha256=c5c2d61dbdec9cfd...
- **Next action:** Execute CP07 to integrate async indexed SqliteBundledMovieStore into MovieRepository and GameState

### CP07 — Integrate database into the Android app `[PENDING]` (pending)

### CP08 — Verify gameplay and clue-generation compatibility `[PENDING]` (pending)

### CP09 — Compile APK and resolve build errors `[PENDING]` (pending)

### CP10 — Perform regression and performance testing `[PENDING]` (pending)

### CP11 — Generate final APK and completion report `[PENDING]` (pending)

## Metrics

- **raw_imdb_bytes:** `1961897058`
- **raw_imdb_mb:** `1961.9`
- **imdb_2000_2026_ge500_count:** `47628`
- **imdb_aka_ml_hint_count:** `240`
- **imdb_in_region_count:** `38085`
- **confirmed_malayalam_candidates:** `671`
- **uncertain_language_count:** `29`
- **excluded_non_ml_aka_count:** `98`
- **playable_malayalam_count:** `671`
- **playable_no_char_count:** `671`
- **duplicate_skipped_count:** `0`
- **zero_clue_skipped_count:** `0`
- **sqlite_bytes:** `634880`
- **sqlite_kb:** `620.0`
- **sqlite_sha256:** `c5c2d61dbdec9cfd398746b9393bb55eec79b5d00458088bf9a06888ee102ff0`
