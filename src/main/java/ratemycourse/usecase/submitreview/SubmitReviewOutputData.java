package ratemycourse.usecase.submitreview;

/** Display-ready outcome of a review submission. */
public final class SubmitReviewOutputData {
    public final boolean success;
    public final String message;

    public SubmitReviewOutputData(boolean success, String message) {
        this.success = success;
        this.message = message;
    }
}
