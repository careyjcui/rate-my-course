package ratemycourse.dataaccess;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import ratemycourse.entity.Review;
import ratemycourse.entity.ReviewDetails;
import ratemycourse.usecase.gateway.ReviewDetailsRepository;
import ratemycourse.usecase.gateway.DataAccessException;
import ratemycourse.usecase.gateway.ReviewRepository;
import ratemycourse.usecase.gateway.ReviewSubmissionRepository;
import ratemycourse.usecase.submitreview.SubmitReviewInputData;

/** Session-scoped review store shared by UC2 submission and UC3 aggregation. */
public final class InMemoryReviewRepository implements ReviewRepository, ReviewSubmissionRepository, ReviewDetailsRepository {
    private final Map<String, List<SubmitReviewInputData>> reviews = new HashMap<>();

    @Override
    public synchronized ratemycourse.usecase.gateway.ReviewSubmissionRepository.SaveResult saveIfUnique(
            SubmitReviewInputData submission) {
        String code = submission.courseCode.strip().toUpperCase(Locale.ROOT);
        String profileId = submission.profileId == null ? null : submission.profileId.strip();
        String term = submission.term.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        List<SubmitReviewInputData> courseReviews = reviews.computeIfAbsent(code, ignored -> new ArrayList<>());
        boolean duplicate = courseReviews.stream().anyMatch(review -> java.util.Objects.equals(profileId, review.profileId)
                && review.term.equalsIgnoreCase(term));
        if (duplicate) {
            return ratemycourse.usecase.gateway.ReviewSubmissionRepository.SaveResult.DUPLICATE;
        }
        SubmitReviewInputData stored = new SubmitReviewInputData(code, term, submission.enjoyment,
                submission.difficulty, submission.workload, submission.comment, profileId);
        courseReviews.add(stored);
        return ratemycourse.usecase.gateway.ReviewSubmissionRepository.SaveResult.SAVED;
    }

    @Override
    public synchronized List<Review> findByCourseCode(String code) throws DataAccessException {
        return detailsFor(code).stream().map(row -> row.ratings).collect(Collectors.toUnmodifiableList());
    }

    @Override
    public synchronized List<ReviewDetails> detailsFor(String code) throws DataAccessException {
        if (code == null || code.isBlank()) {
            throw new DataAccessException("A course code is required.");
        }
        return reviews.getOrDefault(code.strip().toUpperCase(Locale.ROOT), List.of()).stream()
                .map(row -> new ReviewDetails(new Review(row.enjoyment, row.difficulty, row.workload),
                        row.term, row.comment, row.profileId))
                .collect(Collectors.toUnmodifiableList());
    }
}
