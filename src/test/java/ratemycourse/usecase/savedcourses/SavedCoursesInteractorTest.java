package ratemycourse.usecase.savedcourses;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import ratemycourse.dataaccess.InMemorySavedCourseRepository;
import ratemycourse.entity.Course;
import ratemycourse.entity.SavedCourseList;
import ratemycourse.usecase.gateway.CourseCatalog;
import ratemycourse.usecase.gateway.DataAccessException;
import ratemycourse.usecase.gateway.SavedCourseRepository;
import ratemycourse.usecase.savedcourses.SavedCourseItemData.MetadataStatus;
import ratemycourse.usecase.savedcourses.SavedCoursesFailure.Operation;
import ratemycourse.usecase.savedcourses.SavedCoursesFailure.Reason;

import static org.junit.jupiter.api.Assertions.*;

class SavedCoursesInteractorTest {
    private final RecordingRepository repository = new RecordingRepository();
    private final RecordingOutput output = new RecordingOutput();
    private final List<String> lookups = new ArrayList<>();
    private final CourseCatalog available = code -> {
        lookups.add(code);
        return Optional.of(course(code, "Software Design"));
    };
    private final SavedCoursesInputBoundary interactor = new SavedCoursesInteractor(repository, available, output);

    @Test
    void savesCanonicalCodeForExplicitProfileAndPublishesConfirmedOutcome() {
        interactor.save(new SaveCourseInputData(" Demo-A ", " csc207h1 "));
        SaveCourseOutputData result = output.only(SaveCourseOutputData.class);
        assertEquals("Demo-A", result.profileId);
        assertEquals("CSC207H1", result.courseCode);
        assertTrue(result.added);
        assertEquals(List.of("CSC207H1"), lookups);
        assertEquals(List.of("CSC207H1"), repository.state.load("Demo-A").getCourseCodes());
        assertTrue(repository.state.load("demo-a").getCourseCodes().isEmpty());
        assertEquals(1, repository.loads);
        assertEquals(1, repository.adds);
    }

    @Test
    void acceptsFullCodeWithoutCampusDigit() {
        interactor.save(new SaveCourseInputData("demo", " ab123h "));
        assertEquals("AB123H", output.only(SaveCourseOutputData.class).courseCode);
    }

    @Test
    void duplicateSaveSkipsCatalogAndMutation() {
        repository.state.addIfAbsent("demo", "CSC207H1");
        interactor.save(new SaveCourseInputData("demo", "csc207h1"));
        assertFalse(output.only(SaveCourseOutputData.class).added);
        assertEquals(1, repository.loads);
        assertEquals(0, repository.adds);
        assertTrue(lookups.isEmpty());
    }

    @Test
    void publishesActualAddResultWhenMembershipChangesAfterPreliminaryRead() {
        CourseCatalog interveningSave = code -> {
            repository.state.addIfAbsent("demo", code);
            return available.findByCode(code);
        };
        new SavedCoursesInteractor(repository, interveningSave, output).save(new SaveCourseInputData("demo", "CSC207H1"));
        assertFalse(output.only(SaveCourseOutputData.class).added);
        assertEquals(1, repository.adds);
        assertEquals(List.of("CSC207H1"), repository.state.load("demo").getCourseCodes());
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    void nullRequestsFailBeforeAccess(Operation operation) {
        switch (operation) {
            case SAVE:
                interactor.save(null);
                break;
            case LOAD:
                interactor.load(null);
                break;
            case REMOVE:
                interactor.remove(null);
                break;
            default:
                fail("Unexpected operation");
        }
        assertFailure(operation, Reason.INVALID_INPUT, null, null);
        assertNoAccess();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\n\t"})
    void invalidProfilesFailEveryOperationWithoutAccess(String profile) {
        for (Operation operation : Operation.values()) {
            execute(operation, profile, "CSC207H1");
            assertFailure(operation, Reason.INVALID_INPUT, null, operation == Operation.LOAD ? null : "CSC207H1");
            output.outcomes.clear();
        }
        assertNoAccess();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "CSC207", "CSC 207H1", "CSC207H1/", "ABCDEF207H1"})
    void invalidCodesFailSaveAndRemoveWithoutAccess(String code) {
        for (Operation operation : List.of(Operation.SAVE, Operation.REMOVE)) {
            execute(operation, " demo ", code);
            assertFailure(operation, Reason.INVALID_INPUT, "demo", null);
            output.outcomes.clear();
        }
        assertNoAccess();
    }

    @Test
    void absentCatalogCourseFailsSaveWithoutMutation() {
        new SavedCoursesInteractor(repository, code -> Optional.empty(), output)
                .save(new SaveCourseInputData("demo", "CSC207H1"));
        assertFailure(Operation.SAVE, Reason.UNKNOWN_COURSE, "demo", "CSC207H1");
        assertEquals(0, repository.adds);
        assertTrue(repository.state.load("demo").getCourseCodes().isEmpty());
    }

    @Test
    void failedCatalogLookupHasDistinctFailureAndDoesNotMutate() {
        new SavedCoursesInteractor(repository, code -> {
            throw new DataAccessException("offline");
        }, output).save(new SaveCourseInputData("demo", "CSC207H1"));
        assertFailure(Operation.SAVE, Reason.CATALOG_FAILURE, "demo", "CSC207H1");
        assertEquals(0, repository.adds);
        assertTrue(repository.state.load("demo").getCourseCodes().isEmpty());
    }

    @Test
    void mismatchedCatalogIdentityCannotAuthorizeSaving() {
        new SavedCoursesInteractor(repository, code -> Optional.of(course("MAT237Y1", "Wrong course")), output)
                .save(new SaveCourseInputData("demo", "CSC207H1"));
        assertFailure(Operation.SAVE, Reason.CATALOG_FAILURE, "demo", "CSC207H1");
        assertEquals(0, repository.adds);
    }

    @ParameterizedTest
    @EnumSource(value = Operation.class, names = {"SAVE", "LOAD"})
    void storageReadFailureStopsBeforeLookupAndWrite(Operation operation) {
        repository.failRead = true;
        execute(operation, "demo", "CSC207H1");
        assertFailure(operation, Reason.STORAGE_FAILURE, "demo", operation == Operation.SAVE ? "CSC207H1" : null);
        assertEquals(0, repository.adds);
        assertEquals(0, repository.removes);
        assertTrue(lookups.isEmpty());
    }

    @ParameterizedTest
    @EnumSource(value = Operation.class, names = {"SAVE", "REMOVE"})
    void failedMutationPublishesNoSuccessAndPreservesConfirmedState(Operation operation) {
        repository.state.addIfAbsent("demo", "MAT237Y1");
        repository.failMutation = true;
        execute(operation, "demo", operation == Operation.SAVE ? "CSC207H1" : "MAT237Y1");
        assertFailure(operation, Reason.STORAGE_FAILURE, "demo", operation == Operation.SAVE ? "CSC207H1" : "MAT237Y1");
        assertEquals(List.of("MAT237Y1"), repository.state.load("demo").getCourseCodes());
        if (operation == Operation.SAVE) {
            assertEquals(List.of("MAT237Y1"), repository.lastLoaded.getCourseCodes());
        } else {
            assertTrue(lookups.isEmpty());
            assertEquals(0, repository.loads);
        }
    }

    @Test
    void emptyLoadNeedsNoMetadataLookupOrMutation() {
        interactor.load(new LoadSavedCoursesInputData(" demo "));
        LoadSavedCoursesOutputData result = output.only(LoadSavedCoursesOutputData.class);
        assertEquals("demo", result.profileId);
        assertTrue(result.items.isEmpty());
        assertTrue(lookups.isEmpty());
        assertEquals(0, repository.adds + repository.removes);
    }

    @Test
    void loadPreservesOrderAndAllReferencesAcrossMissingUnusableAndFailedMetadata() {
        List<String> codes = List.of("CSC207H1", "MAT237Y1", "AB123H", "CIV100H1", "APS111H1", "PHY131H1", "CHM135H1");
        codes.forEach(code -> repository.state.addIfAbsent("demo", code));
        CourseCatalog mixed = code -> {
            lookups.add(code);
            switch (code) {
                case "CSC207H1":
                    return Optional.of(course("csc207h1", "Current title"));
                case "MAT237Y1":
                    return Optional.empty();
                case "AB123H":
                    throw new DataAccessException("offline");
                case "CIV100H1":
                    return Optional.of(course(code, " \t"));
                case "APS111H1":
                    return Optional.of(course(code, null));
                case "PHY131H1":
                    return Optional.of(course("CSC207H1", "Wrong identity"));
                default:
                    return Optional.of(course(null, "Missing identity"));
            }
        };
        new SavedCoursesInteractor(repository, mixed, output).load(new LoadSavedCoursesInputData("demo"));
        LoadSavedCoursesOutputData result = output.only(LoadSavedCoursesOutputData.class);
        assertEquals(codes, lookups);
        assertEquals(codes.size(), result.items.size());
        for (int index = 0; index < codes.size(); index++) {
            SavedCourseItemData item = result.items.get(index);
            assertEquals(codes.get(index), item.courseCode);
            if (index == 0) {
                assertEquals(MetadataStatus.AVAILABLE, item.metadataStatus);
                assertEquals(Optional.of("Current title"), item.title);
            } else {
                assertEquals(index == 1 ? MetadataStatus.NOT_FOUND : MetadataStatus.UNAVAILABLE, item.metadataStatus);
                assertTrue(item.title.isEmpty());
            }
        }
        assertThrows(UnsupportedOperationException.class, result.items::clear);
        assertEquals(codes, repository.state.load("demo").getCourseCodes());
        assertEquals(0, repository.adds + repository.removes);
    }

    @Test
    void removeDoesNotReadOrConsultCatalogAndIsIdempotent() {
        repository.state.addIfAbsent("Demo", "AB123H");
        repository.failRead = true;
        interactor.remove(new RemoveCourseInputData(" Demo ", " ab123h "));
        RemoveCourseOutputData result = output.only(RemoveCourseOutputData.class);
        assertTrue(result.removed);
        assertEquals("Demo", result.profileId);
        assertEquals("AB123H", result.courseCode);
        assertTrue(repository.state.load("Demo").getCourseCodes().isEmpty());
        output.outcomes.clear();
        interactor.remove(new RemoveCourseInputData("Demo", "AB123H"));
        assertFalse(output.only(RemoveCourseOutputData.class).removed);
        assertEquals(0, repository.loads);
        assertTrue(lookups.isEmpty());
    }

    @Test
    void loadOutputCopiesSourceAndMetadataOutputEnforcesItsInvariant() {
        SavedCourseItemData availableItem = new SavedCourseItemData("CSC207H1", Optional.of("Design"), MetadataStatus.AVAILABLE);
        List<SavedCourseItemData> items = new ArrayList<>(List.of(availableItem));
        LoadSavedCoursesOutputData result = new LoadSavedCoursesOutputData("demo", items);
        items.clear();
        assertEquals(List.of(availableItem), result.items);
        assertThrows(UnsupportedOperationException.class, result.items::clear);
        assertThrows(IllegalArgumentException.class,
                () -> new SavedCourseItemData("CSC207H1", Optional.empty(), MetadataStatus.AVAILABLE));
        assertThrows(IllegalArgumentException.class,
                () -> new SavedCourseItemData("CSC207H1", Optional.of(" "), MetadataStatus.AVAILABLE));
        for (MetadataStatus status : List.of(MetadataStatus.NOT_FOUND, MetadataStatus.UNAVAILABLE)) {
            assertThrows(IllegalArgumentException.class,
                    () -> new SavedCourseItemData("CSC207H1", Optional.of("Design"), status));
        }
    }

    private void execute(Operation operation, String profile, String code) {
        switch (operation) {
            case SAVE:
                interactor.save(new SaveCourseInputData(profile, code));
                break;
            case LOAD:
                interactor.load(new LoadSavedCoursesInputData(profile));
                break;
            case REMOVE:
                interactor.remove(new RemoveCourseInputData(profile, code));
                break;
            default:
                fail("Unexpected operation");
        }
    }

    private void assertFailure(Operation operation, Reason reason, String profile, String code) {
        SavedCoursesFailure failure = output.only(SavedCoursesFailure.class);
        assertEquals(operation, failure.operation);
        assertEquals(reason, failure.reason);
        assertEquals(profile, failure.profileId);
        assertEquals(code, failure.courseCode);
    }

    private void assertNoAccess() {
        assertEquals(0, repository.loads + repository.adds + repository.removes);
        assertTrue(lookups.isEmpty());
    }

    private static Course course(String code, String title) {
        return new Course(code, title, "", null, List.of());
    }

    private static final class RecordingRepository implements SavedCourseRepository {
        private final InMemorySavedCourseRepository state = new InMemorySavedCourseRepository();
        private boolean failRead;
        private boolean failMutation;
        private int loads;
        private int adds;
        private int removes;
        private SavedCourseList lastLoaded;

        @Override
        public SavedCourseList load(String profile) throws DataAccessException {
            loads++;
            if (failRead) {
                throw new DataAccessException("read unavailable");
            }
            lastLoaded = state.load(profile);
            return lastLoaded;
        }

        @Override
        public boolean addIfAbsent(String profile, String code) throws DataAccessException {
            adds++;
            if (failMutation) {
                throw new DataAccessException("write unavailable");
            }
            return state.addIfAbsent(profile, code);
        }

        @Override
        public boolean removeIfPresent(String profile, String code) throws DataAccessException {
            removes++;
            if (failMutation) {
                throw new DataAccessException("write unavailable");
            }
            return state.removeIfPresent(profile, code);
        }
    }

    private static final class RecordingOutput implements SavedCoursesOutputBoundary {
        private final List<Object> outcomes = new ArrayList<>();

        public void presentSave(SaveCourseOutputData result) {
            outcomes.add(result);
        }

        public void presentLoad(LoadSavedCoursesOutputData result) {
            outcomes.add(result);
        }

        public void presentRemove(RemoveCourseOutputData result) {
            outcomes.add(result);
        }

        public void presentFailure(SavedCoursesFailure failure) {
            outcomes.add(failure);
        }

        private <T> T only(Class<T> type) {
            assertEquals(1, outcomes.size(), "Each request must publish exactly one outcome");
            return assertInstanceOf(type, outcomes.get(0));
        }
    }
}
