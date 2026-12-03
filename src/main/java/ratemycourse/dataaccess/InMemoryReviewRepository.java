package ratemycourse.dataaccess;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import ratemycourse.entity.Review;
import ratemycourse.usecase.gateway.DataAccessException;
import ratemycourse.usecase.gateway.ReviewRepository;
import ratemycourse.usecase.gateway.ReviewSubmissionRepository;
import ratemycourse.usecase.submitreview.SubmitReviewInputData;

/** Session-scoped review store shared by UC2 submission and UC3 aggregation. */
public final class InMemoryReviewRepository implements ReviewRepository, ReviewSubmissionRepository {
    private final Map<String, List<SubmitReviewInputData>> reviews = new HashMap<>();

    @Override
    public synchronized void save(SubmitReviewInputData submission) {
        String code = submission.courseCode.strip().toUpperCase(Locale.ROOT);
        SubmitReviewInputData stored = new SubmitReviewInputData(code, submission.term, submission.enjoyment,
                submission.difficulty, submission.workload, submission.comment);
        reviews.computeIfAbsent(code, ignored -> new ArrayList<>()).add(stored);
    }

    @Override
    public synchronized List<Review> findByCourseCode(String code) throws DataAccessException {
        if (code == null || code.isBlank()) {
            throw new DataAccessException("A course code is required.");
        }
        return reviews.getOrDefault(code.strip().toUpperCase(Locale.ROOT), List.of()).stream()
                .map(review -> new Review(review.enjoyment, review.difficulty, review.workload))
                .collect(Collectors.toUnmodifiableList());
    }
}
