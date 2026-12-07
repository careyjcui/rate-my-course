"""Export the author-bearing synthetic rows to supported repository formats."""

import re


def review_key(row):
    """Match JsonReviewRepository.validated/normalizeTerm for the generator's ASCII identifiers and terms."""
    return (row["profileId"].strip(), row["courseCode"].strip().upper(),
            re.sub(r"\s+", " ", row["term"].strip(), flags=re.ASCII).lower())


def v2_row(row):
    profile, code, term = review_key(row)
    return {"courseCode": code, "term": term, "enjoyment": row["enjoyment"], "difficulty": row["difficulty"],
            "workload": row["workload"], "comment": row["comment"], "profileId": profile}


def v2_document(rows):
    return {"schemaVersion": 2, "reviews": [v2_row(row) for row in rows]}


def _v1_rows(rows):
    # v1 rejects unknown keys. Its comment can preserve the ID visibly and losslessly.
    for row in rows:
        tag = f"[Synthetic demo | {row['profileId']}]"
        yield {"courseCode": row["courseCode"], "term": row["term"],
               **{field: row[field] for field in ("enjoyment", "difficulty", "workload")},
               "comment": (tag + " " + row["comment"]).rstrip()}


def v1_document(rows):
    return {"schemaVersion": 1, "reviews": list(_v1_rows(rows))}
