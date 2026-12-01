package ratemycourse.usecase.submitreview;

import java.util.Locale;
import java.util.regex.Pattern;
import ratemycourse.entity.Review;
import ratemycourse.usecase.gateway.DataAccessException;
import ratemycourse.usecase.gateway.CourseCatalog;
import ratemycourse.usecase.gateway.ReviewSubmissionRepository;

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
    public void submit(SubmitReviewInputData input) {
        String code = input.courseCode == null ? "" : input.courseCode.strip();
        if (!COURSE_CODE.matcher(code).matches()) {
            output.present(new SubmitReviewOutputData(false,
                    "Enter a full course code (for example, CSC207H1)."));
            return;
        }
        code = code.toUpperCase(Locale.ROOT);
        String term = input.term == null ? "" : input.term.strip();
        if (term.isEmpty() || term.length() > 40) {
            output.present(new SubmitReviewOutputData(false, "Enter a term of up to 40 characters."));
            return;
        }
        if (input.comment != null && input.comment.length() > 2000) {
            output.present(new SubmitReviewOutputData(false, "Keep the comment under 2000 characters."));
            return;
        }
        try {
            new Review(input.enjoyment, input.difficulty, input.workload);
        }
        catch (IllegalArgumentException exception) {
            output.present(new SubmitReviewOutputData(false, "Ratings must each be between 1 and 5."));
            return;
        }
        try {
            if (catalog.findByCode(code).isEmpty()) {
                output.present(new SubmitReviewOutputData(false, code + " was not found in the course catalog."));
                return;
            }
        }
        catch (DataAccessException exception) {
            output.present(new SubmitReviewOutputData(false,
                    "Could not verify " + code + " in the course catalog. " + exception.getMessage()));
            return;
        }
        SubmitReviewInputData normalized = new SubmitReviewInputData(code, term,
                input.enjoyment, input.difficulty, input.workload,
                input.comment == null ? "" : input.comment.strip());
        try {
            repository.save(normalized);
            output.present(new SubmitReviewOutputData(true, "Review submitted for " + normalized.courseCode + "."));
        }
        catch (DataAccessException exception) {
            output.present(new SubmitReviewOutputData(false,
                    "Could not save the review. " + exception.getMessage()));
        }
    }
}
