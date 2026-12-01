# Rate My Course architecture

One Swing window hosts **Find courses** (Savir, UC1) and **Compare courses** (Jimmy, UC3). The two screens use the same catalog instance. UC3 also runs in the original terminal demo. Carey owns the review submission prototype (UC2), and Lucas owns the saved-course engine (UC4). Their handoffs are below. [Launch instructions](../README.md)

## Initial audit

The original clean checkout was Jimmy's UC3 branch at `bec8776`. The local `main` reference was behind the team repository. The foundation branch starts at shared `main` commit `a5a6b62`, which already includes the following contributions.

| Area | What existed at the shared base | Integration consequence |
|---|---|---|
| UC1 | Search controller, input/output boundaries, interactor, presenter, immutable view state, Swing browser, search/pagination tests | Reuse the whole engine. Its browser owned a top-level frame, so it needed to become a panel to share navigation. |
| UC2 | Default-package `SubmitReviewExample` builds a form with term, three ratings and comment | The form has no submit action, storage contract or interactor. Keep it runnable while Carey develops the feature. |
| UC3 | Complete comparison engine, fake-friendly gateways, observable view model, console renderer and tests | Add a Swing subscriber and share the controller assembly. Keep the existing validation, summaries, presentation and console entry point. |
| UC4 | Standalone `use_case.save_course.SaveCourseInputData` outside the application root | Lucas's later branch removes this draft and supplies the replacement contracts, engine and storage. Leave this path to Lucas. |
| Shared data | One `Course`, one `Review`, one HTTP client implementing both search and exact lookup, a search-only TSV adapter and an in-memory demo review reader | Reuse both catalog interfaces and extend the TSV adapter with exact lookup so an offline search and comparison see the same data. |

The UC1 and UC3 entity/use-case imports already respected the Dependency Rule. The main gaps were independent launchers, a single-screen Swing frame, and no shared navigation or application builder. UC1's `CourseData` adds derived subject and year for search output. UC3's `ComparisonOutput.Column` is also an output projection. Neither defines another catalog entity. The same-named UC4 input types belong to different branch snapshots.

**Merge-sensitive paths.** Savir owns the search presenter and browser, so their changes here are limited to integration with the shared window. The shared catalog, entity constructors, gateway signatures and use-case package names are used by multiple branches. Lucas's branch edits a separate set of files at the audited commits. Future screen registration is the likely shared edit point in `AppBuilder.build()` and `ViewManagerModel.Screen`.

## Package map

Paths below are relative to `src/main/java`. The team already uses the compact spellings `dataaccess`, `interfaceadapter` and `usecase` for the course layers `data_access`, `interface_adapter` and `use_case`. Keeping those names preserves imports in Savir's, Jimmy's and Lucas's code.

| Package at shared base | After integration |
|---|---|
| `ratemycourse.app` — two independent launchers | `Main` opens the shared window. `AppBuilder` wires both engines. `CompareCoursesMain` launches the console. |
| `ratemycourse.entity` | Shared `Course` and `Review`. |
| `ratemycourse.usecase.{search,compare,gateway}` | Same two engines and their inner-layer data access interfaces. |
| `ratemycourse.dataaccess` | Same HTTP, TSV and demo review implementations. HTTP and TSV each support both catalog interfaces. |
| `ratemycourse.interfaceadapter.{search,compare}` | Same feature adapters plus `ratemycourse.interfaceadapter.ViewManagerModel` for navigation. |
| `ratemycourse.view` — UC1 frame | UC1 search panel, UC3 comparison panel and shared `ViewManager`. |
| `ratemycourse.console` | Existing terminal input and table rendering. |
| Default package and `use_case.save_course` | Carey's standalone prototype and Lucas's early input class, respectively. |

## Project-wide class diagram

Arrows point from a class to a type it uses. A dashed line ending in a triangle means “implements.” The diagram groups representative classes by package. The boundary data objects for UC3 appear in the runtime diagram below.

```mermaid
classDiagram
    namespace app {
        class Main
        class AppBuilder
        class CompareCoursesMain
    }
    namespace view {
        class ViewManager
        class CourseBrowser
        class CompareCoursesView
    }
    namespace console {
        class ComparisonConsole
    }
    namespace interfaceadapter {
        class ViewManagerModel
        class SearchController
        class SearchPresenter
        class SearchViewModel
        class CompareCoursesController
        class CompareCoursesPresenter
        class CompareCoursesViewModel
    }
    namespace usecase {
        class SearchInputBoundary
        class SearchCourses
        class SearchOutputBoundary
        class CompareCourses
        class CompareCoursesInteractor
        class CompareCoursesOutputBoundary
        class CourseSearchCatalog
        class CourseCatalog
        class ReviewRepository
    }
    namespace dataaccess {
        class HttpCourseCatalog
        class TsvCourseCatalogue
        class DemoReviewRepository
    }
    namespace entity {
        class Course
        class Review
    }
    Main --> AppBuilder
    CompareCoursesMain --> AppBuilder
    AppBuilder --> ViewManager
    ViewManager --> ViewManagerModel
    ViewManager o-- CourseBrowser
    ViewManager o-- CompareCoursesView
    CourseBrowser --> SearchController
    CourseBrowser --> SearchViewModel
    SearchController --> SearchInputBoundary
    SearchCourses ..|> SearchInputBoundary
    SearchCourses --> SearchOutputBoundary
    SearchPresenter ..|> SearchOutputBoundary
    SearchPresenter --> SearchViewModel
    SearchCourses --> CourseSearchCatalog
    CompareCoursesView --> CompareCoursesController
    ComparisonConsole --> CompareCoursesController
    CompareCoursesView --> CompareCoursesViewModel
    ComparisonConsole --> CompareCoursesViewModel
    CompareCoursesController --> CompareCourses
    CompareCoursesInteractor ..|> CompareCourses
    CompareCoursesInteractor --> CompareCoursesOutputBoundary
    CompareCoursesPresenter ..|> CompareCoursesOutputBoundary
    CompareCoursesPresenter --> CompareCoursesViewModel
    CompareCoursesInteractor --> CourseCatalog
    CompareCoursesInteractor --> ReviewRepository
    HttpCourseCatalog ..|> CourseCatalog
    HttpCourseCatalog ..|> CourseSearchCatalog
    TsvCourseCatalogue ..|> CourseCatalog
    TsvCourseCatalogue ..|> CourseSearchCatalog
    DemoReviewRepository ..|> ReviewRepository
    CourseCatalog --> Course
    ReviewRepository --> Review
```

UC2's `SubmitReviewExample` and the base UC4 input class are standalone. Lucas's separate branch adds `SavedCoursesInteractor → SavedCourseRepository → SavedCourseList` and uses the existing `CourseCatalog`. Those classes become part of the shared diagram when his feature lands.

## Dependency Rule and data ownership

An interactor can call a presenter or fetch data without importing Swing, Gson or a concrete repository. It declares the interface it needs in the use-case layer. The outer implementation implements that interface, and the app supplies the concrete object through the constructor. For example, `CompareCoursesInteractor` imports `CourseCatalog`, while only the app chooses between HTTP and TSV. The same interactor accepts a lambda in a test. [CSC207 Clean Architecture chapter](https://github.com/CSC207-UofT/207-course-notes/blob/main/11-clean-architecture.md)

| Data and owner | Contract | Meaning for callers |
|---|---|---|
| Official course metadata, shared | `CourseCatalog.findByCode(normalizedCode)` | One `Course`, an empty `Optional` for an unknown code, or `DataAccessException` for a failed read. Preserve missing credits and calendar links. |
| Official catalog search, shared with UC1 | `CourseSearchCatalog.search(query, page, pageSize)` | Returns a `CourseSearchPage` with course entities, total and pagination. `HttpCourseCatalog` is the only client for the standalone UofT API. |
| User ratings, Carey / Jimmy | `ReviewRepository.findByCourseCode(normalizedCode)` | A successful empty list means zero reviews. A failed read means the count and averages are unknown. Each `Review` carries enjoyment, difficulty and workload ratings from 1–5. |
| Saved references, Lucas's branch | `SavedCourseRepository.load/addIfAbsent/removeIfPresent` | Membership belongs to a profile and uses course codes. The interactor checks the official catalog when required. The repository stores profile membership independently. |

## AppBuilder and navigation

1. `Main` starts Swing on the event-dispatch thread. `AppBuilder.configured()` chooses one catalog object and passes it as both the search and exact-lookup interfaces. A `catalogue.path` takes priority, followed by `catalogue.mode=demo`, followed by HTTP. The existing `catalogue.api` override selects the HTTP base URL. Review data has its own repository and visible source label.
2. `build()` creates a view model and presenter for each feature, injects gateways and presenter into the interactor, then gives the view its controller and model. `comparisonController(...)` also serves the console's `createConsole(...)` factory. The standalone console retains its original live-catalog/demo-review configuration.
3. `ViewManager.addView(screen, panel)` registers one card and navigation button. Search opens first. A button changes `ViewManagerModel`, whose property-change listener selects the matching card. Switching cards retains the existing controller, selection, inputs and results.
4. The search browser subscribes when attached and renders the latest immutable presenter state on the event-dispatch thread. UC3's model emits an event for each immutable state. Its Swing view subscribes when attached, posts rendering to the event-dispatch thread, and unsubscribes when removed. Both views use background workers for catalog requests.

The canonical example also centralizes wiring, shares one data-access implementation across use cases, and lets the view manager listen for navigation changes. This project uses the JDK listener support already present in UC3. [ca-login AppBuilder](https://github.com/CSC207-2026F-UofT/ca-login/blob/main/src/main/java/app/AppBuilder.java) · [Main](https://github.com/CSC207-2026F-UofT/ca-login/blob/main/src/main/java/app/Main.java) · [ViewManager](https://github.com/CSC207-2026F-UofT/ca-login/blob/main/src/main/java/view/ViewManager.java)

## UC3 as a working reference

```mermaid
sequenceDiagram
    actor Student
    participant View as Swing panel or console
    participant C as CompareCoursesController
    participant I as CompareCoursesInteractor
    participant Catalog as CourseCatalog
    participant Repo as ReviewRepository
    participant P as CompareCoursesPresenter
    participant VM as CompareCoursesViewModel
    Student->>View: Enter two course codes
    View->>C: compare(first, second)
    C->>I: CompareCourses.compare(ComparisonInput)
    alt Inputs valid and both courses found
        I->>Catalog: findByCode for each normalized code
        I->>Repo: findByCourseCode for each course
        I->>P: presentComparison(ComparisonOutput)
    else Validation or catalog lookup fails
        I->>P: presentFailure(ComparisonException)
    end
    P->>VM: Replace State
    VM-->>View: Notify listener
    View-->>Student: Two ordered columns or an error
```

`CompareCourses` is the input boundary, `ComparisonInput` is the request, and `CompareCoursesOutputBoundary` is the interactor's only presentation dependency. Each output column contains official metadata plus an optional `ReviewSummary`. A failed review read makes just that column's review statistics unavailable. The presenter formats missing fields, counts and averages before publishing view state. The Swing panel and console only lay out those display values. [Course login interactor](https://github.com/CSC207-2026F-UofT/ca-login/blob/main/src/main/java/use_case/login/LoginInteractor.java) · [Course login presenter](https://github.com/CSC207-2026F-UofT/ca-login/blob/main/src/main/java/interface_adapter/login/LoginPresenter.java)

## File ownership and next steps

| Owner | Files and responsibility | Next integration step |
|---|---|---|
| **Savir · UC1** | `usecase/search`, `interfaceadapter/search`, `view/CourseBrowser.java` and search tests | Search, filtering, paging, retry and inspection run in the first card. If the group wants actions on a selected row, pass its course code to the destination feature's controller and coordinate navigation through the shared model. |
| **Carey · UC2** | `SubmitReviewExample.java`, future review engine, review storage and form | Adapt the existing form into a panel. Define the submit input/output boundaries and a write interface in `ratemycourse.usecase`. Have the storage adapter implement both that write contract and UC3's read contract. Inject the same instance for both engines and update the source label. Add a submit-then-compare test. |
| **Jimmy · UC3** | `usecase/compare`, `interfaceadapter/compare`, `view/CompareCoursesView.java`, `console`, comparison tests | Both front ends work. When Carey's storage lands, verify that a submitted review changes the displayed count and averages and that unavailable reads still affect only their own column. |
| **Lucas · UC4** | Early `use_case/save_course` on shared main. On `uc4-manage-saved-courses`: `entity/SavedCourseList`, `usecase/savedcourses`, `SavedCourseRepository`, in-memory/JSON repositories and tests | Bring the existing feature through team review. Add its controller, presenter, model and panel. Construct `SavedCoursesInteractor(repository, lookupCatalog, output)` with one saved repository per application and the existing exact-lookup catalog. Register its screen in the shell. |
| **Shared · coordinate with affected owners** | `app`, `ViewManagerModel`, `view/ViewManager`, `entity`, `usecase/gateway`, `dataaccess` and the architecture guide | Add one `Screen` value and one `views.addView(...)` call per finished screen. Give each engine only the gateway operations that it consumes. |

**Decisions for the group.** Agree on review persistence, how term/comment/profile data relate to a rating, and when both front ends should switch from fictional to submitted reviews. Agree on the profile ID source and location for Lucas's JSON store. Decide whether selecting a search result should prefill comparison, submission or saving.

## Verification

| Snapshot | Maven result | Checkstyle |
|---|---:|---:|
| Shared base `a5a6b62` before edits | 100 tests passed | 0 violations |
| Foundation on shared base | 103 tests passed | 0 violations |
| Temporary export of UC4 `3edab4f` with foundation Java changes | 199 tests passed, including 96 UC4 cases | 0 violations |

All three builds compiled and packaged under Java 11, with zero failed, errored or skipped tests. The final suites ran headless with Maven offline. HTTP adapter tests exercise both endpoints with loopback servers. The temporary UC4 build checked source and test compatibility without changing branch history. In separate launch checks, the original console accepted `q` and the actual Swing window displayed all eight offline demo courses.

Three new tests cover navigation notifications, exact lookup in an offline catalog, and an assembled Swing workflow. The workflow searches the bundled fixture, compares two records with injected reviews, navigates back to the original selection, and clears both result columns after invalid input. Run `mvn clean verify` to reproduce the foundation checks. The project uses the course's headless acceptance-testing approach for an existing Swing application. [SweetHomeMockInternship](https://github.com/CSC207-2026F-UofT/SweetHomeMockInternship) · [CSC207 course notes](https://github.com/CSC207-UofT/207-course-notes)

## Files in the foundation change

Java paths in this inventory are relative to the indicated `ratemycourse` package root.

| Root | Created | Modified |
|---|---|---|
| Repository | `docs/ARCHITECTURE.md` | `README.md` |
| `src/main/java/ratemycourse` | `app/AppBuilder.java`, `interfaceadapter/ViewManagerModel.java`, `view/ViewManager.java`, `view/CompareCoursesView.java` | `app/Main.java`, `app/CompareCoursesMain.java`, `dataaccess/TsvCourseCatalogue.java`, `interfaceadapter/search/SearchPresenter.java`, `view/CourseBrowser.java` |
| `src/test/java/ratemycourse` | `app/AppBuilderTest.java`, `interfaceadapter/ViewManagerModelTest.java` | `dataaccess/TsvCourseCatalogueTest.java` |
