# Final usability verification

The local branch `feature/final-usability` starts at `da764de`, the merge of PR #15. The implementation connects the four existing Swing screens through the shared catalogue, active profile and persistence adapters.

## User-visible changes

- **Find courses** shows the applied subject and level beside the results. **Clear filters** reruns the current query across all subjects and levels. Code-shaped searches rank exact codes first, followed by code prefixes and title matches. Ranking happens before pagination. The subject and year constraints still apply to every result.
- **Find courses and Saved courses** display official metadata, review counts, three average rating indicators and one submitted review at a time. **Newer** and **Older** page through all submissions, including ratings without a comment. Legacy entries retain their stored term and show **Anonymous** when attribution is missing. The synthetic-data banner stays visible.
- **Compare course** prepares a fresh pair, focuses the second field and clears previous results. **Write review** opens the form with the selected canonical code. Ordinary tab navigation keeps the current screen state.
- **Compare courses, Submit review and manual Save course** share one picker. Typing pauses for 300 ms before a search. The popup shows up to eight course codes and titles. Arrow keys browse, Enter accepts a highlighted row and Escape dismisses the popup. A unique abbreviation resolves on submission. An ambiguous abbreviation prompts for a choice.
- **Submit review** requires a semester and a year. The year list covers the current year and the preceding 20 years. A successful submission offers **View course reviews** and refreshes any selected inspector for that course and the last comparison. Outside the current results, **View course reviews** opens a fresh exact search for the submitted code.

## Clean Architecture

`ReviewDetailsRepository` exposes immutable, course-specific `ReviewDetails`. The JSON and in-memory adapters project the same stored rows through the detail and numerical read interfaces. UC2 continues to write through its existing submission gateway. UC1, UC4 and UC3 all use `ReviewSummary.from` for aggregation.

Selecting a course goes through `ReviewsController`, the `InspectReviews` input boundary and its interactor. The controller dispatches the read to a background executor. A request-specific presenter publishes to an observable `ReviewsViewModel` only while its selection is current. Loading, empty, loaded and unavailable have separate states. Each screen keeps its own selection and page while sharing the repository and use case.

`AppBuilder` wires the shortcuts through the existing navigation model. Both inspector actions receive callbacks and the picker receives a catalogue-backed `CourseSelection`. The destination use cases keep their canonical-code validation, profile capture and duplicate checks. A confirmed submission publishes its canonical course code for the refresh and return actions.

## Acceptance results

The desktop walkthrough used the live catalogue and a fresh native v2 fixture generated from the pinned 6,497-course snapshot. It opened all ten original CSC207H1 reviews, compared against `psy100`, submitted a distinctive Fall 2026 comment as `demo-profile`, viewed it, rejected a differently spelled duplicate and launched comparison from the saved course. A separate JVM reopened the same files with the offline TSV catalogue.

| CSC207H1 | Count | Enjoyment | Difficulty | Workload |
|---|---:|---:|---:|---:|
| Original synthetic reviews | 10 | 3.80 | 4.50 | 2.20 |
| After the 5 / 2 / 1 submission | 11 | 3.91 | 4.27 | 2.09 |
| After duplicate rejection and offline restart | 11 | 3.91 | 4.27 | 2.09 |

PSY100H1 retained ten reviews and averages of 4.70, 2.00 and 1.80. A row-by-row check against the canonical generator output confirmed that all 15,585 original reviews survived and the disposable file contained exactly one additional review.

The screenshots capture the running application's Swing surface at its display scale. The saved-course capture uses a 1024 × 768 window with the inspector scrolled to the review.

| Screen | Capture |
|---|---|
| Ten original reviews and the oldest review page | [Find courses](images/final-usability/review-inspector.png) |
| Catalogue suggestion for `psy100` | [Autocomplete](images/final-usability/course-autocomplete.png) |
| Newly submitted comment and refreshed averages | [View course reviews](images/final-usability/submitted-review.png) |
| Automatically refreshed pair | [Compare courses](images/final-usability/updated-comparison.png) |
| Saved inspector after a separate offline launch | [Laptop capture](images/final-usability/saved-offline-laptop.png) |

## Verification

Java 11 Maven verification passed all 282 cases, including the 269 original cases and 13 added cases. There were zero failures, errors, skips or Checkstyle violations. All 11 existing Python generator tests passed. Two existing Swing test drivers now select the labelled semester and year controls. Their original assertions remain in place.

Run both checks from the repository root on Windows.

```powershell
.\mvnw.cmd -o verify
python -B -m unittest discover -s scripts -p "test_demo*.py" -v
```

To reproduce the desktop walkthrough with cached Maven dependencies, use a fresh disposable directory under `target`. The first run reads the live catalogue. The restart uses the offline snapshot. Both use the same disposable review and saved-course files.

```powershell
python -B scripts/demo_reviews.py --seed 207 --repository-v2 --snapshot scripts/fixtures/catalogue-2026-27.json.gz --output target/walkthrough
.\mvnw.cmd -o test-compile
.\mvnw.cmd -o -q exec:java "-Dexec.mainClass=ratemycourse.app.FinalUsabilityWalkthrough" "-Dexec.classpathScope=test" "-Dexec.args=live target/walkthrough"
.\mvnw.cmd -o -q exec:java "-Dexec.mainClass=ratemycourse.app.FinalUsabilityWalkthrough" "-Dexec.classpathScope=test" "-Dexec.args=restart target/walkthrough"
```

## Changed files

Java filenames below are grouped under `src/main/java/ratemycourse` or `src/test/java/ratemycourse`.

| Area | Added | Modified |
|---|---|---|
| App assembly | | `app/AppBuilder.java` |
| Entities and gateways | `entity/ReviewDetails.java`, `usecase/gateway/ReviewDetailsRepository.java` | `dataaccess/JsonReviewRepository.java`, `dataaccess/InMemoryReviewRepository.java` |
| Use cases | `usecase/inspectreviews/InspectReviews.java`, `InspectReviewsInteractor.java`, `usecase/search/CourseSelection.java` | `usecase/search/SearchCourses.java` |
| Interface adapters | `interfaceadapter/inspectreviews/ReviewsController.java`, `ReviewsPresenter.java`, `ReviewsViewModel.java` | `interfaceadapter/search/SearchPresenter.java`, `interfaceadapter/savedcourses/SavedCoursesPresenter.java`, `SavedCoursesViewModel.java`, `interfaceadapter/submitreview/SubmitReviewPresenter.java`, `SubmitReviewViewModel.java` |
| Swing views | `view/CourseInspectorActions.java`, `CourseInspectorBody.java`, `CoursePicker.java`, `ReviewInspector.java` | `view/CourseBrowser.java`, `SavedCoursesView.java`, `CompareCoursesView.java`, `ComparisonCard.java`, `SubmitReviewView.java`, `view/theme/CourseListRenderer.java` |
| Tests and walkthrough | `app/CourseFlowDriver.java`, `FinalUsabilityWalkthrough.java`, `UsabilityIntegrationTest.java`, `interfaceadapter/inspectreviews/ReviewsControllerTest.java`, `usecase/search/CourseSelectionTest.java`, `view/CoursePickerTest.java`, `ReviewFormDriver.java` | `app/AppBuilderTest.java`, `view/SubmitReviewViewTest.java` |
| Evidence | This report and the five PNG files linked above | |

## Limitations and integration points

The catalogue API exposes paginated text search. Broad ranked searches can read several candidate pages before the client knows their order or total. Search and storage work run off the EDT. The JSON store validates the shared review file on each read, so read time grows with file size. Legacy terms without a year display as stored. The offline catalogue reflects its pinned snapshot.

Concurrent teammate edits are most likely to overlap in `AppBuilder`, the four Swing screens, and the JSON review adapter. The two adapted GUI tests also touch shared integration coverage. The branch uses the existing review schema, saved-course schema, generator fixture and standalone Course API.
