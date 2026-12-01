package ratemycourse.dataaccess;

import org.junit.jupiter.api.Test;
import ratemycourse.entity.Review;
import ratemycourse.usecase.submitreview.SubmitReviewInputData;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryReviewRepositoryTest {
    @Test
    void submittedReviewsAreAvailableToComparisonContract() throws Exception {
        InMemoryReviewRepository repository = new InMemoryReviewRepository();

        repository.save(new SubmitReviewInputData(" csc207h1 ", "Fall 2026", 5, 3, 4, "Good"));

        assertEquals(1, repository.findByCourseCode("CSC207H1").size());
        Review review = repository.findByCourseCode("csc207h1").get(0);
        assertEquals(5, review.enjoyment);
        assertEquals(3, review.difficulty);
        assertEquals(4, review.workload);
    }
}
