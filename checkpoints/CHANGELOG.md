# Fake Frame — Database Upgrade Changelog & Decisions

- **2026-12-11T07:07:07Z** [CP00]: CP00 initialized checkpoints/ system, source backup archive, and initial local Git baseline commit
  - `.gitignore`
  - `tools/build_malayalam_movies_2000_2026.py`
  - `tools/checkpoint_manager.py`
- **2026-12-11T07:08:05Z** [CP01]: CP01 verified toolchain, disk space, and IMDb/Wikidata endpoints
- **2026-12-11T07:15:43Z** [CP02]: CP02 downloaded and verified 6 IMDb raw datasets (1961.90 MB) outside Android module and Git
- **2026-12-11T07:17:54Z** [CP03]: CP03 extracted 47,628 IMDb movie records (2000-2026, >= 500 votes) and AKA candidate signals
- **2026-12-11T07:48:19Z** [CP04]: CP04 classified 671 confirmed Malayalam films, separated 29 uncertain candidates, excluded 98 non-Malayalam dubbed films
- **2026-12-11T07:48:37Z** [CP05]: CP05 validated and deduplicated 671 playable Malayalam records (0 duplicates, 0 zero-clue skipped)
- **2026-12-11T07:48:40Z** [CP06]: CP06 generated and VACUUMed app/src/main/assets/movies.db (671 Malayalam films, 620.0 KB)
  - `app/src/main/assets/movies.db`
