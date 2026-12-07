# Full-catalogue review demonstration

The dataset contains fictional comments, ratings and reviewer IDs for real catalogue codes. Use it for UC2 submission and UC3 comparison during the presentation. The synthetic ratings do not describe students, faculty members or actual course experiences.

## Launch the prepared demo

From the dataset worktree, start the Swing application with JDK 11 and Maven 3.9. The existing review file stays in place across launches. The window title and UC3 review-source label both say **Synthetic demonstration reviews**. Omitting the offline catalogue settings selects the public live course API.

```powershell
mvn -q compile exec:java "-Dexec.mainClass=ratemycourse.app.Main" "-Dreviews.synthetic=true" "-Dreviews.path=target/demo-data/reviews.json" "-Dsavedcourses.path=target/demo-data/saved-courses.json"
```

On the Windows presentation machine Maven 3.9.9 is bundled with IntelliJ. This equivalent command was verified there.

```powershell
$maven = 'C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2025.2.6.2\plugins\maven\lib\maven3\bin\mvn.cmd'
& $maven -q compile exec:java "-Dexec.mainClass=ratemycourse.app.Main" "-Dreviews.synthetic=true" "-Dreviews.path=target/demo-data/reviews.json" "-Dsavedcourses.path=target/demo-data/saved-courses.json"
```

Compare **CSC207H1** and **PSY100H1**. On the original fixture both have ten reviews. Submit **5** for enjoyment, **2** for difficulty and **1** for workload on CSC207H1 for Fall 2026. The count becomes **11** and the averages become **3.91**, **4.27** and **2.09**. Restart with the same command to see the saved result. The default interactive ID `demo-profile` is outside the entire generated reviewer pool.

## Generate once in a fresh checkout

Python 3.9+ uses only its standard library. The generator reads the cache first. A first run fetches the unfiltered 2026–2027 catalogue with up to 100 courses per page. It checks the total, page lengths, faculty memberships and snapshot metadata, and retries transient network failures and cold starts. Cross-listed courses receive a single set of reviews.

```powershell
python -B scripts/demo_reviews.py --seed 207 --preview-v1
```

The canonical generator output, `target/demo-data/synthetic-reviews.json`, retains `profileId` as a field on every row. The explicit `--preview-v1` option also writes `target/demo-data/reviews.json` using the six fields accepted by the current `JsonReviewRepository`. Each preview comment begins with a synthetic marker and its original reviewer ID, even when the optional comment body is empty. The repository preserves these tags when it saves a new submission.

The preview supports presentation and testing on main at `75f8c3d`. Native author lookup and interactive duplicate enforcement depend on Carey's shared-profile merge. Once that schema lands, map the canonical IDs into its actual author representation and repeat the repository round-trip and UC2/UC3 checks. For Jimmy's GUI, preserve `CompareCoursesViewModel.reviewSource` in the comparison view. Launching with `reviews.synthetic=true` supplies the label and window title.

| Option | Effect |
|---|---|
| `--output DIRECTORY` | Choose a separate generated dataset directory. A new location preserves earlier interactive sessions. |
| `--cache PATH` | Read or create a validated catalogue snapshot. The default is `target/demo-cache/catalogue.json`. |
| `--refresh-cache` | Fetch a fresh snapshot before generation. |
| `--seed INTEGER` | The same seed, inputs and Python version reproduce the same review files. The reference run used Python 3.14. |
| `--typical-counts MIN MAX`, `--common-counts MIN MAX`, `--major-count N` | Set counts in the three tiers. Defaults are 1–3, 4–7 and 10. |
| `--showcase FILE` | Supply whitespace-separated course codes, with optional `#` line comments. The report lists missing codes. |
| `--reviewers N` | Set the size of the fictional reviewer pool. Each course samples distinct reviewers. |
| `--replace-demo` | Explicitly archive and replace a pristine generated directory. Changes to review bytes or unexpected files cause a refusal. |

The report and cache are local runtime files under Git-ignored `target/`. Maven's `clean` removes this directory, including interactive demo submissions. To keep a presentation session across clean builds, generate to a dedicated directory outside the checkout and point both launch paths there. To try a different seed while preserving the prepared demo, run the following.

```powershell
python -B scripts/demo_reviews.py --preview-v1 --seed 208 --output target/demo-alternate
```

## Reference dataset

The snapshot generated on November 23, 2026 contains **6,497 distinct courses**. The generator retrieved 65 course pages and populated **100%** of the catalogue with **15,548 reviews from 240 synthetic reviewers**. Every code matched the application's pattern, including medicine codes without a campus digit. There were zero normalized duplicates, invalid codes, out-of-range ratings or duplicate profile/course/term combinations.

| Faculty | Courses | Faculty | Courses |
|---|---:|---|---:|
| Arts & Science | 5,368 | Engineering | 557 |
| Music | 327 | Daniels / Architecture | 124 |
| Kinesiology | 107 | Information | 22 |
| Medicine | 21 | Nursing | 16 |

Faculty counts include cross-listed courses. Of the distinct codes, 5,874 received typical counts, 557 received common counts and 66 received ten reviews. Common courses are a seeded selection of first- and second-year codes. Showcase choices and rating tendencies are illustrative.

| Reviews per course | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 10 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Courses | 1,925 | 1,930 | 2,019 | 142 | 142 | 143 | 130 | 66 |

| Rating | 1 | 2 | 3 | 4 | 5 |
|---|---:|---:|---:|---:|---:|
| Enjoyment | 2,121 | 2,531 | 3,143 | 3,070 | 4,683 |
| Difficulty | 2,112 | 2,869 | 3,492 | 3,436 | 3,639 |
| Workload | 3,465 | 2,669 | 3,162 | 2,774 | 3,478 |

| Showcase course | Enjoyment | Difficulty | Workload |
|---|---:|---:|---:|
| CSC207H1 | 3.80 | 4.50 | 2.20 |
| PSY100H1 | 4.70 | 2.00 | 1.80 |
| APS105H1 | 4.40 | 3.70 | 4.00 |
| MAT237Y1 | 4.50 | 4.00 | 4.50 |
| INF301H1 | 1.50 | 4.20 | 4.50 |
| CMU110H1 | 3.20 | 2.80 | 2.30 |

All 66 showcase averages, SHA-256 digests, exclusions and distributions are in `target/demo-data/report.json`. The requested **MAT137Y1**, **MAT157Y1** and **MAT235Y1** were absent from the API. **MAT235H1** is a separate, verified showcase entry. The author-bearing source occupies **2,715,621 bytes**. The v1 application file occupies **2,789,747 bytes**. [Showcase configuration](../scripts/demo_showcase.txt) · [Live course API](https://unofficial-uoft-course-api-26-27.onrender.com/docs)

## Verification

```powershell
python -B -m unittest discover -s scripts -p "test_demo*.py" -v
mvn verify
```

The Java 11 suite passed 254 tests and Checkstyle reported zero violations. Offline generator tests cover catalogue integrity, normalization, preview identity preservation, cache replay, explicit replacement and protection for changed or unrelated files.

A live GUI run used a disposable copy of the full preview. Both comparison columns matched the independent fixture averages. UC2 added one review and the application loaded the updated count and averages in a second JVM. All 15,548 original rows, including their synthetic ID tags, survived the Java repository rewrite. On this Windows machine the first pair appeared in 965 ms, the submission completed in 297 ms and the first comparison after restart took 622 ms. Swing event-dispatch probes during these operations completed within 42 ms. These timings include live API latency and will vary with the network and Render cold starts.
