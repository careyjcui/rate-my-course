package ratemycourse.interfaceadapter.inspectreviews;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ratemycourse.dataaccess.JsonReviewRepository;
import ratemycourse.entity.Review;
import ratemycourse.entity.ReviewDetails;
import ratemycourse.interfaceadapter.inspectreviews.ReviewsViewModel.Status;
import ratemycourse.usecase.compare.ReviewSummary;
import ratemycourse.usecase.inspectreviews.InspectReviewsInteractor;
import ratemycourse.usecase.submitreview.SubmitReviewInputData;

import static org.junit.jupiter.api.Assertions.*;

class ReviewsControllerTest {
    private final ReviewsViewModel model = new ReviewsViewModel();

    @Test
    void anOlderCompletionCannotReplaceTheLatestCourseOrAClearedSelection() {
        List<Runnable> pending = new ArrayList<>();
        List<String> reads = new ArrayList<>();
        ReviewsController input = new ReviewsController(new InspectReviewsInteractor(code -> {
            reads.add(code);
            return List.of(new ReviewDetails(new Review(2, 3, 4), "winter", code, "Alice"));
        }), model, pending::add);
        input.select("CSC207H1");
        input.select("PSY100H1");
        assertEquals(Status.LOADING, model.getState().status);
        pending.get(1).run();
        pending.get(0).run();
        assertEquals(List.of("PSY100H1", "CSC207H1"), reads);
        assertEquals("PSY100H1", model.getState().reviews.get(0).comment);
        input.select("CSC207H1");
        input.select(null);
        pending.get(2).run();
        assertEquals(Status.IDLE, model.getState().status);
    }

    @Test
    void emptyAndUnavailableRemainDistinctAndRecoveryLoadsTheActualRecords(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("reviews.json");
        JsonReviewRepository stored = new JsonReviewRepository(file);
        ReviewsController input = new ReviewsController(new InspectReviewsInteractor(stored), model, Runnable::run);
        input.select("CSC207H1");
        assertEquals(Status.EMPTY, model.getState().status);
        assertEquals(0, model.getState().summary.count);
        Files.writeString(file, "{");
        input.select("CSC207H1");
        assertEquals(Status.UNAVAILABLE, model.getState().status);
        assertNull(model.getState().summary);
        Files.writeString(file, "{\"schemaVersion\":1,\"reviews\":[{\"courseCode\":\"CSC207H1\",\"term\":\"winter\","
                + "\"enjoyment\":3,\"difficulty\":2,\"workload\":1,\"comment\":\"\"}]}");
        stored.saveIfUnique(new SubmitReviewInputData("CSC207H1", "Fall 2026", 5, 4, 3, "Worth taking", "Alex"));
        input.select("CSC207H1");
        ReviewsViewModel.State state = model.getState();
        assertEquals(Status.LOADED, state.status);
        assertEquals(2, state.summary.count);
        ReviewSummary comparison = ReviewSummary.from(stored.findByCourseCode("CSC207H1"));
        assertEquals(comparison.enjoyment, state.summary.enjoyment);
        assertEquals(comparison.difficulty, state.summary.difficulty);
        assertEquals(comparison.workload, state.summary.workload);
        assertEquals("Alex", state.reviews.get(0).profileId);
        assertEquals("fall 2026", state.reviews.get(0).term);
        assertEquals("Worth taking", state.reviews.get(0).comment);
        assertNull(state.reviews.get(1).profileId);
        assertEquals("winter", state.reviews.get(1).term);
        assertEquals("", state.reviews.get(1).comment);
        assertThrows(UnsupportedOperationException.class, state.reviews::clear);
    }
}
