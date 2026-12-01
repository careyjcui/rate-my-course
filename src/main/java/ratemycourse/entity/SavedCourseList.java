package ratemycourse.entity;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Entity representing one demo profile's saved course references in insertion order.
 * Owns the domain rules for profile identity, code format, uniqueness, and membership.
 * Stores codes rather than course metadata so a saved reference can survive a catalog outage.
 *
 * <p>Uses only JDK collections and text utilities; storage and API access belong to outer layers.
 * Changes affect this entity only and do not persist automatically. This mutable entity is not synchronized.
 */
public final class SavedCourseList {
    private static final Pattern COURSE_CODE = Pattern.compile("[a-zA-Z]{2,5}[0-9]{3}[a-zA-Z][0-9]?");
    private final String profileId;
    private final Set<String> courseCodes = new LinkedHashSet<>();

    /**
     * Creates an empty list for a profile, for example when the repository has no saved references yet.
     *
     * @param profileId nonblank demo-profile ID; surrounding whitespace is removed and case is preserved
     * @throws IllegalArgumentException if the profile ID is null or blank
     */
    public SavedCourseList(String profileId) {
        this(profileId, List.of());
    }

    /**
     * Builds a detached entity from existing references, keeping the first occurrence of each normalized code.
     * Copies membership so later changes to the supplied collection cannot change this entity.
     *
     * @param profileId nonblank demo-profile ID; surrounding whitespace is removed and case is preserved
     * @param courseCodes references to copy in iteration order; existence in the catalog is not checked
     * @throws IllegalArgumentException if the profile ID or any course code is invalid
     * @throws NullPointerException if the collection itself is null
     */
    public SavedCourseList(String profileId, Collection<String> courseCodes) {
        this.profileId = normalizeProfileId(profileId);
        for (String code : courseCodes) {
            add(code);
        }
    }

    /**
     * @return the trimmed, case-preserving ID of the profile that owns this list
     */
    public String getProfileId() {
        return profileId;
    }

    /**
     * Takes a defensive snapshot so callers cannot edit membership through the returned list.
     * Later changes to this entity do not change an earlier snapshot.
     *
     * @return unmodifiable canonical course codes in saved order
     */
    public List<String> getCourseCodes() {
        return List.copyOf(courseCodes);
    }

    /**
     * Checks local membership without contacting a repository or catalog.
     *
     * @param courseCode complete course code to normalize and find
     * @return true if the normalized code is already saved
     * @throws IllegalArgumentException if the code is null, blank, or has an invalid format
     */
    public boolean contains(String courseCode) {
        return courseCodes.contains(normalizeCourseCode(courseCode));
    }

    /**
     * Adds a reference at the end of this entity's saved order if it is absent.
     * Does not check catalog existence or write to storage; the interactor and repository handle those steps.
     *
     * @param courseCode complete course code to normalize and add
     * @return true if membership changed; false if the code was already present
     * @throws IllegalArgumentException if the code is null, blank, or has an invalid format
     */
    public boolean add(String courseCode) {
        return courseCodes.add(normalizeCourseCode(courseCode));
    }

    /**
     * Removes a reference from this entity while preserving the relative order of remaining references.
     * Does not contact the catalog or persist the change.
     *
     * @param courseCode complete course code to normalize and remove
     * @return true if membership changed; false if the code was absent
     * @throws IllegalArgumentException if the code is null, blank, or has an invalid format
     */
    public boolean remove(String courseCode) {
        return courseCodes.remove(normalizeCourseCode(courseCode));
    }

    /**
     * Applies the shared UC4 profile-identity rule without authenticating or looking up a user.
     *
     * @param raw demo-profile ID supplied by a request or repository
     * @return the nonblank ID with surrounding whitespace removed and case preserved
     * @throws IllegalArgumentException if the ID is null or blank
     */
    public static String normalizeProfileId(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("A nonblank profile ID is required.");
        }
        return raw.strip();
    }

    /**
     * Validates code format and creates the same canonical reference for the entity, interactor, and storage.
     * Matches the catalog/UC3 convention, including codes without a final campus digit.
     * Uppercasing uses a fixed locale so results do not depend on the machine's language settings.
     * This checks syntax only; the catalog determines whether a course exists.
     *
     * @param raw complete course code, optionally surrounded by whitespace
     * @return the trimmed, uppercase code
     * @throws IllegalArgumentException if the code is null, blank, or has an invalid format
     */
    public static String normalizeCourseCode(String raw) {
        String code = raw == null ? "" : raw.strip();
        if (!COURSE_CODE.matcher(code).matches()) {
            throw new IllegalArgumentException("A complete course code is required.");
        }
        return code.toUpperCase(Locale.ROOT);
    }
}
