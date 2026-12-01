package ratemycourse.usecase.gateway;

import ratemycourse.entity.SavedCourseList;

/**
 * Data-access interface owned by the use-case layer for storing saved course references.
 * Lets the interactor use either an in-memory or file DAO without depending on storage details.
 * The {@link SavedCourseList} entity supplies profile identity and ordered membership rules;
 * catalog existence checks remain the interactor's responsibility.
 *
 * <p>Callers supply valid profile IDs and complete course codes. Loads are detached from stored state.
 * Mutations must serialize their complete read/change/store operation within one repository instance.
 * This contract does not promise coordination across separate instances or processes.
 */
public interface SavedCourseRepository {
    /**
     * Reads confirmed references for exactly one profile without changing storage.
     * A missing profile is a successful empty list; a failed read must not be reported as empty success.
     *
     * @param profileId valid demo-profile ID whose references are needed
     * @return nonnull, detached entity for that profile; editing it cannot change stored membership
     * @throws DataAccessException if storage cannot be read or its data is invalid
     */
    SavedCourseList load(String profileId) throws DataAccessException;

    /**
     * Stores a reference if absent, preserving existing order and other profiles.
     * Returns only after storage confirms completion; an already-present reference requires no write.
     *
     * @param profileId valid demo-profile ID that owns the reference
     * @param courseCode valid full course code to save; this method does not check catalog existence
     * @return true if the reference was added; false for a confirmed already-present no-op
     * @throws DataAccessException if the required read or persistence cannot complete
     */
    boolean addIfAbsent(String profileId, String courseCode) throws DataAccessException;

    /**
     * Removes a stored reference if present, preserving other references and profiles.
     * Requires no catalog access, so obsolete courses can still be removed. An absent reference requires no write.
     *
     * @param profileId valid demo-profile ID that owns the reference
     * @param courseCode valid full course code to remove
     * @return true if removal was confirmed in storage; false for a confirmed absent-reference no-op
     * @throws DataAccessException if the required read or persistence cannot complete
     */
    boolean removeIfPresent(String profileId, String courseCode) throws DataAccessException;
}
