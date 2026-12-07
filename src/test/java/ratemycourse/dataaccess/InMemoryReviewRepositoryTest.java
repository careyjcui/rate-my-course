package ratemycourse.dataaccess;

import org.junit.jupiter.api.Test;
import ratemycourse.entity.Review;
import ratemycourse.usecase.submitreview.SubmitReviewInputData;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryReviewRepositoryTest {
    @Test
    void submittedReviewsAreAvailableToComparisonContract() throws Exception {
        InMemoryReviewRepository repository = new InMemoryReviewRepository();

        repository.saveIfUnique(new SubmitReviewInputData(" csc207h1 ", "Fall 2026", 5, 3, 4, "Good", "Alice"));

        assertEquals(1, repository.findByCourseCode("CSC207H1").size());
        Review review = repository.findByCourseCode("csc207h1").get(0);
        assertEquals(5, review.enjoyment);
        assertEquals(3, review.difficulty);
        assertEquals(4, review.workload);
    }

    @Test
    void uniquenessUsesProfileCourseAndNormalizedTerm() throws Exception {
        InMemoryReviewRepository repository = new InMemoryReviewRepository();
        SubmitReviewInputData alice = new SubmitReviewInputData("csc207h1", " Fall  2026 ", 5, 3, 4, "", "Alice");

        assertEquals(ratemycourse.usecase.gateway.ReviewSubmissionRepository.SaveResult.SAVED,
                repository.saveIfUnique(alice));
        assertEquals(ratemycourse.usecase.gateway.ReviewSubmissionRepository.SaveResult.DUPLICATE,
                repository.saveIfUnique(new SubmitReviewInputData("CSC207H1", "fall 2026", 1, 1, 1, "", "Alice")));
        assertEquals(ratemycourse.usecase.gateway.ReviewSubmissionRepository.SaveResult.SAVED,
                repository.saveIfUnique(new SubmitReviewInputData("CSC207H1", "Fall 2026", 1, 1, 1, "", "Bob")));
        assertEquals(ratemycourse.usecase.gateway.ReviewSubmissionRepository.SaveResult.SAVED,
                repository.saveIfUnique(new SubmitReviewInputData("CSC207H1", "Winter 2027", 1, 1, 1, "", "Alice")));
        assertEquals(3, repository.findByCourseCode("CSC207H1").size());
    }
}
