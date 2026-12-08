package ratemycourse.interfaceadapter.savedcourses;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

/** Immutable display snapshots, published on the calling thread like the other feature models. */
public final class SavedCoursesViewModel {
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private volatile State state = new State(List.of(), "Open Saved courses to load your list.", "", "");
    private volatile String activeProfile = "demo-profile";
    private volatile boolean profileSwitchPending;
    private volatile boolean profileBound;

    public State getState() {
        return state;
    }

    public void addListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public void removeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }

    void show(State next) {
        State previous = state;
        state = next;
        changes.firePropertyChange("state", previous, next);
    }

    public String getActiveProfile() {
        return activeProfile;
    }

    public void setActiveProfile(String profileId) {
        activeProfile = profileId;
        profileBound = true;
        profileSwitchPending = true;
        show(new State(List.of(), "Loading saved courses for " + profileId + "...", "", "", profileId));
    }

    public boolean isProfileSwitchPending() {
        return profileSwitchPending;
    }

    public boolean isProfileBound() {
        return profileBound;
    }

    public void selectionError(String profileId, String message) {
        if (profileId.equals(activeProfile)) {
            show(new State(state.courses, message, message, "", profileId));
        }
    }

    public void profileLoaded() {
        profileSwitchPending = false;
    }

    public static final class State {
        public final List<Row> courses;
        public final String message;
        public final String error;
        public final String notice;
        public final String profileId;

        State(List<Row> courses, String message, String error, String notice) {
            this(courses, message, error, notice, "demo-profile");
        }

        State(List<Row> courses, String message, String error, String notice, String profileId) {
            this.courses = List.copyOf(courses);
            this.message = message;
            this.error = error;
            this.notice = notice;
            this.profileId = profileId;
        }
    }

    public static final class Row {
        public final String code;
        public final String title;
        public final boolean available;
        public final String label;
        public final String metadata;
        public final List<String> calendarLinks;
        public final String details;

        Row(String code, String title, String metadata, List<String> calendarLinks, boolean available) {
            this.available = available;
            this.code = code;
            this.title = title;
            this.label = code + " — " + title;
            this.metadata = metadata;
            this.calendarLinks = List.copyOf(calendarLinks);
            this.details = label + "\n\n" + metadata + "\n\nOfficial listings:\n"
                    + (calendarLinks.isEmpty() ? "Not provided" : String.join("\n", calendarLinks));
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
