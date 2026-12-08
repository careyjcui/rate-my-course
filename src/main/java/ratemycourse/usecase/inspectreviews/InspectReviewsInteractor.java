package ratemycourse.usecase.inspectreviews;

import java.util.List;
import java.util.stream.Collectors;
import ratemycourse.entity.ReviewDetails;
import ratemycourse.usecase.compare.ReviewSummary;
import ratemycourse.usecase.gateway.DataAccessException;
import ratemycourse.usecase.gateway.ReviewDetailsRepository;

public final class InspectReviewsInteractor implements InspectReviews {
    private final ReviewDetailsRepository repository;

    public InspectReviewsInteractor(ReviewDetailsRepository repository) {
        this.repository = repository;
    }

    @Override
    public void execute(String code, Output output) {
        try {
            List<ReviewDetails> rows = repository.detailsFor(code);
            output.loaded(rows, ReviewSummary.from(rows.stream().map(row -> row.ratings).collect(Collectors.toList())));
        } catch (DataAccessException exception) {
            output.unavailable(exception.getMessage());
        }
    }
}
