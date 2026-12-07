# Rate My Course desktop design

The four use cases share a Swing shell, a navy page heading and the same control styles. Find courses and Compare courses established the theme in Phase 1. Submit review and Saved courses use it with the shared profile selector from PR #13. Catalogue and review source names come from application wiring.

## Applying the theme

Build Swing components on the event-dispatch thread. Import the factories from `ratemycourse.view.theme.DashboardUi` and the colour, font, and spacing constants from `Theme`. Styling is local to the component receiving it. Headings, controls and course metadata share Segoe UI, with Java's logical Dialog font as the system fallback.

| Purpose | Component or factory | Usage |
| --- | --- | --- |
| Page and sections | `page`, `heading`, `section`, `card` | Use a navy page heading with source information, a light page background, and white cards for related controls. |
| Forms | `field`, `formItem`, `input`, `searchField`, `dropdown` | Associate each visible label with its control. Give expanding inputs a positive grid weight and action buttons zero weight. |
| Actions | `primary`, `secondary`, `destructive`, `actions` | Use blue for the main action, an outlined button for paging or retry, and the destructive style for removal. Keep descriptive button text. |
| Feedback | `status`, `state` | Show the presenter’s message. Pair errors and confirmations with text. `Theme.ERROR`, `Theme.WARNING`, and `Theme.SUCCESS` supply the corresponding colours. |
| Results and reading | `CourseListRenderer`, `split`, `readingArea`, `scroll` | Discovery and saved-course lists supply their own row’s code and title. Selection adds a leading rule and bold title. The split divider resizes both panes. Reading areas wrap, scroll, and support copying. |
| Official calendar links | `OfficialListings` | Supply the course code and calendar addresses from the view model. One link opens directly. Multiple listings appear in a keyboard-accessible menu. A tooltip gives the destination and a failed browser launch offers the address for copying. |
| Review averages | `RatingIndicator` | Pass the metric name and presenter-formatted value. The indicator shows the number and its magnitude on the five-point scale. Missing values keep their exact text and have no filled segments. |

For example, a primary action remains a regular button with its normal listener and keyboard bindings.

```java
JTextField code = DashboardUi.input(10);
JPanel form = DashboardUi.card(new GridBagLayout(), Theme.MD);
DashboardUi.formItem(form, DashboardUi.field("Course code", code), 0, 1);
JButton submit = DashboardUi.primary("Submit review");
DashboardUi.formItem(form, submit, 1, 0);
```

## Behaviour to preserve

- **Discovery.** Search rows expose the course code and title separately for the list and inspector. The presenter still formats missing metadata, official listings, totals and page ranges. The save callback receives the selected row’s course code. The search controller continues to own the request used for paging and retry.
- **Comparison.** Each successful result creates two equal-width cards. Selectable official metadata scrolls independently above the aligned rating rows. A zero count, an unavailable count and an unavailable average retain their distinct presenter text. Difficulty and workload use the same neutral scale as enjoyment.
- **Refresh.** A successful UC2 submission can arrive while a comparison is in flight. Keep the pending-refresh check in the worker completion path and refresh the last requested pair independently of the current field contents. A failed request removes both previous cards.
- **Source attribution.** Render `CompareCoursesViewModel.reviewSource` verbatim after the source label. The synthetic launch supplies “Synthetic demonstration reviews” through that field.

## Missing credits in the live catalogue

During Phase 1 verification, both the search response and the exact-code response returned `"credits": null` for CSC207H1 and PSY100H1. The shared `HttpCourseCatalog` adapter preserves a JSON number as a decimal and a missing or null value as an empty optional. Both presenters display that empty value as “Not provided”. Adapter tests exercise a fractional credit value, zero and null. [CSC207H1 response](https://unofficial-uoft-course-api-26-27.onrender.com/courses/CSC207H1) · [PSY100H1 response](https://unofficial-uoft-course-api-26-27.onrender.com/courses/PSY100H1)

## Phase 2 shell and screens

The header shows the active identity beside an editable profile selector. Choosing or typing a name takes effect with **Use profile**. Alt+1 through Alt+4 select Find courses, Compare courses, Submit review and Saved courses respectively. A blue underline marks the active destination. Keyboard focus has its own outline. In the multiline comment, Ctrl+Tab moves focus out of the editor.

The review form groups course and term, the three ratings, and the optional comment. The reviewer shown in its heading follows the applied profile. Submission captures that identity before starting its worker. The footer reports validation, duplicate, saving, success and failure outcomes. A successful submission triggers the existing comparison refresh.

Saved courses retains insertion order and restores the selected course after a refresh. Its inspector shares the discovery list renderer and official-listing control. Switching profiles immediately clears the old selection, metadata, listing link and input, including while a lookup is in flight. A missing catalogue record leaves the saved reference available for removal. A storage error carries the last known list and an error message.

## Desktop walkthrough and screenshots

These captures use the running Windows application, the live catalogue and an isolated copy of the 15,548-review v1 preview supplied for GUI testing. Sizes refer to the outer frame. Windows' invisible resize border is cropped.

| Screen | Desktop | Laptop |
| --- | --- | --- |
| Find courses with CSC207H1 selected | [1440 × 900](images/gui-phase-2/uc1-find-1440x900.png) | [1024 × 768](images/gui-phase-2/uc1-find-1024x768.png) |
| Submit review after a successful save | [1440 × 900](images/gui-phase-2/uc2-submit-1440x900.png) | [1024 × 768](images/gui-phase-2/uc2-submit-1024x768.png) |
| Compare CSC207H1 and PSY100H1 after refresh | [1440 × 900](images/gui-phase-2/uc3-compare-1440x900.png) | [1024 × 768](images/gui-phase-2/uc3-compare-1024x768.png) |
| Saved courses with the inspector open | [1440 × 900](images/gui-phase-2/uc4-saved-1440x900.png) | [1024 × 768](images/gui-phase-2/uc4-saved-1024x768.png) |

1. Avery found and inspected CSC207H1, saved it from discovery and added PSY100H1 by code. The inspector offered the same listing destination as discovery.
2. Switching to a new profile, Jordan, cleared the list and disabled removal. Switching back to Avery restored both courses in order.
3. Both courses initially showed ten reviews. Avery submitted a Fall 2026 CSC207H1 review with enjoyment 5, difficulty 3 and workload 4. The form rejected the second submission for the same profile, course and term.
4. Returning to Compare automatically raised the CSC207H1 count to 11. Its averages changed from 3.80 / 4.50 / 2.20 to 3.91 / 4.36 / 2.36. PSY100H1 retained 10 reviews and 4.70 / 2.00 / 1.80.
5. A fresh Java process reopened the same private files, restored the saved order and profile isolation, rejected the duplicate and reproduced both comparison columns. The walkthrough also exercised all four Swing navigation key bindings and checked the form’s Tab order from course code to term.

## Dataset integration

The shell, window title and comparison share the synthetic source wording. The dataset integration at `8f9dcc7` and this branch both touch `AppBuilder.configured()` and `Main`. Their flag, source label and default paths agree. Retain the Phase 2 shell indicator, reviewer change listener and 1100 × 740 initial window size when combining the branches. Explicit `reviews.path` and `savedcourses.path` take precedence. With synthetic mode enabled, the defaults are `.demo-data/2026-27/reviews.json` and `.demo-data/2026-27/saved-courses.json`. [Dataset PR #14](https://github.com/savirsingh/rate-my-course/pull/14)

## Running and verifying

From the repository root with a Java 11 JDK and Maven, launch the desktop application with the configured catalogue.

```powershell
mvn -q compile exec:java "-Dexec.mainClass=ratemycourse.app.Main"
```

For a repeatable offline walkthrough, choose a fresh test directory for review and saved-course files.

```powershell
$run = Join-Path ([IO.Path]::GetTempPath()) ("course-gui-" + [guid]::NewGuid())
New-Item -ItemType Directory -Path $run | Out-Null
mvn -q compile exec:java "-Dexec.mainClass=ratemycourse.app.Main" "-Dcatalogue.mode=demo" "-Dreviews.path=$run/reviews.json" "-Dsavedcourses.path=$run/saved.json"
```

To inspect synthetic reviews with the live catalogue, copy the generated review file to a fresh directory. From the repository root, use PowerShell with Java 11 and Maven on the path. Set `$seed` to the dataset checkout’s generated review file.

```powershell
$run = Join-Path ([IO.Path]::GetTempPath()) ("rate-my-course-" + [guid]::NewGuid())
New-Item -ItemType Directory -Path $run | Out-Null
Copy-Item -LiteralPath $seed -Destination (Join-Path $run 'reviews.json')
mvn -q compile exec:java "-Dexec.mainClass=ratemycourse.app.Main" "-Dreviews.synthetic=true" "-Dprofile.id=Avery" "-Dreviews.path=$run/reviews.json" "-Dsavedcourses.path=$run/saved-courses.json"
```

Phase 2 passed `mvn clean verify` with Eclipse Temurin 11.0.32.1 and Maven 3.9.9. All 267 baseline cases and both new synthetic-mode cases passed, with zero skipped and zero Checkstyle violations. The HTTP adapter tests use local loopback servers. Maven clean removes temporary files under `target`. The eight Phase 2 captures above live under `docs/images/gui-phase-2`.
