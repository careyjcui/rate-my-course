"""Build a reproducible, isolated UofT demonstration dataset. Python 3.9+; standard library only."""
import argparse
import gzip
import hashlib
import json
import os
import random
import sys
import tempfile
import uuid
from collections import Counter, defaultdict
from pathlib import Path

from demo_catalogue import API, CODE, catalogue, inventory, require
from demo_review_export import review_key, v1_document, v2_document

ROOT = Path(__file__).resolve().parents[1]
KIND = "Synthetic demonstration reviews"
SOURCE = "synthetic-reviews.json"
REPOSITORY_FILE = "reviews.json"
DEMO_ROOT = ROOT / ".demo-data"
PRESENTATION = Path(".demo-data/2026-27")
REPORT = "report.json"
INTERACTIVE_PROFILE = "demo-profile"
FIELDS = ("enjoyment", "difficulty", "workload")
TERMS = ("Fall 2024", "Winter 2025", "Summer 2025", "Fall 2025", "Winter 2026", "Fall 2026")
# Fictional course-level tendencies for (enjoyment, difficulty, workload).
CENTRES = ((5, 4, 4), (5, 2, 1), (2, 4, 5), (3, 3, 3), (4, 5, 2), (2, 2, 3))
# Each dimension has low, middle, and high responses. An empty comment is also valid.
COMMENTS = (
    (("I struggled to get interested.", "Few topics held my attention.", "I would have liked a different focus."),
     ("Some topics interested me more than others.", "My interest varied over the term.", "A few ideas really stuck with me."),
     ("I kept thinking about the material afterward.", "I enjoyed exploring these ideas.", "This subject held my attention.")),
    (("The ideas clicked fairly quickly.", "I felt comfortable with most concepts.", "It was easy for me to follow the thread."),
     ("Regular practice helped the pieces fit together.", "Some ideas took a second look.", "A little reflection usually helped."),
     ("I needed time for the ideas to click.", "Connecting the concepts took patience.", "I had to revisit the material often.")),
    (("It fit comfortably into my week.", "I could keep up at a relaxed pace.", "I had room to explore at my own pace."),
     ("A steady routine worked for me.", "I usually found time to keep up.", "Planning ahead helped me stay on track."),
     ("Keeping up took a lot of my week.", "I had to budget my time carefully.", "The pace left me with little spare time."))
)


def showcase_codes(path):
    words = (line.partition("#")[0].upper().split() for line in path.read_text(encoding="utf-8").splitlines())
    fixed, promoted = set(), set()
    for line in words:
        for word in line:
            code = word.removeprefix("+")
            require(CODE.fullmatch(code), f"Invalid showcase course code: {word}")
            (promoted if word.startswith("+") else fixed).add(code)
    require(fixed.isdisjoint(promoted), "A showcase code has both fixed and promoted entries")
    return fixed, promoted


def comment(rng, ratings):
    if rng.random() < 0.23:
        return ""
    lines = []
    for dim in rng.sample(range(3), rng.choice((1, 2))):
        bucket = 0 if ratings[dim] < 3 else 2 if ratings[dim] > 3 else 1
        lines.append(rng.choice(COMMENTS[dim][bucket]))
    return " ".join(lines)


def generate(courses, fixed, promoted, args):
    rows, tiers = [], {}
    for code in sorted(courses):
        rng = random.Random(f"{args.seed}/{code}")
        lower_year = code.lstrip("ABCDEFGHIJKLMNOPQRSTUVWXYZ")[0] in "12"
        if code in fixed:
            count, tier = args.major_count, "showcase"
        elif lower_year and rng.random() < 0.30:
            count, tier = rng.randint(*args.common_counts), "common"
        else:
            count, tier = rng.randint(*args.typical_counts), "typical"
        tiers[code] = tier
        # The extra archetype alternates between contrasting student perspectives.
        style = rng.randrange(len(CENTRES) + 1)
        pool = range(1, args.reviewers + 1)
        reviewers = rng.sample(pool, count)
        if code in promoted:
            # Drawing additional IDs separately preserves every original review's ratings, term and comment.
            tiers[code] = "showcase"
            added_rng = random.Random(f"{args.seed}/{code}/additional-reviewers")
            remaining = [i for i in pool if i not in reviewers]
            reviewers = reviewers[:args.major_count] + added_rng.sample(remaining, max(0, args.major_count - count))
        for reviewer in reviewers:
            centre = rng.choice((CENTRES[1], CENTRES[2])) if style == len(CENTRES) else CENTRES[style]
            ratings = [max(1, min(5, base + rng.choice((-2, -1, -1, 0, 0, 0, 1, 1, 2)))) for base in centre]
            rows.append({"courseCode": code, "profileId": f"demo-reviewer-{reviewer:03d}",
                         "term": rng.choice(TERMS), **dict(zip(FIELDS, ratings)), "comment": comment(rng, ratings)})
    return rows, tiers


def summarize(rows, courses, tiers, majors, args):
    allowed_profiles = {f"demo-reviewer-{i:03d}" for i in range(1, args.reviewers + 1)}
    allowed_terms = {term.lower() for term in TERMS}
    counts, reviewers, keys = Counter(), set(), set()
    totals = defaultdict(Counter)
    ratings = {field: Counter() for field in FIELDS}
    for row in rows:
        profile, code, term = key = review_key(row)
        require(code in courses and CODE.fullmatch(code), f"Unknown or invalid course {code}")
        require(profile != INTERACTIVE_PROFILE and profile in allowed_profiles and term in allowed_terms,
                "Invalid fictional identity or term")
        require(key not in keys, f"Duplicate review {key}")
        keys.add(key)
        reviewers.add(profile)
        counts[code] += 1
        require(isinstance(row["comment"], str) and len(row["comment"]) <= 2000, "Invalid comment")
        for field in FIELDS:
            value = row[field]
            require(type(value) is int and 1 <= value <= 5, f"Invalid {field} for {code}")
            ratings[field][value] += 1
            totals[code][field] += value
    require(counts.keys() == courses.keys(), "Incomplete course coverage")
    limits = {"typical": args.typical_counts, "common": args.common_counts,
              "showcase": (args.major_count, args.major_count)}
    for code, n in counts.items():
        low, high = limits[tiers[code]]
        require(low <= n <= high and (tiers[code] == "showcase") == (code in majors), f"Wrong tier/count for {code}")
    return {
        "coursesPopulated": len(counts), "reviews": len(rows), "syntheticReviewers": len(reviewers),
        "coursesByReviewCount": dict(sorted(Counter(counts.values()).items())),
        "coursesByTier": dict(Counter(tiers.values())), "ratings": ratings,
        "showcaseAverages": {code: {field: round(totals[code][field] / counts[code], 2) for field in FIELDS}
                             for code in sorted(majors & courses.keys())},
        "missingShowcaseCodes": sorted(majors - courses.keys()),
    }


def write_json(path, obj):
    with path.open("x", encoding="utf-8", newline="\n") as file:
        json.dump(obj, file, ensure_ascii=False, separators=(",", ":"))
        file.write("\n")


def read_json(path):
    with path.open(encoding="utf-8") as file:
        return json.load(file)


def digest(path):
    return {"bytes": path.stat().st_size, "sha256": hashlib.sha256(path.read_bytes()).hexdigest()}


def check_destination(output, replace):
    if not output.exists():
        return
    require(replace, f"{output} already exists. Use --replace-demo to archive an untouched generated dataset.")
    require(output.is_dir() and (output / REPORT).is_file(), "Destination is not a generated demo directory")
    report = read_json(output / REPORT)
    require(report.get("kind") == KIND, "Missing synthetic dataset marker")
    files = report["files"]
    require(set(files) in ({SOURCE}, {SOURCE, REPOSITORY_FILE}), "Unexpected generated files")
    require({p.name for p in output.iterdir()} == set(files) | {REPORT},
            "Directory contains additional files (possibly interactive work). Choose a fresh --output directory.")
    for name, expected in files.items():
        require(not (output / name).is_symlink() and digest(output / name) == expected,
                f"{name} changed after generation. Choose a fresh --output directory.")


def build(args):
    require(args.major_count >= 1 and args.reviewers >= args.major_count, "Invalid showcase count or reviewer pool")
    for low, high in (args.typical_counts, args.common_counts):
        require(1 <= low <= high <= args.reviewers, "Each count range must fit the reviewer pool")
    require(not args.output.is_symlink(), "Choose a dedicated output directory, not a symlink")
    output, cache = args.output.resolve(), args.cache.resolve()
    for path in (output, cache):
        require(not path.is_relative_to(ROOT) or any(parent in path.parents for parent in (DEMO_ROOT, ROOT / "target")),
                "Inside the checkout, choose an ignored location beneath .demo-data/ or target/")
    require(output != ROOT / "target" and output != cache and not cache.is_relative_to(output),
            "Keep the dataset directory separate from the cache")
    require(cache.name.lower() not in ("reviews.json", "saved-courses.json") and not args.cache.is_symlink(),
            "Choose a catalogue cache separate from application storage")
    check_destination(output, args.replace_demo)
    fixed, promoted = showcase_codes(args.showcase)
    if args.snapshot:
        require(not args.refresh_cache, "--refresh-cache applies only to a live catalogue cache")
        opener = gzip.open if args.snapshot.suffix == ".gz" else open
        with opener(args.snapshot, "rt", encoding="utf-8") as pinned:
            snapshot = json.load(pinned)
    else:
        snapshot = catalogue(cache, args.refresh_cache)
    courses, excluded, duplicates = inventory(snapshot)
    rows, tiers = generate(courses, fixed, promoted, args)
    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix=".synthetic-build-", dir=output.parent) as tmp:
        staged = Path(tmp) / "dataset"
        staged.mkdir()
        write_json(staged / SOURCE, {"kind": KIND, "reviews": rows})
        source = read_json(staged / SOURCE)["reviews"]
        summary = summarize(source, courses, tiers, fixed | promoted, args)
        schema = None
        if args.repository_v2:
            schema = 2
            write_json(staged / REPOSITORY_FILE, v2_document(source))
        elif args.preview_v1:
            schema = 1
            write_json(staged / REPOSITORY_FILE, v1_document(source))
        meta = snapshot["metadata"]
        report = {"kind": KIND, "catalogueApi": API, "catalogueSnapshot": meta["generated_utc"],
                  "catalogueRecords": meta["courses"], "facultyCounts": meta["coverage"],
                  "excludedInvalidCodes": excluded, "normalizedDuplicateRecords": duplicates,
                  "coveragePercentOfRetrievedRows": round(100 * len(courses) / meta["courses"], 2),
                  "excludedReason": "Application code pattern: [A-Z]{2,5}[0-9]{3}[A-Z][0-9]?",
                  "seed": args.seed, "typicalCounts": args.typical_counts, "commonCounts": args.common_counts,
                  "showcaseCount": args.major_count, "interactiveProfileReserved": INTERACTIVE_PROFILE,
                  "repositorySchemaVersion": schema, "v1Preview": args.preview_v1, **summary, "files": {p.name: digest(p) for p in sorted(staged.iterdir())}}
        with (staged / REPORT).open("x", encoding="utf-8", newline="\n") as stream:
            stream.write(json.dumps(report, indent=2) + "\n")
        # Serialize concurrent publishers. Leave a complete prior dataset archived after explicit replacement.
        lock = output.with_name("." + output.name + ".publish-lock")
        lock.mkdir()
        try:
            check_destination(output, args.replace_demo)
            backup = None
            if output.exists():
                backup = output.with_name(f"{output.name}.backup-{uuid.uuid4().hex[:12]}")
                output.rename(backup)
                print(f"Previous dataset archived at {backup}")
            try:
                staged.rename(output)
            except OSError:
                if backup and not output.exists():
                    backup.rename(output)
                raise
        finally:
            lock.rmdir()
    print(f"{KIND}: {summary['reviews']} reviews, {len(courses)}/{meta['courses']} courses, "
          f"{summary['syntheticReviewers']} fictional profiles. Report: {output / REPORT}")
    if args.preview_v1:
        print("v1 preview: each comment preserves its synthetic profile ID; v1 has no author field.")
    if summary["missingShowcaseCodes"]:
        print("Absent from catalogue:", ", ".join(summary["missingShowcaseCodes"]))


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--seed", type=int, default=207)
    parser.add_argument("--output", type=Path, default=DEMO_ROOT / "generated", help="Dedicated output directory")
    catalogue_input = parser.add_mutually_exclusive_group()
    catalogue_input.add_argument("--cache", type=Path, default=DEMO_ROOT / "cache/catalogue.json")
    catalogue_input.add_argument("--snapshot", type=Path, help="Read an immutable JSON or .json.gz snapshot offline")
    parser.add_argument("--refresh-cache", action="store_true")
    parser.add_argument("--replace-demo", action="store_true", help="Archive and replace a pristine generated directory")
    export = parser.add_mutually_exclusive_group()
    export.add_argument("--repository-v2", action="store_true", help="Write the application repository with native author IDs")
    export.add_argument("--preview-v1", action="store_true", help="Also export the current app's v1 format with tagged comments")
    parser.add_argument("--showcase", type=Path, default=Path(__file__).with_name("demo_showcase.txt"))
    parser.add_argument("--typical-counts", type=int, nargs=2, default=(1, 3), metavar=("MIN", "MAX"))
    parser.add_argument("--common-counts", type=int, nargs=2, default=(4, 7), metavar=("MIN", "MAX"))
    parser.add_argument("--major-count", type=int, default=10)
    parser.add_argument("--reviewers", type=int, default=240)
    try:
        build(parser.parse_args(argv))
    except (OSError, ValueError, KeyError, TypeError) as problem:
        parser.exit(1, f"Dataset generation stopped: {problem}\n")


if __name__ == "__main__":
    main()
