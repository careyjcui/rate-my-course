package ratemycourse.dataaccess;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import ratemycourse.entity.Review;
import ratemycourse.usecase.gateway.DataAccessException;
import ratemycourse.usecase.submitreview.SubmitReviewInputData;

import static org.junit.jupiter.api.Assertions.*;

class JsonReviewRepositoryTest {
    private static final String EMPTY = "{\"schemaVersion\":1,\"reviews\":[]}";
    private static final String ROW = "{\"courseCode\":\"CSC207H1\",\"term\":\"Fall 2026\","
            + "\"enjoyment\":5,\"difficulty\":2,\"workload\":3,\"comment\":\"\"}";
    private static final SubmitReviewInputData FIRST = new SubmitReviewInputData(" csc207h1 ", "Fall 2026", 5, 2, 3,
            "Café\n\"design\" & \\testing");
    @TempDir
    Path directory;

    @Test
    void missingStorageStartsEmptyAndFirstSaveCreatesItsParents() throws Exception {
        Path path = directory.resolve("new/student/reviews.json");
        JsonReviewRepository repository = new JsonReviewRepository(path);
        assertTrue(repository.findByCourseCode("CSC207H1").isEmpty());
        assertFalse(Files.exists(path));
        repository.save(FIRST);
        assertEquals(1, new JsonReviewRepository(path).findByCourseCode("CSC207H1").size());
    }

    @Test
    void validEmptyDocumentRemainsEmptyUntilASubmission() throws Exception {
        Path path = directory.resolve("reviews.json");
        Files.writeString(path, EMPTY);
        JsonReviewRepository repository = new JsonReviewRepository(path);
        assertTrue(repository.findByCourseCode("MAT137Y1").isEmpty());
        assertEquals(EMPTY, Files.readString(path));
        repository.save(FIRST);
        assertEquals(1, repository.findByCourseCode("CSC207H1").size());
    }

    @Test
    void independentInstancesPreserveAllFieldsAndGroupReviewsByNormalizedCode() throws Exception {
        Path path = directory.resolve("reviews.json");
        JsonReviewRepository first = new JsonReviewRepository(path);
        JsonReviewRepository second = new JsonReviewRepository(path);
        first.save(FIRST);
        second.save(new SubmitReviewInputData("MAT137Y1", "Winter 2027", 1, 5, 2, ""));
        second.save(new SubmitReviewInputData("CsC207H1", "Fall 2026", 3, 4, 1, "Second response"));

        List<Review> ratings = first.findByCourseCode(" cSc207h1 ");
        assertEquals(2, ratings.size());
        assertRatings(ratings.get(0), 5, 2, 3);
        assertRatings(ratings.get(1), 3, 4, 1);
        JsonReviewRepository restarted = new JsonReviewRepository(path);
        assertEquals(2, restarted.findByCourseCode("CSC207H1").size());
        assertRatings(restarted.findByCourseCode("mat137y1").get(0), 1, 5, 2);
        assertTrue(restarted.findByCourseCode("MAT223H1").isEmpty());

        JsonObject document = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        assertEquals(1, document.get("schemaVersion").getAsInt());
        JsonArray rows = document.getAsJsonArray("reviews");
        assertEquals(3, rows.size());
        assertRow(rows.get(0).getAsJsonObject(), "CSC207H1", "Fall 2026", FIRST.comment, 5, 2, 3);
        assertRow(rows.get(1).getAsJsonObject(), "MAT137Y1", "Winter 2027", "", 1, 5, 2);
        assertRow(rows.get(2).getAsJsonObject(), "CSC207H1", "Fall 2026", "Second response", 3, 4, 1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "{broken", "null", "[]", "{}", "{\"schemaVersion\":2,\"reviews\":[]}",
        "{\"schemaVersion\":1,\"reviews\":null}", "{\"schemaVersion\":1,\"reviews\":[],\"reviews\":[]}",
        "{\"schemaVersion\":1,\"reviews\":[],\"other\":1}", "{\"schemaVersion\":1,\"reviews\":[", EMPTY + " {}"})
    void damagedOrUnsupportedDocumentCannotBeReadOrReplaced(String document) throws Exception {
        assertRejected(document);
    }

    @ParameterizedTest
    @MethodSource("invalidRows")
    void invalidFieldsInALaterRowProtectTheWholeFile(String row) throws Exception {
        assertRejected("{\"schemaVersion\":1,\"reviews\":[" + ROW + "," + row + "]}");
    }

    private static Stream<String> invalidRows() {
        return Stream.of(ROW.replace("\"enjoyment\":5", "\"enjoyment\":6"),
                ROW.replace("\"difficulty\":2", "\"difficulty\":1.5"), ROW.replace("\"workload\":3", "\"workload\":\"3\""),
                ROW.replace("\"comment\":\"\"", "\"comment\":false"), ROW.replace("Fall 2026", " "),
                ROW.replace("CSC207H1", "invalid"), ROW.replace(",\"comment\":\"\"", ""),
                ROW.replace("\"comment\":", "\"comment\":\"first\",\"comment\":"),
                ROW.replace("\"courseCode\":", "\"authorId\":\"unknown\",\"courseCode\":"));
    }

    @Test
    void invalidUtf8IsPreservedAndADirectoryCannotMasqueradeAsEmptyStorage() throws Exception {
        Path path = directory.resolve("reviews.json");
        byte[] invalid = {(byte) 0xc3, 0x28};
        Files.write(path, invalid);
        JsonReviewRepository repository = new JsonReviewRepository(path);
        assertThrows(DataAccessException.class, () -> repository.save(FIRST));
        assertArrayEquals(invalid, Files.readAllBytes(path));

        JsonReviewRepository wrongPath = new JsonReviewRepository(directory);
        assertThrows(DataAccessException.class, () -> wrongPath.findByCourseCode("CSC207H1"));
        // Keep the lock and every test artifact inside the temporary directory.
        Files.createDirectory(directory.resolve("folder"));
        assertThrows(DataAccessException.class, () -> new JsonReviewRepository(directory.resolve("folder")).save(FIRST));
        assertThrows(DataAccessException.class, () -> new JsonReviewRepository(path.resolve("child.json")).save(FIRST));
    }

    @Test
    void failedUtf8WritePreservesEveryOriginalByteAndAllowsRetry() throws Exception {
        Path path = directory.resolve("reviews.json");
        JsonReviewRepository repository = new JsonReviewRepository(path);
        repository.save(FIRST);
        byte[] original = Files.readAllBytes(path);
        // An unpaired surrogate cannot be written by the UTF-8 encoder, even on a writable filesystem.
        SubmitReviewInputData unencodable = new SubmitReviewInputData("MAT137Y1", "Fall 2026", 1, 2, 3, "\uD800");
        assertThrows(DataAccessException.class, () -> repository.save(unencodable));
        assertArrayEquals(original, Files.readAllBytes(path));
        try (Stream<Path> children = Files.list(directory)) {
            assertFalse(children.anyMatch(child -> child.toString().endsWith(".tmp")));
        }
        assertTrue(new JsonReviewRepository(path).findByCourseCode("MAT137Y1").isEmpty());
        repository.save(new SubmitReviewInputData("MAT137Y1", "Fall 2026", 1, 2, 3, "Retry"));
        assertEquals(1, repository.findByCourseCode("MAT137Y1").size());
        assertEquals(1, repository.findByCourseCode("CSC207H1").size());
    }

    @Test
    void concurrentWritersKeepEveryConfirmedSubmission() throws Exception {
        Path path = directory.resolve("reviews.json");
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            List<Callable<Void>> saves = new ArrayList<>();
            for (int index = 0; index < 12; index++) {
                String comment = "Review " + index;
                saves.add(() -> {
                    new JsonReviewRepository(path).save(new SubmitReviewInputData("CSC207H1", "Fall 2026", 1, 2, 3, comment));
                    return null;
                });
            }
            for (Future<Void> save : pool.invokeAll(saves, 10, TimeUnit.SECONDS)) {
                save.get();
            }
            JsonArray rows = JsonParser.parseString(Files.readString(path)).getAsJsonObject().getAsJsonArray("reviews");
            assertEquals(saves.size(), rows.size());
            assertEquals(saves.size(), rows.asList().stream().map(row -> row.getAsJsonObject().get("comment").getAsString())
                    .collect(Collectors.toSet()).size());
        } finally {
            pool.shutdownNow();
        }
    }

    private void assertRejected(String document) throws Exception {
        Path path = directory.resolve("reviews.json");
        Files.writeString(path, document);
        byte[] original = Files.readAllBytes(path);
        JsonReviewRepository repository = new JsonReviewRepository(path);
        assertThrows(DataAccessException.class, () -> repository.findByCourseCode("CSC207H1"));
        assertThrows(DataAccessException.class, () -> repository.save(FIRST));
        assertArrayEquals(original, Files.readAllBytes(path));
    }

    private static void assertRatings(Review review, int enjoyment, int difficulty, int workload) {
        assertEquals(enjoyment, review.enjoyment);
        assertEquals(difficulty, review.difficulty);
        assertEquals(workload, review.workload);
    }

    private static void assertRow(JsonObject row, String code, String term, String comment, int enjoyment, int difficulty, int workload) {
        assertEquals(code, row.get("courseCode").getAsString());
        assertEquals(term, row.get("term").getAsString());
        assertEquals(comment, row.get("comment").getAsString());
        assertEquals(enjoyment, row.get("enjoyment").getAsInt());
        assertEquals(difficulty, row.get("difficulty").getAsInt());
        assertEquals(workload, row.get("workload").getAsInt());
    }
}
