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
        viewModel.show(output);
    }
}
