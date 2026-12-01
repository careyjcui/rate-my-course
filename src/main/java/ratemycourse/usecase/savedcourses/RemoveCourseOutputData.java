package ratemycourse.usecase.savedcourses;

/**
 * Immutable output data object describing a confirmed removal outcome.
 * Distinguishes a removed reference from a successful request for a reference that was already absent.
 * Uses plain values so the output boundary does not expose entities, DAOs, or presentation-specific text.
 */
public final class RemoveCourseOutputData {
    public final String profileId;
    public final String courseCode;
    public final boolean removed;

    /**
     * Packages an outcome after completion is confirmed; constructing it does not change storage.
     * Identity values are stored as supplied, with normalization handled by the interactor.
     *
     * @param profileId trimmed, case-preserving ID of the profile whose removal completed
     * @param courseCode canonical full course code involved in the removal
     * @param removed true if membership was removed; false if the reference was absent
     */
    public RemoveCourseOutputData(String profileId, String courseCode, boolean removed) {
        this.profileId = profileId;
        this.courseCode = courseCode;
        this.removed = removed;
    }
}
