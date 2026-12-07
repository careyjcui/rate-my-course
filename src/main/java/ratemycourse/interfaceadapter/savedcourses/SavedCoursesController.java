package ratemycourse.interfaceadapter.savedcourses;

import java.util.Objects;
import ratemycourse.usecase.savedcourses.LoadSavedCoursesInputData;
import ratemycourse.usecase.savedcourses.RemoveCourseInputData;
import ratemycourse.usecase.savedcourses.SaveCourseInputData;
import ratemycourse.usecase.savedcourses.SavedCoursesInputBoundary;

/** Packages UI requests; validation and membership rules remain in the interactor. */
public final class SavedCoursesController {
    private final SavedCoursesInputBoundary input;
    private final ratemycourse.profile.ActiveProfile activeProfile;
    private final String fixedProfileId;
    private final Runnable unexpectedFailure;

    public SavedCoursesController(SavedCoursesInputBoundary input, String profileId, Runnable unexpectedFailure) {
        this.input = Objects.requireNonNull(input);
        this.activeProfile = null;
        this.fixedProfileId = profileId;
        this.unexpectedFailure = Objects.requireNonNull(unexpectedFailure);
    }

    public SavedCoursesController(SavedCoursesInputBoundary input, ratemycourse.profile.ActiveProfile activeProfile,
            Runnable unexpectedFailure) {
        this.input = Objects.requireNonNull(input);
        this.activeProfile = Objects.requireNonNull(activeProfile);
        this.fixedProfileId = null;
        this.unexpectedFailure = Objects.requireNonNull(unexpectedFailure);
    }

    public void save(String code) {
        save(code, profileId());
    }

    public String getActiveProfileId() {
        return profileId();
    }

    public void save(String code, String profileId) {
        input.save(new SaveCourseInputData(profileId, code));
    }

    public void load() {
        load(profileId());
    }

    public void load(String profileId) {
        input.load(new LoadSavedCoursesInputData(profileId));
    }

    public void remove(String code) {
        remove(code, profileId());
    }

    public void remove(String code, String profileId) {
        input.remove(new RemoveCourseInputData(profileId, code));
    }

    private String profileId() {
        return activeProfile == null ? fixedProfileId : activeProfile.getId();
    }

    public void reportUnexpectedFailure() {
        unexpectedFailure.run();
    }
}
