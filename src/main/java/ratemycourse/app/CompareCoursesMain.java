package ratemycourse.app;

import java.io.PrintWriter;
import java.util.Scanner;
import ratemycourse.console.ComparisonConsole;
import ratemycourse.dataaccess.DemoReviewRepository;
import ratemycourse.dataaccess.HttpCourseCatalog;
import ratemycourse.interfaceadapter.compare.CompareCoursesController;
import ratemycourse.interfaceadapter.compare.CompareCoursesViewModel;
import ratemycourse.usecase.gateway.CourseCatalog;
import ratemycourse.usecase.gateway.ReviewRepository;

public final class CompareCoursesMain {
    private CompareCoursesMain() {
    }

    public static void main(String[] args) {
        createConsole(new HttpCourseCatalog(), new DemoReviewRepository(), AppBuilder.DEMO_REVIEWS,
                new Scanner(System.in), new PrintWriter(System.out, true)).run();
    }

    public static ComparisonConsole createConsole(CourseCatalog catalog, ReviewRepository reviews, String reviewSource,
            Scanner input, PrintWriter out) {
        CompareCoursesViewModel viewModel = new CompareCoursesViewModel(reviewSource);
        CompareCoursesController controller = AppBuilder.comparisonController(catalog, reviews, viewModel);
        return new ComparisonConsole(controller, viewModel, input, out);
    }
}
