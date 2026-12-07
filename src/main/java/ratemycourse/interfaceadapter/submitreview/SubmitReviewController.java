package ratemycourse.interfaceadapter.submitreview;

import ratemycourse.usecase.submitreview.SubmitReviewInputBoundary;
import ratemycourse.usecase.submitreview.SubmitReviewInputData;

public final class SubmitReviewController {
    private final SubmitReviewInputBoundary interactor;
    private final ratemycourse.profile.ActiveProfile activeProfile;

    public SubmitReviewController(SubmitReviewInputBoundary interactor) {
        this(interactor, new ratemycourse.profile.ActiveProfile("demo-profile"));
    }

    public SubmitReviewController(SubmitReviewInputBoundary interactor, ratemycourse.profile.ActiveProfile activeProfile) {
        this.interactor = interactor;
        this.activeProfile = activeProfile;
    }

    public void submissionStarted() {
        interactor.submissionStarted();
    }

    public void submit(String courseCode, String term, String enjoyment, String difficulty, String workload,
            String comment) {
        submit(courseCode, term, enjoyment, difficulty, workload, comment, activeProfile.getId());
    }

    public String getActiveProfileId() {
        return activeProfile.getId();
    }

    public void submit(String courseCode, String term, String enjoyment, String difficulty, String workload,
            String comment, String profileId) {
        interactor.submit(new SubmitReviewInputData(courseCode, term, rating(enjoyment), rating(difficulty),
                rating(workload), comment, profileId));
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
