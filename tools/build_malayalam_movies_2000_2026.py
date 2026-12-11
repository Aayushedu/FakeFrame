#!/usr/bin/env python3
"""
Build a movie list (2000-2026) from the free IMDb non-commercial datasets.

Output: movies.json and movies.csv with, for every movie:
  id, title, year, genres, directors, rating, votes, and the top billed cast
  with the character each actor plays.

Data: https://datasets.imdbws.com/  (free for personal, non-commercial use only;
see https://developer.imdb.com/non-commercial-datasets). Do not redistribute the
raw files, and keep to the IMDb terms.

Usage examples:
  python build_movies_2000_2026.py                      # all movies 2000-2026 (large)
  python build_movies_2000_2026.py --min-votes 5000     # only well-known movies (recommended for a game)
  python build_movies_2000_2026.py --min-votes 5000 --cast 5 --out out_folder
  python build_movies_2000_2026.py --local-dir data     # use files already downloaded into ./data

Needs only Python 3.8+ (standard library). The download is about 1 GB in total
(title.principals is the biggest file) and the run takes a few minutes.
"""
import argparse
import csv
import gzip
import json
import os
import sys
import urllib.request

BASE = "https://datasets.imdbws.com/"
FILES = [
    "title.basics.tsv.gz",
    "title.ratings.tsv.gz",
    "title.crew.tsv.gz",
    "title.principals.tsv.gz",
    "name.basics.tsv.gz",
]


def download(name, folder):
    path = os.path.join(folder, name)
    if os.path.exists(path) and os.path.getsize(path) > 0:
        print(f"  have {name}")
        return path
    print(f"  downloading {name} ...")
    req = urllib.request.Request(BASE + name, headers={"User-Agent": "fake-frame-data-builder"})
    with urllib.request.urlopen(req, timeout=120) as r, open(path + ".part", "wb") as f:
        total = int(r.headers.get("Content-Length") or 0)
        done = 0
        while True:
            chunk = r.read(1 << 20)
            if not chunk:
                break
            f.write(chunk)
            done += len(chunk)
            if total:
                print(f"\r    {done * 100 // total}%", end="", flush=True)
    print()
    os.replace(path + ".part", path)
    return path


def rows(path):
    """Yield dict rows from a gzipped IMDb TSV, turning \\N into None."""
    with gzip.open(path, "rt", encoding="utf-8", newline="") as f:
        header = f.readline().rstrip("\n").split("\t")
        for line in f:
            parts = line.rstrip("\n").split("\t")
            if len(parts) != len(header):
                continue
            yield {h: (None if v == "\\N" else v) for h, v in zip(header, parts)}


def parse_characters(raw):
    if not raw:
        return []
    try:
        val = json.loads(raw)
        if isinstance(val, list):
            return [str(x) for x in val]
    except ValueError:
        pass
    return [raw]


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--from-year", type=int, default=2000)
    ap.add_argument("--to-year", type=int, default=2026)
    ap.add_argument("--min-votes", type=int, default=0, help="keep only movies with at least this many IMDb votes (try 5000)")
    ap.add_argument("--cast", type=int, default=5, help="how many top billed actors to keep per movie")
    ap.add_argument("--include-adult", action="store_true", help="include adult titles (off by default)")
    ap.add_argument("--local-dir", default="imdb_data", help="folder for the downloaded files")
    ap.add_argument("--out", default="movies_out", help="folder for movies.json and movies.csv")
    args = ap.parse_args()

    os.makedirs(args.local_dir, exist_ok=True)
    os.makedirs(args.out, exist_ok=True)

    print("1/6 Getting the data files")
    paths = {n: download(n, args.local_dir) for n in FILES}

    print("2/6 Reading titles")
    movies = {}
    for r in rows(paths["title.basics.tsv.gz"]):
        if r["titleType"] != "movie":
            continue
        if r["isAdult"] == "1" and not args.include_adult:
            continue
        y = r["startYear"]
        if not y or not y.isdigit() or not (args.from_year <= int(y) <= args.to_year):
            continue
        movies[r["tconst"]] = {
            "id": r["tconst"],
            "title": r["primaryTitle"],
            "year": int(y),
            "genres": r["genres"].split(",") if r["genres"] else [],
            "runtime": int(r["runtimeMinutes"]) if r["runtimeMinutes"] and r["runtimeMinutes"].isdigit() else None,
            "directors": [],
            "rating": None,
            "votes": 0,
            "cast": [],
        }
    print(f"    {len(movies)} movies in {args.from_year}-{args.to_year}")

    print("3/6 Reading ratings (and applying the vote filter)")
    for r in rows(paths["title.ratings.tsv.gz"]):
        m = movies.get(r["tconst"])
        if m:
            m["rating"] = float(r["averageRating"])
            m["votes"] = int(r["numVotes"])
    if args.min_votes > 0:
        movies = {k: v for k, v in movies.items() if v["votes"] >= args.min_votes}
        print(f"    {len(movies)} movies with at least {args.min_votes} votes")

    print("4/6 Reading directors")
    need_names = set()
    director_ids = {}
    for r in rows(paths["title.crew.tsv.gz"]):
        if r["tconst"] in movies and r["directors"]:
            ids = r["directors"].split(",")
            director_ids[r["tconst"]] = ids
            need_names.update(ids)

    print("5/6 Reading cast and characters (this is the slow part)")
    cast_ids = {}
    for r in rows(paths["title.principals.tsv.gz"]):
        t = r["tconst"]
        if t not in movies or r["category"] not in ("actor", "actress", "self"):
            continue
        order = int(r["ordering"]) if r["ordering"] and r["ordering"].isdigit() else 999
        cast_ids.setdefault(t, []).append((order, r["nconst"], parse_characters(r["characters"])))
    for t, lst in cast_ids.items():
        lst.sort()
        cast_ids[t] = lst[: args.cast]
        need_names.update(n for _, n, _ in cast_ids[t])

    print("6/6 Looking up names and writing files")
    names = {}
    for r in rows(paths["name.basics.tsv.gz"]):
        if r["nconst"] in need_names:
            names[r["nconst"]] = r["primaryName"]

    for t, m in movies.items():
        m["directors"] = [names[n] for n in director_ids.get(t, []) if n in names]
        m["cast"] = [
            {"name": names[n], "characters": chars}
            for _, n, chars in cast_ids.get(t, [])
            if n in names
        ]
        m["actors"] = [c["name"] for c in m["cast"]]

    out = sorted(movies.values(), key=lambda m: (-m["votes"], m["title"]))

    jpath = os.path.join(args.out, "movies.json")
    with open(jpath, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, indent=1)

    cpath = os.path.join(args.out, "movies.csv")
    with open(cpath, "w", encoding="utf-8", newline="") as f:
        w = csv.writer(f)
        w.writerow(["id", "title", "year", "genres", "directors", "actors", "characters", "rating", "votes", "runtime_min"])
        for m in out:
            w.writerow([
                m["id"], m["title"], m["year"], "; ".join(m["genres"]), "; ".join(m["directors"]),
                "; ".join(m["actors"]),
                "; ".join(f'{c["name"]} as {", ".join(c["characters"]) or "?"}' for c in m["cast"]),
                m["rating"] if m["rating"] is not None else "", m["votes"],
                m["runtime"] if m["runtime"] is not None else "",
            ])

    print(f"\nDone: {len(out)} movies")
    print(f"  {jpath}")
    print(f"  {cpath}")


if __name__ == "__main__":
    sys.exit(main())
