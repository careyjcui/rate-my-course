package ratemycourse.interfaceadapter.submitreview;

import ratemycourse.usecase.submitreview.SubmitReviewInputBoundary;
import ratemycourse.usecase.submitreview.SubmitReviewInputData;

public final class SubmitReviewController {
    private final SubmitReviewInputBoundary interactor;

    public SubmitReviewController(SubmitReviewInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void submissionStarted() {
        interactor.submissionStarted();
    }

    public void submit(String courseCode, String term, String enjoyment, String difficulty, String workload,
            String comment) {
        interactor.submit(new SubmitReviewInputData(courseCode, term, rating(enjoyment), rating(difficulty),
                rating(workload), comment));
    }

    public void reportUnexpectedFailure() {
        interactor.reportUnexpectedFailure();
    }

    private static int rating(String value) {
        try {
            return Integer.parseInt(value.strip());
        }
        catch (RuntimeException exception) {
            return 0;
        }
    }
}
