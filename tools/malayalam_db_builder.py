#!/usr/bin/env python3
"""Resumable, checkpointed IMDb + Wikidata offline Malayalam movie SQLite builder for Fake Frame."""
from __future__ import annotations

import argparse
import gzip
import hashlib
import json
import os
import re
import sqlite3
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path
from typing import Any

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(line_buffering=True)

SCRIPT_DIR = Path(__file__).resolve().parent
PROJECT_ROOT = SCRIPT_DIR.parent
sys.path.insert(0, str(SCRIPT_DIR))
import checkpoint_manager as cm  # noqa: E402

IMDB_BASE = "https://datasets.imdbws.com/"
IMDB_FILES = [
    "title.ratings.tsv.gz",
    "title.basics.tsv.gz",
    "title.crew.tsv.gz",
    "title.akas.tsv.gz",
    "name.basics.tsv.gz",
    "title.principals.tsv.gz",
]

WIKIDATA_SPARQL_URL = "https://query.wikidata.org/sparql"
WIKIDATA_API_URL = "https://www.wikidata.org/w/api.php"
MALAYALAM_QID = "Q36236"
INDIA_QID = "Q668"
USER_AGENT = "FakeFrameDataBuilder/2.0 (offline Android party game; non-commercial)"

KNOWN_LANG_QIDS = {
    "Q1860": "en",
    "Q36236": "ml",
    "Q5885": "ta",
    "Q1568": "hi",
    "Q8097": "te",
    "Q33673": "kn",
    "Q9176": "ko",
    "Q5287": "ja",
    "Q150": "fr",
    "Q1321": "es",
    "Q188": "de",
    "Q652": "it",
    "Q9199": "vi",
    "Q7850": "zh",
    "Q33875": "mr",
    "Q9610": "bn",
    "Q58635": "pa",
    "Q1617": "ur",
}

META_CHAR_STOPWORDS = {
    "self",
    "himself",
    "herself",
    "themselves",
    "narrator",
    "cameo",
    "various",
    "guest",
    "voice",
    "uncredited",
    "archive footage",
    "unknown",
}

MALAYALAM_UNICODE_RE = re.compile(r"[\u0D00-\u0D7F]")
QID_RE = re.compile(r"^Q\d+$")
WORD_RE = re.compile(r"[^\w]+", re.UNICODE)


def work_dirs(work_root: Path) -> tuple[Path, Path, Path]:
    raw = work_root / "raw"
    stage = work_root / "stage"
    wd = work_root / "wikidata_cache"
    raw.mkdir(parents=True, exist_ok=True)
    stage.mkdir(parents=True, exist_ok=True)
    wd.mkdir(parents=True, exist_ok=True)
    return raw, stage, wd


def validate_gzip(path: Path) -> bool:
    """Stream through gzip member to ensure it is not truncated/corrupt."""
    try:
        with gzip.open(path, "rb") as gz:
            while gz.read(1024 * 1024):
                pass
        return True
    except Exception:
        return False


def download_resumable(
    filename: str,
    raw_dir: Path,
    project_root: Path,
) -> dict[str, Any]:
    """Download one IMDb .tsv.gz cleanly using HTTP Range resume when partial file exists."""
    url = IMDB_BASE + filename
    dest = raw_dir / filename
    part = raw_dir / f"{filename}.part"
    meta_path = raw_dir / f"{filename}.meta.json"

    req_head = urllib.request.Request(url, method="HEAD", headers={"User-Agent": USER_AGENT})
    expected_len = 0
    accept_ranges = ""
    with urllib.request.urlopen(req_head, timeout=30) as resp:
        expected_len = int(resp.headers.get("Content-Length") or 0)
        accept_ranges = (resp.headers.get("Accept-Ranges") or "").lower()

    if dest.exists() and meta_path.exists():
        meta = json.loads(meta_path.read_text(encoding="utf-8"))
        if dest.stat().st_size == expected_len and meta.get("verified_len") == expected_len:
            print(f"  [skip] {filename} already verified ({expected_len:,} bytes)")
            return meta

    # Verify already-complete .part or clean download if destination existed unverified
    if dest.exists() and dest.stat().st_size == expected_len and expected_len > 0:
        print(f"  [verify] checking existing {filename} ({expected_len:,} bytes)...")
        if validate_gzip(dest):
            meta = {"file": filename, "verified_len": expected_len, "verified_at": cm.utc_now()}
            cm.atomic_write_text(meta_path, json.dumps(meta, indent=2) + "\n")
            return meta
        print(f"  [warn] existing {filename} failed gzip verification; re-downloading")
        dest.unlink(missing_ok=True)

    attempts = 0
    while attempts < 5:
        attempts += 1
        existing = part.stat().st_size if part.exists() else 0
        if expected_len > 0 and existing == expected_len:
            break
        if expected_len > 0 and existing > expected_len:
            part.unlink(missing_ok=True)
            existing = 0

        headers = {"User-Agent": USER_AGENT}
        append_mode = False
        if existing > 0 and "bytes" in accept_ranges:
            headers["Range"] = f"bytes={existing}-"
            append_mode = True
            print(f"  [resume] {filename} from byte {existing:,} / {expected_len:,}")
        else:
            print(f"  [download] {filename} ({expected_len:,} bytes)")

        req = urllib.request.Request(url, headers=headers)
        try:
            with urllib.request.urlopen(req, timeout=120) as r:
                status = getattr(r, "status", 200)
                if append_mode and status != 206:
                    append_mode = False
                    existing = 0
                mode = "ab" if append_mode else "wb"
                done = existing
                last_log_mb = done // (25 * 1024 * 1024)
                with open(part, mode) as out:
                    while True:
                        chunk = r.read(1024 * 1024)
                        if not chunk:
                            break
                        out.write(chunk)
                        done += len(chunk)
                        mb_bucket = done // (25 * 1024 * 1024)
                        if mb_bucket != last_log_mb:
                            last_log_mb = mb_bucket
                            pct = (done * 100 // expected_len) if expected_len else 0
                            print(f"    {filename}: {done / 1e6:.1f} MB ({pct}%)")
            break
        except urllib.error.HTTPError as e:
            if e.code == 416 and expected_len > 0 and part.exists() and part.stat().st_size == expected_len:
                break
            cm.record_error(project_root, "CP02", f"HTTP {e.code} downloading {filename}", f"Retry attempt {attempts}/5")
            if attempts >= 5:
                raise
            time.sleep(2 * attempts)
        except Exception as e:
            cm.record_error(project_root, "CP02", f"Network error downloading {filename}: {e}", f"Retry with HTTP Range resume ({attempts}/5)")
            if attempts >= 5:
                raise
            time.sleep(2 * attempts)

    if expected_len > 0 and part.stat().st_size != expected_len:
        raise IOError(f"Incomplete download for {filename}: got {part.stat().st_size}, expected {expected_len}")

    print(f"  [verify] gzip integrity for {filename}...")
    if not validate_gzip(part):
        part.unlink(missing_ok=True)
        raise IOError(f"Gzip verification failed for {filename}; partial removed.")

    os.replace(part, dest)
    meta = {"file": filename, "verified_len": expected_len or dest.stat().st_size, "verified_at": cm.utc_now()}
    cm.atomic_write_text(meta_path, json.dumps(meta, indent=2) + "\n")
    print(f"  [done] {filename} ({meta['verified_len']:,} bytes)")
    return meta


def stage_download(raw_dir: Path, project_root: Path) -> dict[str, Any]:
    cm.update_cp(project_root, "CP02", status="in progress", next_action="Download and gzip-verify IMDb TSV files")
    metas: dict[str, Any] = {}
    verified_files: list[str] = []
    for fn in IMDB_FILES:
        meta = download_resumable(fn, raw_dir, project_root)
        metas[fn] = meta
        verified_files.append(f"{fn} ({meta['verified_len']:,} bytes)")
        cm.update_cp(
            project_root,
            "CP02",
            status="in progress",
            completed_work=[f"Verified {x}" for x in verified_files],
            remaining_work=[f"Pending {x}" for x in IMDB_FILES if x not in metas],
            next_action="Continue downloading remaining IMDb TSV files",
        )
    total_raw_bytes = sum(m["verified_len"] for m in metas.values())
    cm.update_cp(
        project_root,
        "CP02",
        status="completed",
        completed_work=[f"Downloaded and gzip-verified all {len(IMDB_FILES)} IMDb TSV files"] + verified_files,
        remaining_work=[],
        artifacts=[str(raw_dir)],
        validation=[f"All {len(IMDB_FILES)} .tsv.gz files matched Content-Length and passed streaming gzip decompression; total raw size = {total_raw_bytes:,} bytes ({total_raw_bytes / 1e6:.2f} MB)"],
        metrics_update={"raw_imdb_bytes": total_raw_bytes, "raw_imdb_mb": round(total_raw_bytes / 1e6, 2)},
        next_action="Run CP03 extraction of 2000-2026 >=500-vote IMDb movie candidates + Malayalam AKA hints",
        changelog_summary=f"CP02 downloaded and verified {len(IMDB_FILES)} IMDb raw datasets ({total_raw_bytes / 1e6:.2f} MB) outside Android module and Git",
    )
    return metas


def stage_extract(
    raw_dir: Path,
    stage_dir: Path,
    project_root: Path,
    from_year: int = 2000,
    to_year: int = 2026,
    min_votes: int = 500,
    max_cast: int = 5,
) -> Path:
    """CP03: Extract 2000-2026 movies with >=500 votes plus Malayalam AKA hints."""
    out_path = stage_dir / "imdb_candidates.json"
    summary_path = stage_dir / "imdb_extract_summary.json"
    if out_path.exists() and summary_path.exists():
        print(f"  [skip] CP03 candidate extract already exists: {out_path}")
        return out_path

    cm.update_cp(project_root, "CP03", status="in progress", next_action="Scan IMDb TSVs for 2000-2026 movies with >= 500 votes")

    # 1. Read ratings first to restrict basics strictly to >= min_votes
    print("  1/6 Reading title.ratings.tsv.gz ...")
    ratings: dict[str, tuple[float, int]] = {}
    with gzip.open(raw_dir / "title.ratings.tsv.gz", "rt", encoding="utf-8", errors="replace") as f:
        header = f.readline().rstrip("\n").split("\t")
        idx_t = header.index("tconst")
        idx_r = header.index("averageRating")
        idx_v = header.index("numVotes")
        for line in f:
            parts = line.rstrip("\n").split("\t")
            if len(parts) <= idx_v:
                continue
            v_str = parts[idx_v]
            if v_str.isdigit():
                v = int(v_str)
                if v >= min_votes:
                    r_val = float(parts[idx_r]) if parts[idx_r] != "\\N" else 0.0
                    ratings[parts[idx_t]] = (r_val, v)
    print(f"      {len(ratings):,} titles globally with >= {min_votes} votes")

    # 2. Read title.basics filtered by ratings, titleType == movie, non-adult, year range
    print("  2/6 Reading title.basics.tsv.gz ...")
    movies: dict[str, dict[str, Any]] = {}
    total_basics_rows = 0
    with gzip.open(raw_dir / "title.basics.tsv.gz", "rt", encoding="utf-8", errors="replace") as f:
        header = f.readline().rstrip("\n").split("\t")
        idx_t = header.index("tconst")
        idx_type = header.index("titleType")
        idx_title = header.index("primaryTitle")
        idx_orig = header.index("originalTitle")
        idx_adult = header.index("isAdult")
        idx_year = header.index("startYear")
        idx_rt = header.index("runtimeMinutes")
        idx_genres = header.index("genres")
        for line in f:
            total_basics_rows += 1
            parts = line.rstrip("\n").split("\t")
            if len(parts) <= idx_genres:
                continue
            tconst = parts[idx_t]
            rv = ratings.get(tconst)
            if rv is None:
                continue
            if parts[idx_type] != "movie":
                continue
            if parts[idx_adult] == "1":
                continue
            y_str = parts[idx_year]
            if not y_str.isdigit():
                continue
            y = int(y_str)
            if not (from_year <= y <= to_year):
                continue
            rt_str = parts[idx_rt]
            genres_str = parts[idx_genres]
            title = parts[idx_title] if parts[idx_title] != "\\N" else ""
            orig = parts[idx_orig] if parts[idx_orig] != "\\N" else ""
            if not title:
                title = orig
            if not title:
                continue
            movies[tconst] = {
                "imdb_id": tconst,
                "title": title,
                "original_title": orig,
                "year": y,
                "genres": [] if genres_str == "\\N" else [g for g in genres_str.split(",") if g],
                "runtime_min": int(rt_str) if rt_str.isdigit() else None,
                "rating": rv[0],
                "votes": rv[1],
                "directors": [],
                "cast": [],
                "aka_ml_hint": bool(MALAYALAM_UNICODE_RE.search(title) or MALAYALAM_UNICODE_RE.search(orig)),
                "aka_in_region": False,
                "aka_ml_lang": False,
            }
    print(f"      {len(movies):,} non-adult IMDb movies in {from_year}-{to_year} with >= {min_votes} votes")

    # 3. Scan title.akas for Malayalam/Indian signals ONLY as candidate hints (never proof of original language!)
    print("  3/6 Scanning title.akas.tsv.gz for Malayalam/Indian candidate signals ...")
    with gzip.open(raw_dir / "title.akas.tsv.gz", "rt", encoding="utf-8", errors="replace") as f:
        header = f.readline().rstrip("\n").split("\t")
        idx_t = header.index("titleId")
        idx_title = header.index("title")
        idx_reg = header.index("region")
        idx_lang = header.index("language")
        for line in f:
            parts = line.rstrip("\n").split("\t")
            if len(parts) <= idx_lang:
                continue
            m = movies.get(parts[idx_t])
            if m is None:
                continue
            if parts[idx_lang] == "ml":
                m["aka_ml_lang"] = True
                m["aka_ml_hint"] = True
            if parts[idx_reg] == "IN":
                m["aka_in_region"] = True
            if parts[idx_title] != "\\N" and MALAYALAM_UNICODE_RE.search(parts[idx_title]):
                m["aka_ml_hint"] = True

    ml_hint_count = sum(1 for m in movies.values() if m["aka_ml_hint"])
    in_region_count = sum(1 for m in movies.values() if m["aka_in_region"])
    print(f"      IMDb AKA hints: {ml_hint_count:,} with Malayalam script/AKA lang, {in_region_count:,} with region=IN")

    # 4. Read crew (directors)
    print("  4/6 Reading title.crew.tsv.gz ...")
    need_names: set[str] = set()
    dir_map: dict[str, list[str]] = {}
    with gzip.open(raw_dir / "title.crew.tsv.gz", "rt", encoding="utf-8", errors="replace") as f:
        header = f.readline().rstrip("\n").split("\t")
        idx_t = header.index("tconst")
        idx_d = header.index("directors")
        for line in f:
            parts = line.rstrip("\n").split("\t")
            if len(parts) <= idx_d:
                continue
            tconst = parts[idx_t]
            if tconst in movies and parts[idx_d] != "\\N":
                ids = [x for x in parts[idx_d].split(",") if x]
                dir_map[tconst] = ids
                need_names.update(ids)

    # 5. Read principals (top billed actor/actress/self)
    print("  5/6 Reading title.principals.tsv.gz ...")
    cast_raw: dict[str, list[tuple[int, str, list[str]]]] = {}
    with gzip.open(raw_dir / "title.principals.tsv.gz", "rt", encoding="utf-8", errors="replace") as f:
        header = f.readline().rstrip("\n").split("\t")
        idx_t = header.index("tconst")
        idx_ord = header.index("ordering")
        idx_nc = header.index("nconst")
        idx_cat = header.index("category")
        idx_ch = header.index("characters")
        for line in f:
            parts = line.rstrip("\n").split("\t")
            if len(parts) <= idx_ch:
                continue
            tconst = parts[idx_t]
            if tconst not in movies:
                continue
            cat = parts[idx_cat]
            if cat not in ("actor", "actress", "self"):
                continue
            order = int(parts[idx_ord]) if parts[idx_ord].isdigit() else 999
            raw_chars = parts[idx_ch]
            chars: list[str] = []
            if raw_chars and raw_chars != "\\N":
                try:
                    parsed = json.loads(raw_chars)
                    if isinstance(parsed, list):
                        chars = [str(x).strip() for x in parsed if str(x).strip()]
                except ValueError:
                    chars = [raw_chars.strip()]
            cast_raw.setdefault(tconst, []).append((order, parts[idx_nc], chars))

    for tconst, lst in cast_raw.items():
        lst.sort(key=lambda x: x[0])
        trimmed = lst[:max_cast]
        cast_raw[tconst] = trimmed
        for _, nc, _ in trimmed:
            need_names.add(nc)

    # 6. Resolve names
    print(f"  6/6 Resolving {len(need_names):,} IMDb person names from name.basics.tsv.gz ...")
    names: dict[str, str] = {}
    with gzip.open(raw_dir / "name.basics.tsv.gz", "rt", encoding="utf-8", errors="replace") as f:
        header = f.readline().rstrip("\n").split("\t")
        idx_nc = header.index("nconst")
        idx_nm = header.index("primaryName")
        for line in f:
            parts = line.rstrip("\n").split("\t")
            if len(parts) <= idx_nm:
                continue
            nc = parts[idx_nc]
            if nc in need_names and parts[idx_nm] != "\\N":
                names[nc] = parts[idx_nm]

    for tconst, m in movies.items():
        m["directors"] = [names[n] for n in dir_map.get(tconst, []) if n in names]
        m["cast"] = [
            {"name": names[n], "characters": chars}
            for _, n, chars in cast_raw.get(tconst, [])
            if n in names
        ]

    payload = {
        "generated_at": cm.utc_now(),
        "from_year": from_year,
        "to_year": to_year,
        "min_votes": min_votes,
        "global_movies_in_window": len(movies),
        "aka_ml_hint_count": ml_hint_count,
        "aka_in_region_count": in_region_count,
        "movies": movies,
    }
    tmp_out = out_path.with_suffix(".json.tmp")
    with open(tmp_out, "w", encoding="utf-8") as f:
        json.dump(payload, f, ensure_ascii=False)
    os.replace(tmp_out, out_path)

    summary = {
        "global_movies_in_window": len(movies),
        "aka_ml_hint_count": ml_hint_count,
        "aka_in_region_count": in_region_count,
        "total_basics_rows_scanned": total_basics_rows,
    }
    cm.atomic_write_text(summary_path, json.dumps(summary, indent=2) + "\n")
    cm.update_cp(
        project_root,
        "CP03",
        status="completed",
        completed_work=[
            f"Scanned {total_basics_rows:,} IMDb title rows -> {len(movies):,} movies ({from_year}-{to_year}, >= {min_votes} votes)",
            f"Captured IMDb AKA signals: {ml_hint_count:,} with Malayalam script/AKA lang, {in_region_count:,} with region=IN (kept only as candidate signals, not proof)",
        ],
        artifacts=[str(out_path), str(summary_path)],
        validation=[f"Extracted {len(movies):,} candidate pool with directors, top-{max_cast} cast, character names, ratings, votes, runtime"],
        metrics_update={"imdb_2000_2026_ge500_count": len(movies), "imdb_aka_ml_hint_count": ml_hint_count, "imdb_in_region_count": in_region_count},
        next_action="Run CP04 Wikidata original-language verification and theme/character/actor enrichment",
        changelog_summary=f"CP03 extracted {len(movies):,} IMDb movie records (2000-2026, >= {min_votes} votes) and AKA candidate signals",
    )
    return out_path


def http_get_json(url: str, accept: str = "application/json", timeout: int = 60) -> dict[str, Any]:
    for attempt in range(5):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT, "Accept": accept})
            with urllib.request.urlopen(req, timeout=timeout) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except urllib.error.HTTPError as e:
            if e.code in (429, 502, 503, 504) and attempt < 4:
                if e.code == 429:
                    ra = e.headers.get("Retry-After")
                    wait_s = int(ra) + 2 if (ra and ra.isdigit()) else 64
                    print(f"    [rate-limit HTTP 429] Waiting {wait_s}s before retry...")
                    time.sleep(wait_s)
                else:
                    time.sleep(2 * (attempt + 1))
                continue
            raise
        except Exception:
            if attempt < 4:
                time.sleep(2 * (attempt + 1))
                continue
            raise
    raise RuntimeError(f"Unreachable failure for {url}")


def sparql_query(query: str) -> list[dict[str, Any]]:
    url = WIKIDATA_SPARQL_URL + "?query=" + urllib.parse.quote(query) + "&format=json"
    data = http_get_json(url, accept="application/sparql-results+json", timeout=90)
    return data.get("results", {}).get("bindings", [])


def extract_qid(uri: str) -> str:
    q = uri.rsplit("/", 1)[-1]
    return q if QID_RE.match(q) else ""


def pick_label(entity: dict[str, Any] | None) -> str:
    if not entity:
        return ""
    labels = entity.get("labels", {})
    for lang in ("en", "en-us", "en-gb", "mul"):
        val = (labels.get(lang) or {}).get("value", "").strip()
        if val:
            return val
    return ""


def extract_claim_qids(claims: dict[str, Any], prop: str, limit: int = 10) -> list[tuple[str, str]]:
    """Return list of (qid, rank) preserving non-deprecated statements."""
    out: list[tuple[str, str]] = []
    for st in claims.get(prop, [])[:limit]:
        rank = st.get("rank", "normal")
        if rank == "deprecated":
            continue
        qid = (
            st.get("mainsnak", {})
            .get("datavalue", {})
            .get("value", {})
            .get("id", "")
        )
        if QID_RE.match(qid):
            out.append((qid, rank))
    return out


def fetch_entities_batched(qids: list[str], cache_file: Path, props: str, batch_size: int = 45) -> dict[str, Any]:
    cache: dict[str, Any] = {}
    if cache_file.exists():
        cache = json.loads(cache_file.read_text(encoding="utf-8"))

    missing = [q for q in dict.fromkeys(qids) if QID_RE.match(q) and q not in cache]
    if missing:
        print(f"    Fetching {len(missing):,} Wikidata entities (already cached: {len(cache):,})...")
    for idx in range(0, len(missing), batch_size):
        batch = missing[idx : idx + batch_size]
        url = (
            f"{WIKIDATA_API_URL}?action=wbgetentities&ids="
            + urllib.parse.quote("|".join(batch))
            + f"&props={props}&languages=en|en-us|en-gb|mul&languagefallback=1&format=json"
        )
        data = http_get_json(url, timeout=45)
        entities = data.get("entities", {})
        for q in batch:
            if q in entities:
                cache[q] = entities[q]
            else:
                cache[q] = {}
        if (idx // batch_size + 1) % 10 == 0 or idx + batch_size >= len(missing):
            tmp = cache_file.with_suffix(".json.tmp")
            with open(tmp, "w", encoding="utf-8") as f:
                json.dump(cache, f, ensure_ascii=False)
            os.replace(tmp, cache_file)
            print(f"      saved {min(idx + batch_size, len(missing)):,} / {len(missing):,} new entities")
        time.sleep(0.12)
    return cache


def stage_verify_and_enrich(stage_dir: Path, wd_dir: Path, project_root: Path) -> Path:
    """CP04: Verify original spoken language via Wikidata & enrich themes/characters/actors."""
    candidates_path = stage_dir / "imdb_candidates.json"
    classified_path = stage_dir / "classified_records.json"
    if classified_path.exists():
        print(f"  [skip] CP04 already completed: {classified_path}")
        return classified_path

    cm.update_cp(project_root, "CP04", status="in progress", next_action="Query Wikidata original language (P364) and enrich candidate films")
    candidates_data = json.loads(candidates_path.read_text(encoding="utf-8"))
    imdb_movies: dict[str, dict[str, Any]] = candidates_data["movies"]

    ml_cache_path = wd_dir / "sparql_ml.json"
    if ml_cache_path.exists():
        ml_by_imdb = json.loads(ml_cache_path.read_text(encoding="utf-8"))
        print(f"  [reuse] Loaded cached P364=Q36236 SPARQL index ({len(ml_by_imdb):,} IMDb IDs)")
    else:
        print("  1/4 Querying Wikidata SPARQL for P364=Q36236 (Malayalam) + P345 (IMDb)...")
        ml_rows = sparql_query(
            """
            SELECT ?item ?imdb WHERE {
              ?item wdt:P364 wd:Q36236 .
              ?item wdt:P345 ?imdb .
            }
            """
        )
        ml_by_imdb = {}
        for row in ml_rows:
            imdb_id = row["imdb"]["value"].strip()
            qid = extract_qid(row["item"]["value"])
            if imdb_id and qid:
                ml_by_imdb.setdefault(imdb_id, []).append(qid)
        cm.atomic_write_text(ml_cache_path, json.dumps(ml_by_imdb, ensure_ascii=False))
        print(f"      Found {len(ml_by_imdb):,} IMDb IDs linked to Wikidata P364=Q36236")

    mlwiki_cache_path = wd_dir / "enwiki_ml_candidates.json"
    if mlwiki_cache_path.exists():
        mlwiki_info = json.loads(mlwiki_cache_path.read_text(encoding="utf-8"))
        print(f"  [reuse] Loaded cached Wikipedia Malayalam film category index ({len(mlwiki_info):,} entries)")
    else:
        print("  2/4 Querying English Wikipedia Malayalam film categories via Action API (fast, bypasses WDQS outage)...")
        cat_qids: list[str] = []
        for cat in (
            "Category:2000s_Malayalam-language_films",
            "Category:2010s_Malayalam-language_films",
            "Category:2020s_Malayalam-language_films",
        ):
            cmcontinue = ""
            while True:
                url = (
                    "https://en.wikipedia.org/w/api.php?action=query&generator=categorymembers"
                    f"&gcmtitle={urllib.parse.quote(cat)}&gcmlimit=500&gcmnamespace=0&prop=pageprops&ppprop=wikibase_item&format=json"
                    + (f"&gcmcontinue={urllib.parse.quote(cmcontinue)}" if cmcontinue else "")
                )
                res = http_get_json(url, timeout=30)
                pages = (res.get("query") or {}).get("pages") or {}
                for page in pages.values():
                    qid = (page.get("pageprops") or {}).get("wikibase_item", "")
                    if QID_RE.match(qid):
                        cat_qids.append(qid)
                cmcontinue = (res.get("continue") or {}).get("gcmcontinue", "")
                if not cmcontinue:
                    break
        cat_qids = list(dict.fromkeys(cat_qids))
        print(f"      Found {len(cat_qids):,} Wikidata items in 2000s-2020s Malayalam Wikipedia film categories")
        cat_entities = fetch_entities_batched(cat_qids, wd_dir / "cat_film_entities.json", props="claims")
        mlwiki_info = {}
        for qid in cat_qids:
            claims = (cat_entities.get(qid) or {}).get("claims", {})
            imdb_claims = claims.get("P345") or []
            if not imdb_claims:
                continue
            imdb_id = (
                imdb_claims[0].get("mainsnak", {}).get("datavalue", {}).get("value", "")
            )
            if not isinstance(imdb_id, str) or not imdb_id.startswith("tt"):
                continue
            lang_qids = [cq for cq, _ in extract_claim_qids(claims, "P364", limit=6)]
            entry = mlwiki_info.setdefault(imdb_id, {"qids": [], "langs": []})
            if qid not in entry["qids"]:
                entry["qids"].append(qid)
            for lq in lang_qids:
                if lq not in entry["langs"]:
                    entry["langs"].append(lq)
        cm.atomic_write_text(mlwiki_cache_path, json.dumps(mlwiki_info, ensure_ascii=False))
        print(f"      Mapped {len(mlwiki_info):,} category entries to IMDb IDs")

    # Resolve any IMDb AKA Malayalam hints (e.g., Malayalam translated/dubbed titles) via Action API
    aka_cache_path = wd_dir / "aka_lookup.json"
    aka_lookup: dict[str, list[str]] = json.loads(aka_cache_path.read_text(encoding="utf-8")) if aka_cache_path.exists() else {}
    aka_to_check = [
        imdb_id
        for imdb_id, m in imdb_movies.items()
        if m["aka_ml_hint"] and imdb_id not in ml_by_imdb and imdb_id not in mlwiki_info and imdb_id not in aka_lookup
    ]
    if aka_to_check:
        print(f"      Checking {len(aka_to_check)} IMDb Malayalam-AKA candidates via Wikidata Action API...")
        for i, imdb_id in enumerate(aka_to_check):
            sr_url = (
                f"{WIKIDATA_API_URL}?action=query&list=search&srsearch="
                + urllib.parse.quote(f"haswbstatement:P345={imdb_id}")
                + "&srlimit=3&format=json"
            )
            hits = http_get_json(sr_url, timeout=30).get("query", {}).get("search", [])
            aka_lookup[imdb_id] = [h["title"] for h in hits if QID_RE.match(h.get("title", ""))]
            if (i + 1) % 25 == 0 or i + 1 == len(aka_to_check):
                cm.atomic_write_text(aka_cache_path, json.dumps(aka_lookup, ensure_ascii=False))
                print(f"        resolved AKA hint {i + 1}/{len(aka_to_check)}")
            time.sleep(0.05)

    # Collect QIDs needing full Wikidata claim verification & enrichment
    target_film_qids: list[str] = []
    for imdb_id in imdb_movies:
        for q in ml_by_imdb.get(imdb_id, []):
            target_film_qids.append(q)
        for q in mlwiki_info.get(imdb_id, {}).get("qids", []):
            target_film_qids.append(q)
        for q in aka_lookup.get(imdb_id, []):
            target_film_qids.append(q)

    print("  3/4 Fetching full Wikidata entity claims for candidate films...")
    film_entities = fetch_entities_batched(
        target_film_qids,
        wd_dir / "film_entities.json",
        props="labels|claims",
    )

    # Resolve all theme (P921), character (P674), actor (P161), genre (P136) labels from film_entities
    label_qids: list[str] = []
    for q in target_film_qids:
        ent = film_entities.get(q)
        if not ent:
            continue
        claims = ent.get("claims", {})
        for prop, lim in (("P921", 8), ("P674", 6), ("P161", 6), ("P136", 5)):
            for cq, _ in extract_claim_qids(claims, prop, limit=lim):
                label_qids.append(cq)

    print("  4/4 Resolving Wikidata label entities (themes, characters, actors, genres)...")
    label_entities = fetch_entities_batched(
        label_qids,
        wd_dir / "label_entities.json",
        props="labels",
    )
    resolved_labels = {q: pick_label(ent) for q, ent in label_entities.items() if pick_label(ent)}

    # Classify every candidate cleanly
    confirmed: list[dict[str, Any]] = []
    uncertain: list[dict[str, Any]] = []
    excluded_non_ml: list[dict[str, Any]] = []
    excluded_global_other = 0

    for imdb_id, m in imdb_movies.items():
        qids_ml = ml_by_imdb.get(imdb_id, [])
        qids_mlwiki = mlwiki_info.get(imdb_id, {}).get("qids", [])
        langs_mlwiki = mlwiki_info.get(imdb_id, {}).get("langs", [])
        qids_aka = aka_lookup.get(imdb_id, [])
        all_qids = list(dict.fromkeys(qids_ml + qids_mlwiki + qids_aka))

        if qids_ml:
            # Inspect exact P364 statements across matched QIDs
            chosen_qid = qids_ml[0]
            ent = film_entities.get(chosen_qid, {})
            claims = ent.get("claims", {})
            p364 = extract_claim_qids(claims, "P364", limit=6)
            preferred = [q for q, r in p364 if r == "preferred"]
            effective_langs = preferred if preferred else [q for q, _ in p364]

            if not effective_langs:
                effective_langs = [MALAYALAM_QID]

            # Primary is Malayalam if Q36236 is the first or sole effective language;
            # otherwise bilingual/secondary Malayalam -> keep separate in uncertain!
            is_primary_ml = (
                len(effective_langs) == 1 and effective_langs[0] == MALAYALAM_QID
            ) or (effective_langs[0] == MALAYALAM_QID)

            themes = [resolved_labels[q] for q, _ in extract_claim_qids(claims, "P921", 8) if q in resolved_labels]
            wd_chars = [resolved_labels[q] for q, _ in extract_claim_qids(claims, "P674", 6) if q in resolved_labels]
            wd_actors = [resolved_labels[q] for q, _ in extract_claim_qids(claims, "P161", 6) if q in resolved_labels]
            wd_genres = [resolved_labels[q] for q, _ in extract_claim_qids(claims, "P136", 5) if q in resolved_labels]

            enriched = dict(m)
            enriched["wikidata_qid"] = chosen_qid
            enriched["wikidata_langs"] = effective_langs
            enriched["themes"] = list(dict.fromkeys(themes))
            enriched["wd_characters"] = list(dict.fromkeys(wd_chars))
            enriched["wd_actors"] = list(dict.fromkeys(wd_actors))
            enriched["wd_genres"] = list(dict.fromkeys(wd_genres))
            enriched["original_language_source"] = "wikidata_P364_Q36236"

            if is_primary_ml:
                confirmed.append(enriched)
            else:
                enriched["uncertainty_reason"] = f"Secondary/multi-language P364 on Wikidata: {effective_langs}"
                uncertain.append(enriched)
        else:
            # No P364=Q36236 found! Check whether Wikidata explicitly gives ANOTHER original language
            explicit_other_langs = set(langs_mlwiki)
            for q in all_qids:
                ent = film_entities.get(q)
                if ent:
                    for cq, _ in extract_claim_qids(ent.get("claims", {}), "P364", 6):
                        explicit_other_langs.add(cq)

            has_ml_signal = bool(m["aka_ml_hint"] or qids_mlwiki)
            if MALAYALAM_QID in explicit_other_langs:
                # Found via mlwiki/aka fallback when SPARQL missed it
                rec = dict(m)
                rec["wikidata_qid"] = all_qids[0] if all_qids else None
                rec["uncertainty_reason"] = "Secondary/unindexed Wikidata P364 includes Q36236 alongside other language"
                uncertain.append(rec)
            elif explicit_other_langs:
                if has_ml_signal:
                    rec = dict(m)
                    rec["exclusion_reason"] = f"Malayalam AKA/article only; Wikidata P364 says {sorted(explicit_other_langs)}"
                    excluded_non_ml.append(rec)
                else:
                    excluded_global_other += 1
            elif has_ml_signal:
                rec = dict(m)
                rec["wikidata_qid"] = all_qids[0] if all_qids else None
                rec["uncertainty_reason"] = (
                    "Has Malayalam title/AKA or mlwiki link without Wikidata P364 original language statement"
                )
                uncertain.append(rec)
            else:
                excluded_global_other += 1

    out_payload = {
        "generated_at": cm.utc_now(),
        "counts": {
            "imdb_candidates_window": len(imdb_movies),
            "confirmed_malayalam": len(confirmed),
            "uncertain_malayalam": len(uncertain),
            "excluded_dubbed_or_non_ml_with_aka": len(excluded_non_ml),
            "excluded_other_global_movies": excluded_global_other,
        },
        "confirmed": confirmed,
        "uncertain": uncertain,
        "excluded_non_ml": excluded_non_ml,
    }
    tmp = classified_path.with_suffix(".json.tmp")
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(out_payload, f, ensure_ascii=False)
    os.replace(tmp, classified_path)

    cm.atomic_write_text(
        stage_dir / "uncertain_malayalam_report.json",
        json.dumps(
            [{"imdb_id": u["imdb_id"], "title": u["title"], "year": u["year"], "votes": u["votes"], "reason": u["uncertainty_reason"]} for u in uncertain],
            indent=2,
            ensure_ascii=False,
        ) + "\n",
    )

    cm.update_cp(
        project_root,
        "CP04",
        status="completed",
        completed_work=[
            f"Verified original spoken language via Wikidata P364: {len(confirmed):,} confirmed Malayalam originals",
            f"Separated {len(uncertain):,} uncertain candidates into uncertain_malayalam_report.json (never promoted from translated AKA titles)",
            f"Excluded {len(excluded_non_ml):,} dubbed/non-Malayalam films that carried a Malayalam AKA/mlwiki link",
        ],
        artifacts=[str(classified_path), str(stage_dir / "uncertain_malayalam_report.json")],
        validation=[f"Confirmed={len(confirmed)}, Uncertain={len(uncertain)}, Dubbed/Non-ML-Excluded={len(excluded_non_ml)}"],
        metrics_update={
            "confirmed_malayalam_candidates": len(confirmed),
            "uncertain_language_count": len(uncertain),
            "excluded_non_ml_aka_count": len(excluded_non_ml),
        },
        next_action="Run CP05 clean, validate, spoiler-filter clues, and deduplicate records",
        changelog_summary=f"CP04 classified {len(confirmed)} confirmed Malayalam films, separated {len(uncertain)} uncertain candidates, excluded {len(excluded_non_ml)} non-Malayalam dubbed films",
    )
    return classified_path


def is_safe_clue_text(text: str, title_words: set[str], genres_lower: set[str], is_character: bool = False) -> bool:
    clean = re.sub(r"\s+", " ", text).strip()
    if not (3 <= len(clean) <= 60):
        return False
    if QID_RE.match(clean):
        return False
    low = clean.lower()
    if "spoiler" in low:
        return False
    if low in genres_lower:
        return False
    if is_character and (low in META_CHAR_STOPWORDS or clean.isdigit() or len(clean) < 2):
        return False
    tokens = {w for w in WORD_RE.split(low) if len(w) >= 3}
    if any(w in title_words for w in tokens):
        return False
    return True


def normalize_title(title: str) -> str:
    return re.sub(r"\s+", " ", re.sub(r"[^\w\s]", "", title.lower())).strip()


def stage_clean_dedupe(stage_dir: Path, project_root: Path) -> Path:
    """CP05: Clean, validate, deduplicate records and compute eligible clues."""
    classified_path = stage_dir / "classified_records.json"
    clean_path = stage_dir / "clean_malayalam_records.json"
    if clean_path.exists():
        print(f"  [skip] CP05 already completed: {clean_path}")
        return clean_path

    cm.update_cp(project_root, "CP05", status="in progress", next_action="Clean, deduplicate, and generate safe clues for confirmed Malayalam movies")
    data = json.loads(classified_path.read_text(encoding="utf-8"))
    confirmed = data["confirmed"]

    # Sort descending by IMDb votes so the canonical record wins if duplicates share QID or (title, year)
    confirmed_sorted = sorted(confirmed, key=lambda m: (-int(m.get("votes") or 0), m["imdb_id"]))

    seen_imdb: set[str] = set()
    seen_qid: set[str] = set()
    seen_title_year: set[tuple[str, int]] = set()
    deduped: list[dict[str, Any]] = []
    duplicate_skipped = 0
    zero_clue_skipped = 0

    for m in confirmed_sorted:
        imdb_id = m["imdb_id"].strip()
        qid = (m.get("wikidata_qid") or "").strip()
        year = int(m["year"])
        title = re.sub(r"\s+", " ", m["title"]).strip()
        norm_key = (normalize_title(title), year)

        if imdb_id in seen_imdb or (qid and qid in seen_qid) or norm_key in seen_title_year:
            duplicate_skipped += 1
            continue

        imdb_num = int(imdb_id.removeprefix("tt"))
        app_id = -100_000_000 - imdb_num

        all_genres = []
        for g in (m.get("genres") or []) + (m.get("wd_genres") or []):
            gs = str(g).strip()
            if gs and gs.lower() not in {x.lower() for x in all_genres}:
                all_genres.append(gs)

        genres_lower = {g.lower() for g in all_genres}
        title_words = {w for w in WORD_RE.split(title.lower()) if len(w) >= 3}

        clues: list[str] = []
        seen_clue_lower: set[str] = set()

        def add_clue(prefix: str, val: str, is_char: bool = False) -> None:
            clean_val = re.sub(r"\s+", " ", val).strip()
            if not is_safe_clue_text(clean_val, title_words, genres_lower, is_character=is_char):
                return
            full = f"{prefix}: {clean_val}"
            key = full.lower()
            if key not in seen_clue_lower:
                seen_clue_lower.add(key)
                clues.append(full)

        # 1. Themes (Wikidata P921)
        for th in m.get("themes") or []:
            add_clue("Theme", th)

        # 2. Characters (IMDb principals + Wikidata P674)
        for c in m.get("cast") or []:
            for ch in c.get("characters") or []:
                add_clue("Character", ch, is_char=True)
        for ch in m.get("wd_characters") or []:
            add_clue("Character", ch, is_char=True)

        # 3. Actors (IMDb top billed + Wikidata P161)
        for c in m.get("cast") or []:
            add_clue("Actor", c.get("name", ""))
        for ac in m.get("wd_actors") or []:
            add_clue("Actor", ac)

        clue_count_all = len(clues)
        clue_count_no_char = sum(1 for c in clues if not c.startswith("Character: "))

        if clue_count_all == 0:
            zero_clue_skipped += 1
            continue

        seen_imdb.add(imdb_id)
        if qid:
            seen_qid.add(qid)
        seen_title_year.add(norm_key)

        deduped.append(
            {
                "id": app_id,
                "imdb_id": imdb_id,
                "wikidata_qid": qid or None,
                "title": title,
                "year": year,
                "decade": -1 if year < 1980 else (year // 10) * 10,
                "language": "ml",
                "original_language_source": m.get("original_language_source", "wikidata_P364_Q36236"),
                "genres": all_genres,
                "directors": m.get("directors") or [],
                "cast": m.get("cast") or [],
                "rating": m.get("rating"),
                "votes": int(m.get("votes") or 0),
                "runtime_min": m.get("runtime_min"),
                "clues": clues,
                "clue_count_all": clue_count_all,
                "clue_count_no_char": clue_count_no_char,
            }
        )

    out_payload = {
        "generated_at": cm.utc_now(),
        "counts": {
            "confirmed_input": len(confirmed),
            "duplicate_skipped": duplicate_skipped,
            "zero_clue_skipped": zero_clue_skipped,
            "playable_final": len(deduped),
            "playable_without_characters": sum(1 for r in deduped if r["clue_count_no_char"] >= 1),
            "with_themes": sum(1 for r in deduped if any(c.startswith("Theme: ") for c in r["clues"])),
            "with_characters": sum(1 for r in deduped if any(c.startswith("Character: ") for c in r["clues"])),
            "with_actors": sum(1 for r in deduped if any(c.startswith("Actor: ") for c in r["clues"])),
        },
        "records": deduped,
    }
    tmp = clean_path.with_suffix(".json.tmp")
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(out_payload, f, ensure_ascii=False)
    os.replace(tmp, clean_path)

    cm.update_cp(
        project_root,
        "CP05",
        status="completed",
        completed_work=[
            f"Cleaned and deduplicated confirmed Malayalam movies -> {len(deduped):,} playable records",
            f"Removed {duplicate_skipped} duplicates and skipped {zero_clue_skipped} records lacking safe eligible clues",
        ],
        artifacts=[str(clean_path)],
        validation=[
            f"Playable count = {len(deduped):,} (with characters disabled: {out_payload['counts']['playable_without_characters']:,})",
            "Zero genre/synopsis clues and zero title-spoiler clues verified",
        ],
        metrics_update={
            "playable_malayalam_count": len(deduped),
            "playable_no_char_count": out_payload["counts"]["playable_without_characters"],
            "duplicate_skipped_count": duplicate_skipped,
            "zero_clue_skipped_count": zero_clue_skipped,
        },
        next_action="Run CP06 to build, index, VACUUM, and integrity-check app/src/main/assets/movies.db",
        changelog_summary=f"CP05 validated and deduplicated {len(deduped):,} playable Malayalam records ({duplicate_skipped} duplicates, {zero_clue_skipped} zero-clue skipped)",
    )
    return clean_path


def stage_build_db(stage_dir: Path, project_root: Path) -> Path:
    """CP06: Build compact, indexed, VACUUMed SQLite database into app/src/main/assets/movies.db."""
    cm.update_cp(project_root, "CP06", status="in progress", next_action="Build indexed VACUUMed SQLite movies.db")
    clean_data = json.loads((stage_dir / "clean_malayalam_records.json").read_text(encoding="utf-8"))
    classified_counts = json.loads((stage_dir / "classified_records.json").read_text(encoding="utf-8"))["counts"]
    records = clean_data["records"]

    assets_dir = project_root / "app" / "src" / "main" / "assets"
    assets_dir.mkdir(parents=True, exist_ok=True)
    db_dest = assets_dir / "movies.db"
    db_tmp = assets_dir / ".movies.db.tmp"
    db_tmp.unlink(missing_ok=True)

    conn = sqlite3.connect(str(db_tmp))
    try:
        conn.execute("PRAGMA page_size = 4096")
        conn.execute("PRAGMA journal_mode = DELETE")
        conn.execute(
            """
            CREATE TABLE movies (
                id INTEGER PRIMARY KEY,
                imdb_id TEXT NOT NULL UNIQUE,
                wikidata_qid TEXT,
                title TEXT NOT NULL,
                year INTEGER,
                decade INTEGER NOT NULL,
                language TEXT NOT NULL,
                original_language_source TEXT NOT NULL,
                genres_json TEXT NOT NULL,
                directors_json TEXT NOT NULL,
                cast_json TEXT NOT NULL,
                rating REAL,
                votes INTEGER NOT NULL,
                runtime_min INTEGER,
                clues_json TEXT NOT NULL,
                clue_count_all INTEGER NOT NULL,
                clue_count_no_char INTEGER NOT NULL
            )
            """
        )
        conn.execute(
            """
            CREATE TABLE metadata (
                key TEXT PRIMARY KEY,
                value TEXT NOT NULL
            )
            """
        )
        rows = [
            (
                r["id"],
                r["imdb_id"],
                r["wikidata_qid"],
                r["title"],
                r["year"],
                r["decade"],
                r["language"],
                r["original_language_source"],
                json.dumps(r["genres"], ensure_ascii=False),
                json.dumps(r["directors"], ensure_ascii=False),
                json.dumps(r["cast"], ensure_ascii=False),
                r["rating"],
                r["votes"],
                r["runtime_min"],
                json.dumps(r["clues"], ensure_ascii=False),
                r["clue_count_all"],
                r["clue_count_no_char"],
            )
            for r in records
        ]
        conn.executemany(
            """
            INSERT INTO movies (
                id, imdb_id, wikidata_qid, title, year, decade, language,
                original_language_source, genres_json, directors_json, cast_json,
                rating, votes, runtime_min, clues_json, clue_count_all, clue_count_no_char
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            rows,
        )
        conn.execute("CREATE INDEX idx_movies_filter ON movies(language, decade, clue_count_all, clue_count_no_char)")
        conn.execute("CREATE INDEX idx_movies_title_year ON movies(title COLLATE NOCASE, year)")
        conn.execute("CREATE INDEX idx_movies_votes ON movies(votes DESC)")

        meta_items = {
            "schema_version": "1",
            "generated_at": cm.utc_now(),
            "imdb_candidates_window": str(classified_counts["imdb_candidates_window"]),
            "confirmed_malayalam": str(classified_counts["confirmed_malayalam"]),
            "uncertain_malayalam": str(classified_counts["uncertain_malayalam"]),
            "excluded_non_ml_aka": str(classified_counts["excluded_dubbed_or_non_ml_with_aka"]),
            "playable_final": str(len(records)),
        }
        conn.executemany("INSERT INTO metadata(key, value) VALUES (?, ?)", list(meta_items.items()))
        conn.commit()
        conn.execute("VACUUM")
        conn.execute("ANALYZE")
        integrity = conn.execute("PRAGMA integrity_check").fetchone()[0]
        if integrity != "ok":
            raise sqlite3.DatabaseError(f"SQLite integrity check failed: {integrity}")
        row_count = conn.execute("SELECT COUNT(*) FROM movies").fetchone()[0]
        if row_count != len(records):
            raise sqlite3.DatabaseError(f"Row count mismatch: {row_count} != {len(records)}")
    finally:
        conn.close()

    os.replace(db_tmp, db_dest)
    db_bytes = db_dest.stat().st_size
    db_sha = hashlib.sha256(db_dest.read_bytes()).hexdigest()

    cm.update_cp(
        project_root,
        "CP06",
        status="completed",
        completed_work=[
            f"Generated indexed, VACUUMed SQLite asset at app/src/main/assets/movies.db ({len(records):,} rows)",
            "Indexes created: idx_movies_filter, idx_movies_title_year, idx_movies_votes",
        ],
        artifacts=["app/src/main/assets/movies.db"],
        validation=[
            f"PRAGMA integrity_check = ok; row count = {len(records):,}; SQLite size = {db_bytes:,} bytes ({db_bytes / 1024:.1f} KB); sha256={db_sha[:16]}..."
        ],
        metrics_update={
            "sqlite_bytes": db_bytes,
            "sqlite_kb": round(db_bytes / 1024, 1),
            "sqlite_sha256": db_sha,
        },
        next_action="Execute CP07 to integrate async indexed SqliteBundledMovieStore into MovieRepository and GameState",
        changelog_summary=f"CP06 generated and VACUUMed app/src/main/assets/movies.db ({len(records):,} Malayalam films, {db_bytes / 1024:.1f} KB)",
        changelog_files=["app/src/main/assets/movies.db"],
    )
    print(f"  [done] app/src/main/assets/movies.db -> {len(records):,} movies, {db_bytes:,} bytes, integrity=ok")
    return db_dest


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument(
        "--stage",
        choices=["download", "extract", "verify", "clean", "build_db", "all"],
        default="all",
    )
    ap.add_argument(
        "--work-dir",
        default=str(PROJECT_ROOT.parent / "FakeFrame_imdb_work"),
        help="External work directory (outside app/ and Git) for raw IMDb datasets and intermediates",
    )
    ap.add_argument("--min-votes", type=int, default=500)
    args = ap.parse_args()

    work_root = Path(args.work_dir).resolve()
    raw_dir, stage_dir, wd_dir = work_dirs(work_root)

    if args.stage in ("download", "all"):
        stage_download(raw_dir, PROJECT_ROOT)
    if args.stage in ("extract", "all"):
        stage_extract(raw_dir, stage_dir, PROJECT_ROOT, min_votes=args.min_votes)
    if args.stage in ("verify", "all"):
        stage_verify_and_enrich(stage_dir, wd_dir, PROJECT_ROOT)
    if args.stage in ("clean", "all"):
        stage_clean_dedupe(stage_dir, PROJECT_ROOT)
    if args.stage in ("build_db", "all"):
        stage_build_db(stage_dir, PROJECT_ROOT)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
