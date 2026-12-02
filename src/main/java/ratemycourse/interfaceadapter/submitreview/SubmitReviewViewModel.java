package ratemycourse.interfaceadapter.submitreview;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public final class SubmitReviewViewModel {
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private volatile State state = new State(false, "Enter the course and ratings.");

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

    public static final class State {
        public final boolean success;
        public final String message;

        State(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
    }
}
