package ratemycourse.usecase.savedcourses;

/**
 * Output boundary through which the UC4 interactor reports completed requests.
 * Owned by the use-case layer and implemented by an outer-layer recipient or a recording test double.
 * Depends only on plain output data so the interactor needs no concrete presenter, view, or UI framework.
 * Each handled request selects one success method or the failure method; these methods do not perform storage work.
 */
public interface SavedCoursesOutputBoundary {
    /**
     * Receives a confirmed save outcome, including a duplicate-reference no-op.
     *
     * @param output profile, canonical course code, and whether the save added membership
     */
    void presentSave(SaveCourseOutputData output);

    /**
     * Receives an ordered snapshot after a successful storage load, even when some metadata is unavailable.
     *
     * @param output profile and immutable saved-reference items; the item list may be empty
     */
    void presentLoad(LoadSavedCoursesOutputData output);

    /**
     * Receives a confirmed removal outcome, including an absent-reference no-op.
     *
     * @param output profile, canonical course code, and whether membership was removed
     */
    void presentRemove(RemoveCourseOutputData output);

    /**
     * Receives an overall request failure instead of a success outcome.
     * Metadata lookup problems within a successful load are represented on its items instead.
     *
     * @param failure operation, reason, and any valid profile/course identity known to the interactor
     */
    void presentFailure(SavedCoursesFailure failure);
}
