package ratemycourse.interfaceadapter.inspectreviews;

import java.util.concurrent.Executor;
import ratemycourse.usecase.inspectreviews.InspectReviews;

public final class ReviewsController {
    private final InspectReviews inspect;
    private final ReviewsViewModel model;
    private final Executor executor;

    public ReviewsController(InspectReviews inspect, ReviewsViewModel model, Executor executor) {
        this.inspect = inspect;
        this.model = model;
        this.executor = executor;
    }

    public void select(String code) {
        long selection = model.begin(code != null);
        if (code != null) {
            ReviewsPresenter presenter = new ReviewsPresenter(model, selection);
            executor.execute(() -> {
                try {
                    inspect.execute(code, presenter);
                } catch (RuntimeException exception) {
                    presenter.unavailable("Please retry.");
                }
            });
        }
    }
}
