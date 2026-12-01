package ratemycourse.usecase.savedcourses;

import java.util.List;

/**
 * Immutable output data object containing one profile's saved references and current metadata statuses.
 * Carries ordered {@link SavedCourseItemData} values across the output boundary without exposing entities.
 * Copies the list so later changes to the interactor's working collection cannot change an emitted result.
 */
public final class LoadSavedCoursesOutputData {
    public final String profileId;
    public final List<SavedCourseItemData> items;

    /**
     * Creates a result with an unmodifiable snapshot of the supplied items in their existing order.
     * Does not read storage or retrieve metadata itself.
     *
     * @param profileId trimmed, case-preserving ID of the profile whose references were loaded
     * @param items saved-reference items in saved order; an empty list is a successful empty load
     * @throws NullPointerException if the item list or any item is null
     */
    public LoadSavedCoursesOutputData(String profileId, List<SavedCourseItemData> items) {
        this.profileId = profileId;
        this.items = List.copyOf(items);
    }
}
