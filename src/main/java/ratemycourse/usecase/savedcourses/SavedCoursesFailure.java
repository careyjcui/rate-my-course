package ratemycourse.usecase.savedcourses;

import java.util.Objects;

/**
 * Immutable output data object describing why a UC4 request could not complete.
 * Preserves the operation and any valid request identity so an output implementation can handle the failure.
 * Carries enum values rather than infrastructure exceptions or UI wording, keeping the use-case contract
 * independent of storage implementations and presentation choices.
 */
public final class SavedCoursesFailure {
    /** Identifies which input-boundary operation failed, including when no valid request identity was available. */
    public enum Operation { SAVE, LOAD, REMOVE }

    /**
     * Failure categories: INVALID_INPUT is a rejected profile/code; UNKNOWN_COURSE is an absent catalog course;
     * CATALOG_FAILURE is a failed lookup or mismatched identity during save; STORAGE_FAILURE is a failed repository operation.
     * Per-item metadata problems during load use metadata statuses instead of failing the whole request.
     */
    public enum Reason { INVALID_INPUT, UNKNOWN_COURSE, CATALOG_FAILURE, STORAGE_FAILURE }

    public final Operation operation;
    public final Reason reason;
    public final String profileId;
    public final String courseCode;

    /**
     * Packages a failure for the output boundary without throwing it or performing any recovery action.
     * Identity values are supplied by the interactor rather than validated by this data object.
     *
     * @param operation save, load, or remove operation that failed
     * @param reason use-case failure category, without an infrastructure exception or message
     * @param profileId normalized profile ID when valid and known; null otherwise
     * @param courseCode canonical course code when valid and known; null for load or an invalid/missing code
     * @throws NullPointerException if the operation or reason is null
     */
    public SavedCoursesFailure(Operation operation, Reason reason, String profileId, String courseCode) {
        this.operation = Objects.requireNonNull(operation);
        this.reason = Objects.requireNonNull(reason);
        this.profileId = profileId;
        this.courseCode = courseCode;
    }
}
