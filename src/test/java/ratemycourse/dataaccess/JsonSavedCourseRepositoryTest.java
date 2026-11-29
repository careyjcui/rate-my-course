package ratemycourse.dataaccess;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ratemycourse.entity.SavedCourseList;
import ratemycourse.usecase.gateway.DataAccessException;

import static org.junit.jupiter.api.Assertions.*;

class JsonSavedCourseRepositoryTest {
    @TempDir
    Path directory;

    private Path file() {
        return directory.resolve("saved.json");
    }

    @Test
    void missingFileAndAbsentProfileAreEmptyAndAbsentRemovalDoesNotCreateStorage() throws Exception {
        JsonSavedCourseRepository repository = new JsonSavedCourseRepository(file());
        assertEquals("Demo", repository.load(" Demo ").getProfileId());
        assertTrue(repository.load("Demo").getCourseCodes().isEmpty());
        assertFalse(repository.removeIfPresent("Demo", "CSC207H1"));
        assertFalse(Files.exists(file()));
        repository.addIfAbsent("other", "MAT237Y1");
        byte[] original = Files.readAllBytes(file());
        assertTrue(repository.load("new").getCourseCodes().isEmpty());
        assertFalse(repository.removeIfPresent("new", "CSC207H1"));
        assertArrayEquals(original, Files.readAllBytes(file()));
    }

    @Test
    void mutationsPersistThroughFreshInstancesAndPreserveOrderAndOtherProfiles() throws Exception {
        JsonSavedCourseRepository repository = new JsonSavedCourseRepository(file());
        assertTrue(repository.addIfAbsent(" Demo ", " csc207h1 "));
        assertFalse(repository.addIfAbsent("Demo", "CSC207H1"));
        assertTrue(repository.addIfAbsent("Demo", "ab123h"));
        assertTrue(repository.addIfAbsent("other", "MAT237Y1"));
        assertTrue(repository.load("demo").getCourseCodes().isEmpty());
        JsonSavedCourseRepository fresh = new JsonSavedCourseRepository(file());
        assertEquals(List.of("CSC207H1", "AB123H"), fresh.load("Demo").getCourseCodes());
        assertTrue(fresh.removeIfPresent("Demo", "csc207h1"));
        assertFalse(fresh.removeIfPresent("Demo", "CSC207H1"));
        assertTrue(fresh.addIfAbsent("Demo", "CSC207H1"));
        assertEquals(List.of("AB123H", "CSC207H1"), repository.load("Demo").getCourseCodes());
        assertEquals(List.of("MAT237Y1"), repository.load("other").getCourseCodes());
        assertTrue(fresh.removeIfPresent("Demo", "AB123H"));
        assertTrue(fresh.removeIfPresent("Demo", "CSC207H1"));
        assertTrue(repository.load("Demo").getCourseCodes().isEmpty());
        assertEquals(List.of("MAT237Y1"), new JsonSavedCourseRepository(file()).load("other").getCourseCodes());
    }

    @Test
    void profileIdsAreUtf8JsonKeysRatherThanFilePaths() throws Exception {
        String profile = "../Démo/\"\\";
        JsonSavedCourseRepository repository = new JsonSavedCourseRepository(file());
        repository.addIfAbsent(profile, "CSC207H1");
        assertEquals(List.of("CSC207H1"), new JsonSavedCourseRepository(file()).load(profile).getCourseCodes());
        assertOnlyOriginalFileRemains();
    }

    @Test
    void loadedEntitiesAndSnapshotsAreDetached() throws Exception {
        JsonSavedCourseRepository repository = new JsonSavedCourseRepository(file());
        SavedCourseList empty = repository.load("demo");
        empty.add("AB123H");
        assertTrue(repository.load("demo").getCourseCodes().isEmpty());
        repository.addIfAbsent("demo", "CSC207H1");
        SavedCourseList saved = repository.load("demo");
        List<String> snapshot = saved.getCourseCodes();
        saved.remove("CSC207H1");
        saved.add("MAT237Y1");
        assertEquals(List.of("CSC207H1"), snapshot);
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        assertEquals(List.of("CSC207H1"), repository.load("demo").getCourseCodes());
    }

    @Test
    void duplicateSaveAbsentRemovalAndLoadDoNotWrite() throws Exception {
        new JsonSavedCourseRepository(file()).addIfAbsent("demo", "CSC207H1");
        Files.setLastModifiedTime(file(), FileTime.fromMillis(1000));
        FileTime originalTime = Files.getLastModifiedTime(file());
        byte[] original = Files.readAllBytes(file());
        JsonSavedCourseRepository noWrites = new JsonSavedCourseRepository(file(), (source, target) -> {
            fail("A no-op must not replace storage");
        });
        assertFalse(noWrites.addIfAbsent("demo", "csc207h1"));
        assertFalse(noWrites.removeIfPresent("demo", "MAT237Y1"));
        assertFalse(noWrites.removeIfPresent("new", "MAT237Y1"));
        assertEquals(List.of("CSC207H1"), noWrites.load("demo").getCourseCodes());
        assertArrayEquals(original, Files.readAllBytes(file()));
        assertEquals(originalTime, Files.getLastModifiedTime(file()));
        assertOnlyOriginalFileRemains();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "", "not json", "null", "[]", "{}", "{\"schemaVersion\":1}", "{\"profiles\":{}}",
        "{\"schemaVersion\":2,\"profiles\":{}}", "{\"schemaVersion\":\"1\",\"profiles\":{}}",
        "{\"schemaVersion\":1.5,\"profiles\":{}}", "{\"schemaVersion\":true,\"profiles\":{}}",
        "{\"schemaVersion\":1,\"profiles\":null}", "{\"schemaVersion\":1,\"profiles\":[]}",
        "{\"schemaVersion\":1,\"profiles\":{},\"extra\":1}",
        "{\"schemaVersion\":1,\"schemaVersion\":1,\"profiles\":{}}",
        "{\"schemaVersion\":1,\"profiles\":{},\"profiles\":{}}",
        "{\"schemaVersion\":1,\"profiles\":{\"demo\":[],\"demo\":[]}}",
        "{\"schemaVersion\":1,\"profiles\":{\" \":[]}}",
        "{\"schemaVersion\":1,\"profiles\":{\" demo\":[]}}",
        "{\"schemaVersion\":1,\"profiles\":{\"demo\":null}}",
        "{\"schemaVersion\":1,\"profiles\":{\"demo\":{}}}",
        "{\"schemaVersion\":1,\"profiles\":{\"demo\":[null]}}",
        "{\"schemaVersion\":1,\"profiles\":{\"demo\":[207]}}",
        "{\"schemaVersion\":1,\"profiles\":{\"demo\":[\"CSC207\"]}}",
        "{\"schemaVersion\":1,\"profiles\":{\"demo\":[\"csc207h1\"]}}",
        "{\"schemaVersion\":1,\"profiles\":{\"demo\":[\" CSC207H1\"]}}",
        "{\"schemaVersion\":1,\"profiles\":{\"demo\":[\"CSC207H1\",\"CSC207H1\"]}}",
        "{\"schemaVersion\":1,\"profiles\":{\"demo\":[\"CSC207H1\"],\"broken\":[\"bad\"]}}",
        "{\"schemaVersion\":1,\"profiles\":{}} {}",
        "{schemaVersion:1,profiles:{}}", "{\"schemaVersion\":1,/*comment*/\"profiles\":{}}",
        "{\"schemaVersion\":1,\"profiles\":{},}"
    })
    void corruptStorageFailsEveryOperationWithoutOverwritingEvenUnrelatedProfiles(String document) throws Exception {
        Files.writeString(file(), document);
        byte[] original = Files.readAllBytes(file());
        JsonSavedCourseRepository repository = new JsonSavedCourseRepository(file());
        assertThrows(DataAccessException.class, () -> repository.load("demo"));
        assertThrows(DataAccessException.class, () -> repository.addIfAbsent("demo", "CSC207H1"));
        assertThrows(DataAccessException.class, () -> repository.removeIfPresent("demo", "CSC207H1"));
        assertArrayEquals(original, Files.readAllBytes(file()));
        assertOnlyOriginalFileRemains();
    }

    @Test
    void unreadableStorageIsNotTreatedAsMissing() throws Exception {
        Files.createDirectory(file());
        JsonSavedCourseRepository repository = new JsonSavedCourseRepository(file());
        assertThrows(DataAccessException.class, () -> repository.load("demo"));
        assertThrows(DataAccessException.class, () -> repository.addIfAbsent("demo", "CSC207H1"));
        assertThrows(DataAccessException.class, () -> repository.removeIfPresent("demo", "CSC207H1"));
        assertTrue(Files.isDirectory(file()));
    }

    @Test
    void invalidUtf8IsAReadFailure() throws Exception {
        Files.write(file(), new byte[] {(byte) 0xc3, (byte) 0x28});
        assertThrows(DataAccessException.class, () -> new JsonSavedCourseRepository(file()).load("demo"));
    }

    @Test
    void missingParentAllowsEmptyReadButWriteFailsWithoutCreatingDirectories() throws Exception {
        Path nested = directory.resolve("absent").resolve("saved.json");
        JsonSavedCourseRepository repository = new JsonSavedCourseRepository(nested);
        assertTrue(repository.load("demo").getCourseCodes().isEmpty());
        assertThrows(DataAccessException.class, () -> repository.addIfAbsent("demo", "CSC207H1"));
        assertFalse(Files.exists(nested.getParent()));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void failedOrUnsupportedReplacementPreservesOriginalAndCleansTemporaryFile(boolean unsupported) throws Exception {
        JsonSavedCourseRepository originalRepository = new JsonSavedCourseRepository(file());
        originalRepository.addIfAbsent("demo", "CSC207H1");
        originalRepository.addIfAbsent("other", "AB123H");
        byte[] original = Files.readAllBytes(file());
        JsonSavedCourseRepository failing = new JsonSavedCourseRepository(file(), (source, target) -> {
            assertEquals(file().toAbsolutePath(), target);
            assertEquals(target.getParent(), source.getParent());
            assertNotEquals(source, target);
            assertTrue(Files.size(source) > 0);
            assertArrayEquals(original, Files.readAllBytes(target));
            if (unsupported) {
                throw new AtomicMoveNotSupportedException(source.toString(), target.toString(), "test provider");
            }
            throw new IOException("deterministic replacement failure");
        });
        DataAccessException addFailure = assertThrows(DataAccessException.class,
                () -> failing.addIfAbsent("demo", "MAT237Y1"));
        Class<? extends IOException> expectedCause = unsupported ? AtomicMoveNotSupportedException.class : IOException.class;
        assertInstanceOf(expectedCause, addFailure.getCause());
        assertArrayEquals(original, Files.readAllBytes(file()));
        assertOnlyOriginalFileRemains();
        assertThrows(DataAccessException.class, () -> failing.removeIfPresent("demo", "CSC207H1"));
        assertArrayEquals(original, Files.readAllBytes(file()));
        assertEquals(List.of("CSC207H1"), failing.load("demo").getCourseCodes());
        assertEquals(List.of("AB123H"), new JsonSavedCourseRepository(file()).load("other").getCourseCodes());
        assertOnlyOriginalFileRemains();
    }

    @Test
    void failedFirstSaveLeavesMissingStorageAndCleansTemporaryFile() throws Exception {
        JsonSavedCourseRepository failing = new JsonSavedCourseRepository(file(), (source, target) -> {
            throw new IOException("first replacement fails");
        });
        assertThrows(DataAccessException.class, () -> failing.addIfAbsent("demo", "CSC207H1"));
        assertFalse(Files.exists(file()));
        assertTrue(failing.load("demo").getCourseCodes().isEmpty());
        try (Stream<Path> children = Files.list(directory)) {
            assertEquals(0, children.count());
        }
    }

    @Test
    void invalidRequestsLeaveConfirmedStorageUnchanged() throws Exception {
        JsonSavedCourseRepository repository = new JsonSavedCourseRepository(file());
        repository.addIfAbsent("demo", "CSC207H1");
        byte[] original = Files.readAllBytes(file());
        assertThrows(IllegalArgumentException.class, () -> repository.load(" "));
        assertThrows(IllegalArgumentException.class, () -> repository.addIfAbsent(null, "CSC207H1"));
        assertThrows(IllegalArgumentException.class, () -> repository.removeIfPresent("demo", "bad"));
        assertArrayEquals(original, Files.readAllBytes(file()));
    }

    @Test
    void mutationsThroughOneSharedInstanceDoNotLoseUpdatesAndConfirmExactlyOneRemoval() throws Exception {
        JsonSavedCourseRepository repository = new JsonSavedCourseRepository(file());
        ExecutorService executor = Executors.newFixedThreadPool(4);
        try {
            List<Callable<Boolean>> additions = IntStream.range(100, 116)
                    .mapToObj(number -> (Callable<Boolean>) () -> repository.addIfAbsent("demo", "CSC" + number + "H1"))
                    .collect(Collectors.toList());
            for (Future<Boolean> result : executor.invokeAll(additions, 30, TimeUnit.SECONDS)) {
                assertTrue(result.get());
            }
            List<String> confirmed = new JsonSavedCourseRepository(file()).load("demo").getCourseCodes();
            assertEquals(16, confirmed.size());
            for (int number = 100; number < 116; number++) {
                assertTrue(confirmed.contains("CSC" + number + "H1"));
            }
            List<Callable<Boolean>> removals = IntStream.range(0, 12)
                    .mapToObj(number -> (Callable<Boolean>) () -> repository.removeIfPresent("demo", "CSC100H1"))
                    .collect(Collectors.toList());
            int changes = 0;
            for (Future<Boolean> result : executor.invokeAll(removals, 30, TimeUnit.SECONDS)) {
                if (result.get()) {
                    changes++;
                }
            }
            assertEquals(1, changes);
            assertEquals(15, repository.load("demo").getCourseCodes().size());
            assertOnlyOriginalFileRemains();
        } finally {
            executor.shutdownNow();
        }
    }

    private void assertOnlyOriginalFileRemains() throws IOException {
        try (Stream<Path> children = Files.list(directory)) {
            assertEquals(List.of(file()), children.collect(Collectors.toList()));
        }
    }
}
