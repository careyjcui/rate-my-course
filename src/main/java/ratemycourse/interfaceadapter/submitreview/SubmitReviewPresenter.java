package ratemycourse.interfaceadapter.submitreview;

import ratemycourse.interfaceadapter.submitreview.SubmitReviewViewModel.Feedback;
import ratemycourse.usecase.submitreview.SubmitReviewOutputBoundary;
import ratemycourse.usecase.submitreview.SubmitReviewOutputData;

public final class SubmitReviewPresenter implements SubmitReviewOutputBoundary {
    private final SubmitReviewViewModel viewModel;

    public SubmitReviewPresenter(SubmitReviewViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void present(SubmitReviewOutputData output) {
        switch (output.status) {
            case SUBMITTING:
                viewModel.show(new SubmitReviewViewModel.State(Feedback.SUBMITTING, "Submitting review..."));
                break;
            case SUCCESS:
                viewModel.show(new SubmitReviewViewModel.State(Feedback.SUCCESS,
                        "Review submitted for " + output.courseCode + ".", output.courseCode));
                break;
            case DUPLICATE_REVIEW:
                viewModel.show(new SubmitReviewViewModel.State(Feedback.WARNING,
                        "You have already reviewed " + output.courseCode + " for this term."));
                break;
            case INVALID_COURSE_CODE:
                viewModel.show(new SubmitReviewViewModel.State(Feedback.WARNING,
                        "Enter a full course code (for example, CSC207H1)."));
                break;
            case INVALID_TERM:
                viewModel.show(new SubmitReviewViewModel.State(Feedback.WARNING, "Choose the semester and year you took this course."));
                break;
            case COMMENT_TOO_LONG:
                viewModel.show(new SubmitReviewViewModel.State(Feedback.WARNING, "Keep the comment under 2000 characters."));
                break;
            case INVALID_RATING:
                viewModel.show(new SubmitReviewViewModel.State(Feedback.WARNING, "Ratings must each be between 1 and 5."));
                break;
            case COURSE_NOT_FOUND:
                viewModel.show(new SubmitReviewViewModel.State(Feedback.WARNING,
                        output.courseCode + " was not found in the course catalog."));
                break;
            case CATALOG_FAILURE:
                viewModel.show(new SubmitReviewViewModel.State(Feedback.ERROR,
                        "Could not verify " + output.courseCode + " in the course catalog. " + output.detail));
                break;
            case STORAGE_FAILURE:
                viewModel.show(new SubmitReviewViewModel.State(Feedback.ERROR,
                        "Could not save the review. " + output.detail));
                break;
            case UNEXPECTED_FAILURE:
                viewModel.show(new SubmitReviewViewModel.State(Feedback.ERROR, "Could not submit the review. Please retry."));
                break;
            default:
                throw new IllegalStateException("Unhandled submission status: " + output.status);
        }
    }
}
