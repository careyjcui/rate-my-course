package ratemycourse.usecase.savedcourses;

/**
 * Immutable output data object describing a confirmed save outcome.
 * Lets the output boundary report either an added reference or a successful duplicate no-op.
 * Uses plain values instead of entities or storage types, leaving presentation decisions to an outer layer.
 */
public final class SaveCourseOutputData {
    public final String profileId;
    public final String courseCode;
    public final boolean added;

    /**
     * Packages an outcome after the interactor confirms completion; this constructor does not save anything.
     * Identity values are stored as supplied, with normalization handled before this point by the interactor.
     *
     * @param profileId trimmed, case-preserving ID of the profile whose save completed
     * @param courseCode canonical full course code involved in the save
     * @param added true if membership was added; false if already present when the save completed
     */
    public SaveCourseOutputData(String profileId, String courseCode, boolean added) {
        this.profileId = profileId;
        this.courseCode = courseCode;
        this.added = added;
    }
}
