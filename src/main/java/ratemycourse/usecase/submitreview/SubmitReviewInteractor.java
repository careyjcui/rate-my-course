package ratemycourse.usecase.submitreview;

import java.util.Locale;
import java.util.regex.Pattern;
import ratemycourse.entity.Review;
import ratemycourse.usecase.gateway.DataAccessException;
import ratemycourse.usecase.gateway.CourseCatalog;
import ratemycourse.usecase.gateway.ReviewSubmissionRepository;
import ratemycourse.usecase.gateway.ReviewSubmissionRepository.SaveResult;
import ratemycourse.usecase.submitreview.SubmitReviewOutputData.Status;

/** Validates and stores one review submission. */
public final class SubmitReviewInteractor implements SubmitReviewInputBoundary {
    private static final Pattern COURSE_CODE = Pattern.compile("[a-zA-Z]{2,5}[0-9]{3}[a-zA-Z][0-9]?");
    private final ReviewSubmissionRepository repository;
    private final CourseCatalog catalog;
    private final SubmitReviewOutputBoundary output;

    public SubmitReviewInteractor(CourseCatalog catalog, ReviewSubmissionRepository repository,
            SubmitReviewOutputBoundary output) {
        this.catalog = catalog;
        this.repository = repository;
        this.output = output;
    }

    @Override
    public void submissionStarted() {
        output.present(new SubmitReviewOutputData(Status.SUBMITTING, "", ""));
    }

    @Override
    public void submit(SubmitReviewInputData input) {
        String code = input.courseCode == null ? "" : input.courseCode.strip();
        if (!COURSE_CODE.matcher(code).matches()) {
            output.present(new SubmitReviewOutputData(Status.INVALID_COURSE_CODE, "", ""));
            return;
        }
        code = code.toUpperCase(Locale.ROOT);
        String term = input.term == null ? "" : input.term.strip();
        if (term.isEmpty() || term.length() > 40) {
            output.present(new SubmitReviewOutputData(Status.INVALID_TERM, "", ""));
            return;
        }
        if (input.comment != null && input.comment.length() > 2000) {
            output.present(new SubmitReviewOutputData(Status.COMMENT_TOO_LONG, "", ""));
            return;
        }
        try {
            new Review(input.enjoyment, input.difficulty, input.workload);
        }
        catch (IllegalArgumentException exception) {
            output.present(new SubmitReviewOutputData(Status.INVALID_RATING, "", ""));
            return;
        }
        try {
            if (catalog.findByCode(code).isEmpty()) {
                output.present(new SubmitReviewOutputData(Status.COURSE_NOT_FOUND, code, ""));
                return;
            }
        }
        catch (DataAccessException exception) {
            output.present(new SubmitReviewOutputData(Status.CATALOG_FAILURE, code, exception.getMessage()));
            return;
        }
        String normalizedTerm = term.replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        SubmitReviewInputData normalized = new SubmitReviewInputData(code, normalizedTerm,
                input.enjoyment, input.difficulty, input.workload,
                input.comment == null ? "" : input.comment.strip(), input.profileId);
        try {
            SaveResult result = repository.saveIfUnique(normalized);
            Status status = result == SaveResult.SAVED ? Status.SUCCESS : Status.DUPLICATE_REVIEW;
            output.present(new SubmitReviewOutputData(status, normalized.courseCode, ""));
        }
        catch (DataAccessException exception) {
            output.present(new SubmitReviewOutputData(Status.STORAGE_FAILURE, normalized.courseCode,
                    exception.getMessage()));
        }
    }

    @Override
    public void reportUnexpectedFailure() {
        output.present(new SubmitReviewOutputData(Status.UNEXPECTED_FAILURE, "", ""));
    }
}
