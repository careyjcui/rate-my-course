package ratemycourse.usecase.submitreview;

public interface SubmitReviewInputBoundary {
    void submissionStarted();

    void submit(SubmitReviewInputData input);

    void reportUnexpectedFailure();
}
