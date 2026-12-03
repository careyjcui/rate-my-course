package ratemycourse.usecase.gateway;

import ratemycourse.usecase.submitreview.SubmitReviewInputData;

/** Stores a review submission while keeping UC2's extra fields out of the UC3 entity. */
public interface ReviewSubmissionRepository {
    void save(SubmitReviewInputData review) throws DataAccessException;
}
