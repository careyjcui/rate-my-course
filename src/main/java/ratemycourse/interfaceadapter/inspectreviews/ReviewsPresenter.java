package ratemycourse.interfaceadapter.inspectreviews;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import ratemycourse.entity.ReviewDetails;
import ratemycourse.interfaceadapter.inspectreviews.ReviewsViewModel.State;
import ratemycourse.interfaceadapter.inspectreviews.ReviewsViewModel.Status;
import ratemycourse.usecase.compare.ReviewSummary;
import ratemycourse.usecase.inspectreviews.InspectReviews;

final class ReviewsPresenter implements InspectReviews.Output {
    private final ReviewsViewModel model;
    private final long selection;

    ReviewsPresenter(ReviewsViewModel model, long selection) {
        this.model = model;
        this.selection = selection;
    }

    @Override
    public void loaded(List<ReviewDetails> rows, ReviewSummary summary) {
        List<ReviewDetails> newestFirst = new ArrayList<>(rows);
        Collections.reverse(newestFirst);
        boolean empty = rows.isEmpty();
        model.publish(selection, new State(empty ? Status.EMPTY : Status.LOADED,
                empty ? "No reviews yet." : summary.count + (summary.count == 1 ? " review" : " reviews"), newestFirst, summary));
    }

    @Override
    public void unavailable(String message) {
        model.publish(selection, new State(Status.UNAVAILABLE, "Review storage unavailable. " + message, List.of(), null));
    }
}
