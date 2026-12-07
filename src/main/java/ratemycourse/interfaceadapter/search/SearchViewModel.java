package ratemycourse.interfaceadapter.search;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

/** One immutable display snapshot, following UC3's view-model convention. */
public final class SearchViewModel {
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private volatile State state = new State(List.of(), "Loading courses...", "", 1, false);

    public State getState() { return state; }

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

    public static final class State {
        public final List<Row> courses;
        public final String status;
        public final String error;
        public final int page;
        public final boolean hasNext;

        State(List<Row> courses, String status, String error, int page, boolean hasNext) {
            this.courses = List.copyOf(courses);
            this.status = status;
            this.error = error;
            this.page = page;
            this.hasNext = hasNext;
        }
    }

    public static final class Row {
        public final String code;
        public final String title;
        public final String label;
        public final String metadata;
        public final List<String> calendarLinks;
        /** Standalone plain-text details, including the original listing addresses. */
        public final String details;

        Row(String code, String title, String metadata, List<String> calendarLinks) {
            this.code = code;
            this.title = title;
            this.label = code + " — " + title;
            this.metadata = metadata;
            this.calendarLinks = List.copyOf(calendarLinks);
            this.details = metadata + "\n\nOfficial listings:\n"
                    + (calendarLinks.isEmpty() ? "Not provided" : String.join("\n", calendarLinks));
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
