package ratemycourse.profile;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.LinkedHashSet;
import java.util.Set;
import ratemycourse.entity.SavedCourseList;

/** One observable, local demo-profile selection shared by UC2 and UC4. */
public final class ActiveProfile {
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private final Set<String> profiles = new LinkedHashSet<>();
    private volatile String id;

    public ActiveProfile(String initialId) {
        String selected = SavedCourseList.normalizeProfileId(initialId);
        profiles.add("demo-profile");
        profiles.add(selected);
        id = selected;
    }

    public String getId() {
        return id;
    }

    public synchronized Set<String> getProfiles() {
        return Set.copyOf(profiles);
    }

    public synchronized void selectOrCreate(String profileId) {
        String selected = SavedCourseList.normalizeProfileId(profileId);
        String previous = id;
        profiles.add(selected);
        id = selected;
        changes.firePropertyChange("activeProfile", previous, selected);
    }

    public void addListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public void removeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }
}
