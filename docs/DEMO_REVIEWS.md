# Full-catalogue review demonstration

The dataset contains fictional comments, ratings and reviewer IDs for real catalogue codes. Use it for UC2 submission and UC3 comparison during the presentation. The synthetic ratings do not describe students, faculty members or actual course experiences.

## Group quick start

From the repository root, use Python 3.9+ to generate the presentation fixture once. If your system calls Python 3 `python3`, use that spelling for both commands.

```sh
python scripts/demo.py generate
python scripts/demo.py launch
```

Generation uses seed 207 and the checked-in, read-only course inventory from the full November 23, 2026 API snapshot. It runs offline and writes the author-bearing source, application preview and report to `target/demo-2026-27/`. Subsequent launches reuse that directory, including interactive submissions. To start a new session, choose its output location explicitly with the underlying generator.

Launch requires a JDK 11 installation. The repository's Apache Maven Wrapper selects the Windows or POSIX launcher and obtains Maven 3.9.9. The first build needs internet access for Maven and its dependencies. The Swing app browses the **live UofT catalogue**. Its window title and UC3 review source both display **Synthetic demonstration reviews**. The launcher directs review and saved-course writes into the presentation directory and selects the reserved `demo-profile` ID. [Apache Maven Wrapper](https://maven.apache.org/tools/wrapper/index.html)

Compare **CSC207H1** and **PSY100H1**. Both start with ten reviews. Submit **5** for enjoyment, **2** for difficulty and **1** for workload on CSC207H1 for Fall 2026. The count becomes **11** and the averages become **3.91**, **4.27** and **2.09**. Restart with the same launch command to see the saved result.

## Generator inputs and storage

The pinned, 19,651-byte gzip file contains course codes, faculty memberships and catalogue metadata. The seed, showcase configuration and this input reproduce the presentation even after the API advances. For a new catalogue, the lower-level command below downloads the complete live listing (or reuses its validated local cache). It writes to a separate output directory.

```sh
python scripts/demo_reviews.py --seed 207 --preview-v1 --output target/demo-latest
```

The downloader retrieves up to 100 courses per page, checks page lengths and faculty totals, and retries transient failures and Render cold starts. Cross-listed courses receive one set of reviews. Runtime review files and the live cache stay under Git-ignored `target/`.

## Author-aware schema handoff

`synthetic-reviews.json` is the generator source. Every row contains an explicit `profileId`, course code, term, three integer ratings and an optional comment. Validation checks uniqueness of (profile, course, term). The generated reviewer namespace consists exclusively of `demo-reviewer-NNN` IDs.

`scripts/demo_review_export.py` owns v1 serialization. The v1 preview in `reviews.json` preserves each synthetic ID in a tagged comment using the fields accepted by the current repository. After Carey's schema merges, add its exporter there, map the canonical `profileId` directly to the real repository author field, and select that exporter in the team command. Verify the new repository can read, save and reopen every author ID and rejects a second submission for the same profile, course and term. Native author lookup and interactive duplicate enforcement remain pending that merge. The redesigned GUI can continue displaying `CompareCoursesViewModel.reviewSource`.

| Option | Effect |
|---|---|
| `--output DIRECTORY` | Choose a separate generated dataset directory. A new location preserves earlier interactive sessions. |
| `--snapshot PATH` | Read a fixed catalogue input (.json or .json.gz) offline. |
| `--cache PATH` | Read or create a validated catalogue snapshot. The default is `target/demo-cache/catalogue.json`. |
| `--refresh-cache` | Fetch a fresh snapshot before generation. |
| `--seed INTEGER` | The same seed, inputs and Python version reproduce the same review files. The reference run used Python 3.14. |
| `--typical-counts MIN MAX`, `--common-counts MIN MAX`, `--major-count N` | Set counts in the three tiers. Defaults are 1–3, 4–7 and 10. |
| `--showcase FILE` | Supply whitespace-separated course codes, with optional `#` line comments. A `+` prefix promotes a course while retaining its original seeded reviews up to the target count. The report lists missing codes. |
| `--reviewers N` | Set the size of the fictional reviewer pool. Each course samples distinct reviewers. |
| `--replace-demo` | Explicitly archive and replace a pristine generated directory. Changes to review bytes or unexpected files cause a refusal. |

The report and cache are local runtime files under Git-ignored `target/`. Maven's `clean` removes this directory, including interactive demo submissions. To keep a presentation session across clean builds, generate to a dedicated directory outside the checkout and use the app's `reviews.path` and `savedcourses.path` properties for that directory. To try a different seed while preserving the prepared demo, run the following.

```powershell
python -B scripts/demo_reviews.py --preview-v1 --seed 208 --output target/demo-alternate
```

## Reference dataset

The snapshot generated on November 23, 2026 contains **6,497 distinct courses**. The generator retrieved 65 course pages and populated **100%** of the catalogue with **15,585 reviews from 240 synthetic reviewers**. Every code matched the application's pattern, including medicine codes without a campus digit. There were zero normalized duplicates, invalid codes, out-of-range ratings or duplicate profile/course/term combinations.

| Faculty | Courses | Faculty | Courses |
|---|---:|---|---:|
| Arts & Science | 5,368 | Engineering | 557 |
| Music | 327 | Daniels / Architecture | 124 |
| Kinesiology | 107 | Information | 22 |
| Medicine | 21 | Nursing | 16 |

Faculty counts include cross-listed courses. Of the distinct codes, 5,870 received typical counts, 556 received common counts and 71 received ten reviews. Common courses are a seeded selection of first- and second-year codes. Showcase choices and rating tendencies are illustrative.

| Reviews per course | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 10 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Courses | 1,925 | 1,927 | 2,018 | 141 | 142 | 143 | 130 | 71 |

| Rating | 1 | 2 | 3 | 4 | 5 |
|---|---:|---:|---:|---:|---:|
| Enjoyment | 2,125 | 2,541 | 3,150 | 3,078 | 4,691 |
| Difficulty | 2,114 | 2,874 | 3,503 | 3,448 | 3,646 |
| Workload | 3,473 | 2,677 | 3,168 | 2,778 | 3,489 |

| Showcase course | Enjoyment | Difficulty | Workload |
|---|---:|---:|---:|
| CSC207H1 | 3.80 | 4.50 | 2.20 |
| PSY100H1 | 4.70 | 2.00 | 1.80 |
| APS105H1 | 4.40 | 3.70 | 4.00 |
| MAT237Y1 | 4.50 | 4.00 | 4.50 |
| INF301H1 | 1.50 | 4.20 | 4.50 |
| CMU110H1 | 3.20 | 2.80 | 2.30 |

The November snapshot has all six half-courses below. Each has ten fictional reviews in the revised fixture. All 15,548 earlier review rows are preserved, and the five newly promoted courses account for 37 additional reviews. MAT235H1 already had ten. The calendar identifies the corresponding previous course numbers. [UofT Arts & Science mathematics calendar](https://artsci.calendar.utoronto.ca/section/Mathematics)

| Previous full-year course | Current half-courses |
|---|---|
| MAT137Y1 | MAT148H1 and MAT149H1 |
| MAT157Y1 | MAT158H1 and MAT159H1 |
| MAT235Y1 | MAT235H1 and MAT236H1 |

The report in `target/demo-2026-27/report.json` includes all 71 showcase averages, file hashes, exclusions and distributions. The author-bearing source occupies **2,721,850 bytes** and its SHA-256 is `e04a1d091a44a596c2510ced6e370c287b93861efbdb03a1879ec82ebbdce461`. The v1 application preview occupies **2,796,152 bytes** and its SHA-256 is `1339de8ae9bc04073361efd2df87943f0283f957b2b2f196d9bd5694242dcaf0`. [Showcase configuration](../scripts/demo_showcase.txt) · [Live course API](https://unofficial-uoft-course-api-26-27.onrender.com/docs)

## Verification

```sh
python -B -m unittest discover -s scripts -p "test_demo*.py" -v
./mvnw verify
```

Use `.\mvnw.cmd verify` in PowerShell. The generator suite checks the pinned dataset hash, promotion of existing reviews, author preservation, offline replay, catalogue integrity and protection of changed or unrelated storage. The Java 11 suite exercises UC2, UC3 and the application's persistence and Swing components.
