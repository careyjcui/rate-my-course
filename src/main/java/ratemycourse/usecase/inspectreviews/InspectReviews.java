package ratemycourse.usecase.inspectreviews;

import java.util.List;
import ratemycourse.entity.ReviewDetails;
import ratemycourse.usecase.compare.ReviewSummary;

/** Input and output boundaries for a single selected course. */
public interface InspectReviews {
    interface Output {
        void loaded(List<ReviewDetails> reviews, ReviewSummary summary);
        void unavailable(String message);
    }

    void execute(String code, Output output);
}
