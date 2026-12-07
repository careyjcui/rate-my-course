package ratemycourse.interfaceadapter.submitreview;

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
                viewModel.show(new SubmitReviewViewModel.State(false, "Submitting review..."));
                break;
            case SUCCESS:
                viewModel.show(new SubmitReviewViewModel.State(true,
                        "Review submitted for " + output.courseCode + "."));
                break;
            case DUPLICATE_REVIEW:
                viewModel.show(new SubmitReviewViewModel.State(false,
                        "You have already reviewed " + output.courseCode + " for this term."));
                break;
            case INVALID_COURSE_CODE:
                viewModel.show(new SubmitReviewViewModel.State(false,
                        "Enter a full course code (for example, CSC207H1)."));
                break;
            case INVALID_TERM:
                viewModel.show(new SubmitReviewViewModel.State(false, "Enter a term of up to 40 characters."));
                break;
            case COMMENT_TOO_LONG:
                viewModel.show(new SubmitReviewViewModel.State(false, "Keep the comment under 2000 characters."));
                break;
            case INVALID_RATING:
                viewModel.show(new SubmitReviewViewModel.State(false, "Ratings must each be between 1 and 5."));
                break;
            case COURSE_NOT_FOUND:
                viewModel.show(new SubmitReviewViewModel.State(false,
                        output.courseCode + " was not found in the course catalog."));
                break;
            case CATALOG_FAILURE:
                viewModel.show(new SubmitReviewViewModel.State(false,
                        "Could not verify " + output.courseCode + " in the course catalog. " + output.detail));
                break;
            case STORAGE_FAILURE:
                viewModel.show(new SubmitReviewViewModel.State(false,
                        "Could not save the review. " + output.detail));
                break;
            case UNEXPECTED_FAILURE:
                viewModel.show(new SubmitReviewViewModel.State(false, "Could not submit the review. Please retry."));
                break;
            default:
                throw new IllegalStateException("Unhandled submission status: " + output.status);
        }
    }
}
