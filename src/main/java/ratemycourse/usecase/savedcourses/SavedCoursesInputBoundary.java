package ratemycourse.usecase.savedcourses;

/**
 * Input boundary exposing UC4's three use-case operations to callers outside the use-case layer.
 * Depends only on request data objects, so callers do not need to know the interactor or storage implementation.
 * Expected validation and data-access failures are delivered through the output boundary rather than returned here.
 */
public interface SavedCoursesInputBoundary {
    /**
     * Requests that a course reference be saved for the supplied demo profile.
     * The interactor validates input, checks new courses through the catalog, and asks the repository to persist changes.
     * An already-saved reference is a successful no-op; completion is reported through the output boundary.
     *
     * @param input raw profile ID and full course code; a null request is reported as invalid input
     */
    void save(SaveCourseInputData input);

    /**
     * Requests saved references and optional current metadata for a profile without changing storage.
     * Missing or unavailable metadata remains represented per item; a storage read failure fails the whole request.
     *
     * @param input raw profile ID to load; a null request is reported as invalid input
     */
    void load(LoadSavedCoursesInputData input);

    /**
     * Requests removal of a reference without requiring catalog access.
     * A missing reference is a successful no-op; confirmed completion is reported through the output boundary.
     *
     * @param input raw profile ID and full course code to remove; a null request is reported as invalid input
     */
    void remove(RemoveCourseInputData input);
}
