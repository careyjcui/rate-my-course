package ratemycourse.usecase.savedcourses;

/**
 * Immutable input data object identifying the demo profile whose references should be loaded.
 * Crosses the input boundary without choosing a global active profile.
 * Has no external dependencies; validation and data access belong to the interactor.
 */
public final class LoadSavedCoursesInputData {
    private final String profileId;

    /**
     * Packages a load request without validating or normalizing the ID.
     *
     * @param profileId raw demo-profile ID, possibly null or blank
     */
    public LoadSavedCoursesInputData(String profileId) {
        this.profileId = profileId;
    }

    /**
     * @return the profile ID exactly as supplied, including null
     */
    public String getProfileId() {
        return profileId;
    }
}
