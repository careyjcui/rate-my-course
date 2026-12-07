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

## Credits in the live catalogue

During Phase 1 verification, both the search response and the exact-code response returned `"credits": null` for CSC207H1 and PSY100H1. The shared `HttpCourseCatalog` adapter preserves a JSON number as a decimal and a missing or null value as an empty optional. Both presenters display that empty value as “Not provided”. During final verification, both live course records supplied 0.5 credits and the GUI displayed that value. Adapter tests exercise a fractional credit value, zero and null. [CSC207H1 response](https://unofficial-uoft-course-api-26-27.onrender.com/courses/CSC207H1) · [PSY100H1 response](https://unofficial-uoft-course-api-26-27.onrender.com/courses/PSY100H1)

## Phase 2 shell and screens

The header shows the active identity beside an editable profile selector. Choosing or typing a name takes effect with **Use profile**. Alt+1 through Alt+4 select Find courses, Compare courses, Submit review and Saved courses respectively. A blue underline marks the active destination. Keyboard focus has its own outline. In the multiline comment, Ctrl+Tab moves focus out of the editor.

The review form groups course and term, the three ratings, and the optional comment. The reviewer shown in its heading follows the applied profile. Submission captures that identity before starting its worker. The footer reports validation, duplicate, saving, success and failure outcomes. A successful submission triggers the existing comparison refresh.

Saved courses retains insertion order and restores the selected course after a refresh. Its inspector shares the discovery list renderer and official-listing control. Switching profiles immediately clears the old selection, metadata, listing link and input, including while a lookup is in flight. A missing catalogue record leaves the saved reference available for removal. A storage error carries the last known list and an error message.

## Desktop walkthrough and screenshots

The eight screenshots show the running Windows application with the live catalogue and a freshly generated v2 dataset of 15,585 reviews across 6,497 courses. Sizes refer to the outer frame. The native window captures exclude the invisible Windows resize border.

| Screen | Desktop | Laptop |
| --- | --- | --- |
| Find courses with CSC207H1 selected | [1440 × 900](images/gui-phase-2/uc1-find-1440x900.png) | [1024 × 768](images/gui-phase-2/uc1-find-1024x768.png) |
| Submit review after a successful save | [1440 × 900](images/gui-phase-2/uc2-submit-1440x900.png) | [1024 × 768](images/gui-phase-2/uc2-submit-1024x768.png) |
| Compare CSC207H1 and PSY100H1 after refresh | [1440 × 900](images/gui-phase-2/uc3-compare-1440x900.png) | [1024 × 768](images/gui-phase-2/uc3-compare-1024x768.png) |
| Saved courses with the inspector open | [1440 × 900](images/gui-phase-2/uc4-saved-1440x900.png) | [1024 × 768](images/gui-phase-2/uc4-saved-1024x768.png) |

1. The reserved `demo-profile` found and inspected CSC207H1, saved it from discovery and added PSY100H1 by code. Discovery and the saved-course inspector offered the same official listing.
2. Switching to Jordan cleared the old list and disabled removal. Switching back to `demo-profile` restored both courses in order.
3. Both comparison courses initially showed ten reviews. Submitting a Fall 2026 CSC207H1 review with enjoyment 5, difficulty 2 and workload 1 succeeded. A second submission for the same profile, course and term was rejected.
4. Returning to comparison raised the CSC207H1 count to 11. Its averages changed from 3.80 / 4.50 / 2.20 to 3.91 / 4.27 / 2.09. PSY100H1 retained 10 reviews and averages of 4.70 / 2.00 / 1.80.
5. A fresh JVM using the pinned offline catalogue restored the saved courses, profile isolation, duplicate rejection and updated averages. All 15,585 seeded reviews matched their original values. The private review file contained exactly one additional row attributed to `demo-profile`.

The walkthrough checked the synthetic source label on all four screens, all four navigation shortcuts and Tab traversal from course code to academic term.

## Running the submission

Use Python 3.9+ and a Java 11 JDK. From a fresh checkout, generate the dataset once and launch the shared GUI with the live catalogue.

```sh
python scripts/demo.py generate
python scripts/demo.py launch
```

To reopen an existing session, use the launch command directly. After the first online build has cached Maven and its dependencies, the following command uses the full 6,497-course offline catalogue.

```sh
python scripts/demo.py launch --offline
```

Both launches use the Maven Wrapper and keep reviews and saved courses in `.demo-data/2026-27/` across restarts and Maven clean builds. Each screen displays **Synthetic demonstration reviews** in the shared header. The comparison also displays the model-provided review source. [Dataset and storage guide](DEMO_REVIEWS.md)

## Verification

The integrated build passed with Eclipse Temurin 11.0.32.1 and Maven Wrapper 3.9.9. All 269 Java tests passed, with zero failures, errors, skips or Checkstyle violations. All 11 Python generator tests passed.

```powershell
.\mvnw.cmd clean verify
python -B -m unittest discover -s scripts -p "test*.py" -v
```

On macOS or Linux, use `./mvnw clean verify`. The gallery is stored under `docs/images/gui-phase-2`.
