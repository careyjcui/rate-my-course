package ratemycourse.app;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import ratemycourse.dataaccess.DemoReviewRepository;
import ratemycourse.dataaccess.HttpCourseCatalog;
import ratemycourse.dataaccess.TsvCourseCatalogue;
import ratemycourse.interfaceadapter.ViewManagerModel;
import ratemycourse.interfaceadapter.ViewManagerModel.Screen;
import ratemycourse.interfaceadapter.compare.CompareCoursesController;
import ratemycourse.interfaceadapter.compare.CompareCoursesPresenter;
import ratemycourse.interfaceadapter.compare.CompareCoursesViewModel;
import ratemycourse.interfaceadapter.search.SearchController;
import ratemycourse.interfaceadapter.search.SearchPresenter;
import ratemycourse.interfaceadapter.search.SearchViewModel;
import ratemycourse.usecase.compare.CompareCoursesInteractor;
import ratemycourse.usecase.gateway.CourseCatalog;
import ratemycourse.usecase.gateway.CourseSearchCatalog;
import ratemycourse.usecase.gateway.ReviewRepository;
import ratemycourse.usecase.search.SearchCourses;
import ratemycourse.view.CompareCoursesView;
import ratemycourse.view.CourseBrowser;
import ratemycourse.view.ViewManager;

/** Connects each view to its engine and supplies the application's shared data sources. */
public final class AppBuilder {
    static final String DEMO_REVIEWS = "DEMO (fictional in-memory reviews)";
    private final CourseSearchCatalog searchCatalog;
    private final CourseCatalog lookupCatalog;
    private final ReviewRepository reviews;
    private final String catalogLabel;
    private final String reviewLabel;

    public AppBuilder(CourseSearchCatalog searchCatalog, CourseCatalog lookupCatalog, String catalogLabel,
            ReviewRepository reviews, String reviewLabel) {
        this.searchCatalog = searchCatalog;
        this.lookupCatalog = lookupCatalog;
        this.catalogLabel = catalogLabel;
        this.reviews = reviews;
        this.reviewLabel = reviewLabel;
    }

    public static AppBuilder configured() {
        String path = System.getProperty("catalogue.path");
        if (path != null || "demo".equals(System.getProperty("catalogue.mode"))) {
            TsvCourseCatalogue catalog = path == null
                    ? new TsvCourseCatalogue(() -> AppBuilder.class.getResourceAsStream("/demo-courses.tsv"))
                    : new TsvCourseCatalogue(() -> Files.newInputStream(Path.of(path)));
            String label = path == null ? "Explicit offline demo — eight illustrative records" : "Explicit local TSV catalog";
            return new AppBuilder(catalog, catalog, label, new DemoReviewRepository(), DEMO_REVIEWS);
        }
        String base = System.getProperty("catalogue.api");
        HttpCourseCatalog catalog = base == null ? new HttpCourseCatalog() : new HttpCourseCatalog(URI.create(base));
        return new AppBuilder(catalog, catalog, "UofT course API", new DemoReviewRepository(), DEMO_REVIEWS);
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
        return views;
    }

    static CompareCoursesController comparisonController(CourseCatalog catalog, ReviewRepository reviews,
            CompareCoursesViewModel model) {
        CompareCoursesPresenter presenter = new CompareCoursesPresenter(model);
        return new CompareCoursesController(new CompareCoursesInteractor(catalog, reviews, presenter));
    }
}
