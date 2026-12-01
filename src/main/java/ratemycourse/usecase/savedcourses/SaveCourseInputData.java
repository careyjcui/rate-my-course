package ratemycourse.usecase.savedcourses;

/**
 * Immutable input data object carrying a save request across the input boundary.
 * Holds raw values so the interactor can report invalid input through the output boundary.
 * Has no storage, catalog, or UI dependencies; it carries intent without performing the operation.
 */
public final class SaveCourseInputData {
    private final String profileId;
    private final String courseCode;

    /**
     * Packages a request without validating or normalizing its values.
     *
     * @param profileId raw demo-profile ID, possibly null or blank
     * @param courseCode raw full course code, possibly null or malformed
     */
    public SaveCourseInputData(String profileId, String courseCode) {
        this.profileId = profileId;
        this.courseCode = courseCode;
    }

    /**
     * @return the profile ID exactly as supplied, including null
     */
    public String getProfileId() {
        return profileId;
    }

    /**
     * @return the course code exactly as supplied, including null
     */
    public String getCourseCode() {
        return courseCode;
    }
}
