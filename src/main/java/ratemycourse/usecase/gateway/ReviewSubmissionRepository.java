package ratemycourse.usecase.gateway;

import ratemycourse.usecase.submitreview.SubmitReviewInputData;

/** Stores a review submission while keeping UC2's extra fields out of the UC3 entity. */
public interface ReviewSubmissionRepository {
    /** Atomically saves a review or reports that this author already reviewed the course for the term. */
    SaveResult saveIfUnique(SubmitReviewInputData review) throws DataAccessException;

    enum SaveResult {
        SAVED, DUPLICATE
    }
}
