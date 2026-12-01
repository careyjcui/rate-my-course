package ratemycourse.dataaccess;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import ratemycourse.entity.SavedCourseList;

import static org.junit.jupiter.api.Assertions.*;

class InMemorySavedCourseRepositoryTest {
    @Test
    void newProfilesAreEmptyAndMembershipIsIdempotentOrderedAndCaseSensitiveByProfile() {
        InMemorySavedCourseRepository repository = new InMemorySavedCourseRepository();
        assertTrue(repository.load(" Demo ").getCourseCodes().isEmpty());
        assertEquals("Demo", repository.load(" Demo ").getProfileId());
        assertFalse(repository.removeIfPresent("Demo", "CSC207H1"));
        assertTrue(repository.addIfAbsent(" Demo ", " csc207h1 "));
        assertFalse(repository.addIfAbsent("Demo", "CSC207H1"));
        assertTrue(repository.addIfAbsent("Demo", "AB123H"));
        assertTrue(repository.addIfAbsent("other", "MAT237Y1"));
        assertTrue(repository.load("demo").getCourseCodes().isEmpty());
        assertEquals(List.of("CSC207H1", "AB123H"), repository.load("Demo").getCourseCodes());
        assertTrue(repository.removeIfPresent("Demo", "csc207h1"));
        assertFalse(repository.removeIfPresent("Demo", "CSC207H1"));
        assertEquals(List.of("AB123H"), repository.load("Demo").getCourseCodes());
        assertEquals(List.of("MAT237Y1"), repository.load("other").getCourseCodes());
    }

    @Test
    void loadedStateAndRepositoryInstancesAreIsolated() {
        InMemorySavedCourseRepository repository = new InMemorySavedCourseRepository();
        SavedCourseList empty = repository.load("demo");
        empty.add("AB123H");
        assertTrue(repository.load("demo").getCourseCodes().isEmpty());
        repository.addIfAbsent("demo", "CSC207H1");
        SavedCourseList saved = repository.load("demo");
        saved.remove("CSC207H1");
        assertEquals(List.of("CSC207H1"), repository.load("demo").getCourseCodes());
        assertTrue(new InMemorySavedCourseRepository().load("demo").getCourseCodes().isEmpty());
    }

    @Test
    void invalidRequestsCannotChangeConfirmedState() {
        InMemorySavedCourseRepository repository = new InMemorySavedCourseRepository();
        repository.addIfAbsent("demo", "CSC207H1");
        assertThrows(IllegalArgumentException.class, () -> repository.addIfAbsent(" ", "CSC207H1"));
        assertThrows(IllegalArgumentException.class, () -> repository.removeIfPresent("demo", "bad"));
        assertThrows(IllegalArgumentException.class, () -> repository.load(null));
        assertEquals(List.of("CSC207H1"), repository.load("demo").getCourseCodes());
    }

    @Test
    void concurrentMutationsOnOneInstanceDoNotLoseUpdates() throws Exception {
        InMemorySavedCourseRepository repository = new InMemorySavedCourseRepository();
        ExecutorService executor = Executors.newFixedThreadPool(4);
        try {
            List<Callable<Boolean>> tasks = IntStream.range(100, 120)
                    .mapToObj(number -> (Callable<Boolean>) () -> repository.addIfAbsent("demo", "CSC" + number + "H1"))
                    .collect(Collectors.toList());
            for (Future<Boolean> result : executor.invokeAll(tasks, 10, TimeUnit.SECONDS)) {
                assertTrue(result.get());
            }
            assertEquals(20, repository.load("demo").getCourseCodes().size());
            List<Callable<Boolean>> duplicates = IntStream.range(0, 12)
                    .mapToObj(number -> (Callable<Boolean>) () -> repository.addIfAbsent("demo", "AB123H"))
                    .collect(Collectors.toList());
            int changes = 0;
            for (Future<Boolean> result : executor.invokeAll(duplicates, 10, TimeUnit.SECONDS)) {
                if (result.get()) {
                    changes++;
                }
            }
            assertEquals(1, changes);
        } finally {
            executor.shutdownNow();
        }
    }
}
