package ratemycourse.usecase.savedcourses;

/**
 * Immutable input data object carrying the profile and course reference to remove.
 * Crosses the input boundary without performing validation, storage changes, or catalog lookups.
 * Depends only on plain strings so callers do not need an entity or DAO to request removal.
 */
public final class RemoveCourseInputData {
    private final String profileId;
    private final String courseCode;

    /**
     * Packages a removal request without validating or normalizing its values.
     *
     * @param profileId raw demo-profile ID, possibly null or blank
     * @param courseCode raw full course code, possibly null or malformed
     */
    public RemoveCourseInputData(String profileId, String courseCode) {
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
