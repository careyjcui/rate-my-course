package ratemycourse.usecase.submitreview;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import ratemycourse.entity.Course;
import ratemycourse.usecase.gateway.DataAccessException;
import ratemycourse.usecase.gateway.ReviewSubmissionRepository;

import static org.junit.jupiter.api.Assertions.*;

class SubmitReviewInteractorTest {
    private static final Course COURSE = new Course("CSC207H1", "Software Design", "Arts and Science",
            null, List.of());

    @Test
    void validSubmissionIsNormalizedAndSaved() {
        List<SubmitReviewInputData> saved = new ArrayList<>();
        SubmitReviewInteractor interactor = new SubmitReviewInteractor(code -> Optional.of(COURSE),
                (ReviewSubmissionRepository) saved::add, output -> {
                    assertTrue(output.success);
                    assertEquals("Review submitted for CSC207H1.", output.message);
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
        List<String> messages = new ArrayList<>();
        SubmitReviewInteractor interactor = new SubmitReviewInteractor(code -> Optional.empty(),
                (ReviewSubmissionRepository) saved::add, output -> messages.add(output.message));

        interactor.submit(new SubmitReviewInputData("CSC207H1", "Fall 2026", 6, 3, 4, ""));
        interactor.submit(new SubmitReviewInputData("CSC207H1", "Fall 2026", 5, 3, 4, ""));

        assertTrue(saved.isEmpty());
        assertTrue(messages.get(0).contains("between 1 and 5"));
        assertTrue(messages.get(1).contains("not found"));
    }

    @Test
    void reportsStorageFailure() {
        SubmitReviewInteractor interactor = new SubmitReviewInteractor(code -> Optional.of(COURSE),
                submission -> { throw new DataAccessException("disk unavailable"); }, output -> {
                    assertFalse(output.success);
                    assertTrue(output.message.contains("disk unavailable"));
                });

        interactor.submit(new SubmitReviewInputData("CSC207H1", "Fall 2026", 5, 3, 4, ""));
    }
}
