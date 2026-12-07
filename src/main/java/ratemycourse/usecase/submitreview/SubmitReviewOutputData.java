package ratemycourse.usecase.submitreview;

/** Outcome data for a review submission. Display formatting belongs to the presenter. */
public final class SubmitReviewOutputData {
    public enum Status {
        SUBMITTING, SUCCESS, DUPLICATE_REVIEW, INVALID_COURSE_CODE, INVALID_TERM, COMMENT_TOO_LONG, INVALID_RATING,
        COURSE_NOT_FOUND, CATALOG_FAILURE, STORAGE_FAILURE, UNEXPECTED_FAILURE
    }

    public final Status status;
    public final String courseCode;
    public final String detail;

    public SubmitReviewOutputData(Status status, String courseCode, String detail) {
        this.status = status;
        this.courseCode = courseCode;
        this.detail = detail;
    }
}
