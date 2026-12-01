package ratemycourse.app;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import ratemycourse.dataaccess.HttpCourseCatalog;
import ratemycourse.dataaccess.InMemoryReviewRepository;
import ratemycourse.dataaccess.TsvCourseCatalogue;
import ratemycourse.interfaceadapter.ViewManagerModel;
import ratemycourse.interfaceadapter.ViewManagerModel.Screen;
import ratemycourse.interfaceadapter.compare.CompareCoursesController;
import ratemycourse.interfaceadapter.compare.CompareCoursesPresenter;
import ratemycourse.interfaceadapter.compare.CompareCoursesViewModel;
import ratemycourse.interfaceadapter.search.SearchController;
import ratemycourse.interfaceadapter.search.SearchPresenter;
import ratemycourse.interfaceadapter.search.SearchViewModel;
import ratemycourse.interfaceadapter.submitreview.SubmitReviewController;
import ratemycourse.interfaceadapter.submitreview.SubmitReviewPresenter;
import ratemycourse.interfaceadapter.submitreview.SubmitReviewViewModel;
import ratemycourse.usecase.compare.CompareCoursesInteractor;
import ratemycourse.usecase.gateway.CourseCatalog;
import ratemycourse.usecase.gateway.CourseSearchCatalog;
import ratemycourse.usecase.gateway.ReviewRepository;
import ratemycourse.usecase.gateway.ReviewSubmissionRepository;
import ratemycourse.usecase.search.SearchCourses;
import ratemycourse.usecase.submitreview.SubmitReviewInteractor;
import ratemycourse.view.CompareCoursesView;
import ratemycourse.view.CourseBrowser;
import ratemycourse.view.ViewManager;
import ratemycourse.view.SubmitReviewView;

/** Connects each view to its engine and supplies the application's shared data sources. */
public final class AppBuilder {
    static final String DEMO_REVIEWS = "DEMO (fictional in-memory reviews)";
    private final CourseSearchCatalog searchCatalog;
    private final CourseCatalog lookupCatalog;
    private final ReviewRepository reviews;
    private final ReviewSubmissionRepository reviewSubmissions;
    private final String catalogLabel;
    private final String reviewLabel;

    public AppBuilder(CourseSearchCatalog searchCatalog, CourseCatalog lookupCatalog, String catalogLabel,
            ReviewRepository reviews, String reviewLabel, ReviewSubmissionRepository reviewSubmissions) {
        this.searchCatalog = searchCatalog;
        this.lookupCatalog = lookupCatalog;
        this.catalogLabel = catalogLabel;
        this.reviews = reviews;
        this.reviewLabel = reviewLabel;
        this.reviewSubmissions = reviewSubmissions;
    }

    public static AppBuilder configured() {
        InMemoryReviewRepository reviewRepository = new InMemoryReviewRepository();
        String path = System.getProperty("catalogue.path");
        if (path != null || "demo".equals(System.getProperty("catalogue.mode"))) {
            TsvCourseCatalogue catalog = path == null
                    ? new TsvCourseCatalogue(() -> AppBuilder.class.getResourceAsStream("/demo-courses.tsv"))
                    : new TsvCourseCatalogue(() -> Files.newInputStream(Path.of(path)));
            String label = path == null ? "Explicit offline demo — eight illustrative records" : "Explicit local TSV catalog";
            return new AppBuilder(catalog, catalog, label, reviewRepository, "Submitted reviews (session-only)",
                    reviewRepository);
        }
        String base = System.getProperty("catalogue.api");
        HttpCourseCatalog catalog = base == null ? new HttpCourseCatalog() : new HttpCourseCatalog(URI.create(base));
        return new AppBuilder(catalog, catalog, "UofT course API", reviewRepository,
                "Submitted reviews (session-only)", reviewRepository);
    }

    /** Build on the Swing event-dispatch thread. */
    public ViewManager build() {
        ViewManager views = new ViewManager(new ViewManagerModel());
        SearchViewModel searchModel = new SearchViewModel();
        SearchCourses search = new SearchCourses(searchCatalog, new SearchPresenter(searchModel));
        views.addView(Screen.SEARCH, new CourseBrowser(new SearchController(search), searchModel, catalogLabel));

        CompareCoursesViewModel compareModel = new CompareCoursesViewModel(reviewLabel);
        CompareCoursesController compare = comparisonController(lookupCatalog, reviews, compareModel);
        views.addView(Screen.COMPARE, new CompareCoursesView(compare, compareModel, catalogLabel));
        SubmitReviewViewModel reviewModel = new SubmitReviewViewModel();
        SubmitReviewPresenter reviewPresenter = new SubmitReviewPresenter(reviewModel);
        SubmitReviewController reviewController = new SubmitReviewController(
                new SubmitReviewInteractor(lookupCatalog, reviewSubmissions, reviewPresenter));
        views.addView(Screen.SUBMIT_REVIEW, new SubmitReviewView(reviewController, reviewModel));
        return views;
    }

    static CompareCoursesController comparisonController(CourseCatalog catalog, ReviewRepository reviews,
            CompareCoursesViewModel model) {
        CompareCoursesPresenter presenter = new CompareCoursesPresenter(model);
        return new CompareCoursesController(new CompareCoursesInteractor(catalog, reviews, presenter));
    }
}
