package ratemycourse.usecase.submitreview;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import ratemycourse.entity.Course;
import ratemycourse.usecase.gateway.DataAccessException;
import ratemycourse.usecase.gateway.ReviewSubmissionRepository;
import ratemycourse.usecase.submitreview.SubmitReviewOutputData.Status;

import static org.junit.jupiter.api.Assertions.*;

class SubmitReviewInteractorTest {
    private static final Course COURSE = new Course("CSC207H1", "Software Design", "Arts and Science",
            null, List.of());

    @Test
    void validSubmissionIsNormalizedAndSaved() {
        List<SubmitReviewInputData> saved = new ArrayList<>();
        SubmitReviewInteractor interactor = new SubmitReviewInteractor(code -> Optional.of(COURSE),
                (ReviewSubmissionRepository) saved::add, output -> {
                    assertEquals(Status.SUCCESS, output.status);
                    assertEquals("CSC207H1", output.courseCode);
                });

        interactor.submit(new SubmitReviewInputData(" csc207h1 ", " Fall 2026 ", 5, 3, 4, " Helpful course "));

        assertEquals(1, saved.size());
        assertEquals("CSC207H1", saved.get(0).courseCode);
        assertEquals("Fall 2026", saved.get(0).term);
        assertEquals("Helpful course", saved.get(0).comment);
    }

    @Test
    void rejectsInvalidRatingAndUnknownCourseWithoutSaving() {
        List<SubmitReviewInputData> saved = new ArrayList<>();
        List<Status> statuses = new ArrayList<>();
        SubmitReviewInteractor interactor = new SubmitReviewInteractor(code -> Optional.empty(),
                (ReviewSubmissionRepository) saved::add, output -> statuses.add(output.status));

        interactor.submissionStarted();
        interactor.submit(new SubmitReviewInputData("CSC207H1", "Fall 2026", 6, 3, 4, ""));
        interactor.submit(new SubmitReviewInputData("CSC207H1", "Fall 2026", 5, 3, 4, ""));

        assertTrue(saved.isEmpty());
        assertEquals(Status.SUBMITTING, statuses.get(0));
        assertEquals(Status.INVALID_RATING, statuses.get(1));
        assertEquals(Status.COURSE_NOT_FOUND, statuses.get(2));
    }

    @Test
    void reportsStorageFailure() {
        SubmitReviewInteractor interactor = new SubmitReviewInteractor(code -> Optional.of(COURSE),
                submission -> { throw new DataAccessException("disk unavailable"); }, output -> {
                    assertEquals(Status.STORAGE_FAILURE, output.status);
                    assertEquals("disk unavailable", output.detail);
                });

        interactor.submit(new SubmitReviewInputData("CSC207H1", "Fall 2026", 5, 3, 4, ""));
    }
}
