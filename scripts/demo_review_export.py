"""Export the author-bearing synthetic rows to supported repository formats."""


def _v1_rows(rows):
    # v1 rejects unknown keys. Its comment can preserve the ID visibly and losslessly.
    # The canonical record always retains a separate profileId for the future native export.
    for row in rows:
        tag = f"[Synthetic demo | {row['profileId']}]"
        yield {"courseCode": row["courseCode"], "term": row["term"],
               **{field: row[field] for field in ("enjoyment", "difficulty", "workload")},
               "comment": (tag + " " + row["comment"]).rstrip()}


def v1_document(rows):
    return {"schemaVersion": 1, "reviews": list(_v1_rows(rows))}
