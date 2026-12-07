"""Fetch and validate the public 2026-27 catalogue for the synthetic review generator."""
import json
import os
import re
import sys
import tempfile
import time
from collections import Counter, defaultdict
from http.client import HTTPException
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

API = "https://unofficial-uoft-course-api-26-27.onrender.com"
CODE = re.compile(r"[A-Z]{2,5}[0-9]{3}[A-Z][0-9]?", re.ASCII)
CACHE_KIND = "rate-my-course public catalogue snapshot"
PAGE_SIZE = 100


def require(condition, message):
    if not condition:
        raise ValueError(message)


def get_json(path):
    request = Request(API + path, headers={"Accept": "application/json"})
    for attempt in range(5):
        try:
            with urlopen(request, timeout=100) as stream:
                return json.load(stream)
        except HTTPError as error:
            if error.code not in (408, 429, 500, 502, 503, 504) or attempt == 4:
                raise
            delay = error.headers.get("Retry-After", "")
        except (URLError, TimeoutError, HTTPException, ConnectionError, json.JSONDecodeError):
            if attempt == 4:
                raise
            delay = ""
        seconds = int(delay) if delay.isdecimal() else 2 ** attempt
        print(f"Retrying {path} in {seconds}s", file=sys.stderr)
        time.sleep(seconds)


def fetch():
    meta = get_json("/metadata")
    faculties = {f["id"]: f["name"] for f in get_json("/faculties")}
    total = meta["courses"]
    require(type(total) is int and total > 0, "Empty or invalid live catalogue")
    records = []
    for offset in range(0, total, PAGE_SIZE):
        number = offset // PAGE_SIZE + 1
        page = get_json(f"/courses?page={number}&page_size={PAGE_SIZE}")
        require((page["page"], page["page_size"], page["total"]) == (number, PAGE_SIZE, total)
                and len(page["courses"]) == min(PAGE_SIZE, total - offset),
                f"Incomplete or inconsistent catalogue page {number}")
        records.extend({"code": r["code"], "faculties": r["faculties"]} for r in page["courses"])
    require(meta == get_json("/metadata"), "Catalogue changed during download. Retry.")
    return {"kind": CACHE_KIND, "api": API, "metadata": meta, "faculties": faculties, "records": records}


def inventory(snapshot):
    require(snapshot["kind"] == CACHE_KIND and snapshot["api"] == API, "Unrecognized catalogue cache")
    meta, records = snapshot["metadata"], snapshot["records"]
    require(len(records) == meta["courses"] > 0, "Catalogue record count differs from metadata")
    require(set(snapshot["faculties"]) == set(meta["coverage"]), "Faculty metadata incomplete")
    observed = Counter()
    courses = defaultdict(set)
    excluded = Counter()
    valid_records = 0
    for row in records:
        faculty_ids = row["faculties"]
        require(isinstance(faculty_ids, list) and faculty_ids and len(set(faculty_ids)) == len(faculty_ids),
                "Missing or duplicate faculty membership")
        observed.update(faculty_ids)
        raw = row["code"]
        normalized = raw.strip().upper() if isinstance(raw, str) and raw.isascii() else ""
        if not CODE.fullmatch(normalized):
            excluded[repr(raw)] += 1
            continue
        valid_records += 1
        courses[normalized].update(faculty_ids)
    require(dict(observed) == meta["coverage"], "Retrieved faculty totals differ from /metadata")
    require(bool(courses), "No application-compatible courses")
    return courses, dict(excluded), valid_records - len(courses)


def catalogue(path, refresh):
    if path.exists():
        with path.open(encoding="utf-8") as source:
            old = json.load(source)
        inventory(old)
        if not refresh:
            return old
    snapshot = fetch()
    inventory(snapshot)
    path.parent.mkdir(parents=True, exist_ok=True)
    fd, temp_name = tempfile.mkstemp(dir=path.parent)
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as tmp:
            json.dump(snapshot, tmp, separators=(",", ":"))
        if refresh and path.exists():
            # Refresh only a verified cache. Other JSON files may contain genuine app data.
            with path.open(encoding="utf-8") as current:
                inventory(json.load(current))
            os.replace(temp_name, path)
        else:
            os.link(temp_name, path)
    finally:
        Path(temp_name).unlink(missing_ok=True)
    return snapshot
