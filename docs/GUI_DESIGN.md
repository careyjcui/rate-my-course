# Course discovery and comparison

Phase 1 restyles the Find courses and Compare courses cards in the shared Swing window. Each card keeps its existing controller, view model, and worker lifecycle. The catalogue and review source names shown in the headers come from application wiring.

## Applying the theme

Build Swing components on the event-dispatch thread. Import the factories from `ratemycourse.view.theme.DashboardUi` and the colour, font, and spacing constants from `Theme`. Styling is local to the component receiving it. Headings, controls and course metadata share Segoe UI, with Java's logical Dialog font as the system fallback.

| Purpose | Component or factory | Usage |
| --- | --- | --- |
| Page and sections | `page`, `heading`, `section`, `card` | Use a navy page heading with source information, a light page background, and white cards for related controls. |
| Forms | `field`, `formItem`, `input`, `searchField`, `dropdown` | Associate each visible label with its control. Give expanding inputs a positive grid weight and action buttons zero weight. |
| Actions | `primary`, `secondary`, `destructive`, `actions` | Use blue for the main action, an outlined button for paging or retry, and the destructive style for removal. Keep descriptive button text. |
| Feedback | `status`, `state` | Show the presenter’s message. Pair errors and confirmations with text. `Theme.ERROR`, `Theme.WARNING`, and `Theme.SUCCESS` supply the corresponding colours. |
| Results and reading | `CourseListRenderer`, `split`, `readingArea`, `scroll` | The renderer consumes a search row’s code and title. Selection adds a leading rule and bold title. The split divider resizes both panes. Reading areas wrap, scroll, and support copying. |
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
- **Source attribution.** Render `CompareCoursesViewModel.reviewSource` verbatim after the source label. The demo-data branch can supply “Synthetic demonstration reviews” through that field.

## Missing credits in the live catalogue

During Phase 1 verification, both the search response and the exact-code response returned `"credits": null` for CSC207H1 and PSY100H1. The shared `HttpCourseCatalog` adapter preserves a JSON number as a decimal and a missing or null value as an empty optional. Both presenters display that empty value as “Not provided”. Adapter tests exercise a fractional credit value, zero and null. [CSC207H1 response](https://unofficial-uoft-course-api-26-27.onrender.com/courses/CSC207H1) · [PSY100H1 response](https://unofficial-uoft-course-api-26-27.onrender.com/courses/PSY100H1)

## Phase 2 integration

1. **Shared navigation and profile selector.** After Carey's shared-profile work lands, style the existing navigation buttons in place. Keep their button group, selected model and focus order. Use a visible selected outline or underline alongside the navy accent. Bind a visible “Profile” label to Carey's selector and give the selector enough width for profile names. Keep its existing model, selection listener and profile identity.
2. **UC2.** Place the labelled course, term and rating inputs in a form card. Keep the comment area scrollable, the submit action primary and the presenter's validation or save message adjacent to it. Keep duplicate checking and the successful-submission notification in Carey's existing workflow.
3. **UC4.** Reuse the list/detail split with a renderer for the saved-course row type. Display the active profile and retain the presenter's metadata-unavailable text. Use primary Save, secondary Refresh and destructive Remove. Let the existing selection and worker state determine enabled actions.
4. **Integration checks.** Rerun the four-screen walkthrough with multiple profiles, a duplicate submission, an unavailable saved course and a review save while UC3 is busy. The navigation and profile wiring are the main coordination points. Changes to shared Swing integration tests may need to be combined during the merge.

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

Run `mvn clean verify` for the tests and Checkstyle. The HTTP adapter tests use local loopback servers. Temporary review evidence lives under `target/gui-captures`. A Maven clean removes it.

The Phase 1 walkthrough launches the actual `ratemycourse.app.Main` window with an isolated local catalogue and JSON files. It selects and saves CSC207H1, returns to the retained selection, filters by title, subject and level, compares two initially unreviewed courses, submits reviews through UC2, and observes the refreshed UC3 results. It then exercises invalid comparison, unavailable review storage and both pagination directions using extra local fixture records.

The before-and-after images are automated component captures of the displayed window’s content. The comparison also has a desktop screenshot cropped to the application content. Sizes refer to the outer frame. At the default 1100 × 600 launch size, official metadata can require scrolling while the numeric comparison remains visible. The shared navigation and the UC2 and UC4 cards retain their existing appearance until Phase 2.
