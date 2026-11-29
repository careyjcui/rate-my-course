package ratemycourse.dataaccess;

import java.util.HashMap;
import java.util.Map;
import ratemycourse.entity.SavedCourseList;
import ratemycourse.usecase.gateway.SavedCourseRepository;

/**
 * Concrete DAO implementing the use-case repository interface with an instance-owned map.
 * Useful for tests or temporary sessions: creating an instance starts empty, and data is lost with that instance.
 * Delegates membership rules to {@link SavedCourseList} and returns copies to protect confirmed stored state.
 *
 * <p>Complete operations are synchronized on this repository instance. Separate instances have independent data;
 * synchronization does not extend to detached entities returned to callers. No files or catalog calls are involved.
 */
public final class InMemorySavedCourseRepository implements SavedCourseRepository {
    private final Map<String, SavedCourseList> profiles = new HashMap<>();

    /**
     * Reads a profile's references into a new entity without changing the stored map.
     *
     * @param profileId nonblank demo-profile ID; surrounding whitespace is removed and case is preserved
     * @return detached membership for that profile, empty if the profile is new
     * @throws IllegalArgumentException if the profile ID is null or blank
     */
    @Override
    public synchronized SavedCourseList load(String profileId) {
        String profile = SavedCourseList.normalizeProfileId(profileId);
        SavedCourseList saved = profiles.get(profile);
        return saved == null ? new SavedCourseList(profile) : new SavedCourseList(profile, saved.getCourseCodes());
    }

    /**
     * Adds a reference to a detached candidate and replaces the stored entry only when membership changes.
     * Completion confirms the change in memory only, not durable persistence.
     *
     * @param profileId nonblank demo-profile ID that owns the reference
     * @param courseCode complete course code to normalize and add; catalog existence is not checked
     * @return true if added; false if already saved
     * @throws IllegalArgumentException if the profile ID or course-code format is invalid
     */
    @Override
    public synchronized boolean addIfAbsent(String profileId, String courseCode) {
        SavedCourseList candidate = load(profileId);
        boolean added = candidate.add(courseCode);
        if (added) {
            profiles.put(candidate.getProfileId(), candidate);
        }
        return added;
    }

    /**
     * Removes a reference from a detached candidate and updates the stored entry only if it was present.
     * Does not need catalog metadata, including when a course no longer exists.
     *
     * @param profileId nonblank demo-profile ID that owns the reference
     * @param courseCode complete course code to normalize and remove
     * @return true if removed from memory; false if absent
     * @throws IllegalArgumentException if the profile ID or course-code format is invalid
     */
    @Override
    public synchronized boolean removeIfPresent(String profileId, String courseCode) {
        SavedCourseList candidate = load(profileId);
        boolean removed = candidate.remove(courseCode);
        if (removed) {
            profiles.put(candidate.getProfileId(), candidate);
        }
        return removed;
    }
}
