package ratemycourse.interfaceadapter.submitreview;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public final class SubmitReviewViewModel {
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private volatile State state = new State(Feedback.READY, "Enter the course and ratings.");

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

    public void reset() {
        show(new State(Feedback.READY, "Enter the course and ratings."));
    }

    public void selectionError(String message) {
        show(new State(Feedback.WARNING, message));
    }

    public enum Feedback {
        READY, SUBMITTING, SUCCESS, WARNING, ERROR
    }

    public static final class State {
        public final Feedback feedback;
        public final boolean success;
        public final String message;
        public final String courseCode;

        State(Feedback feedback, String message) {
            this(feedback, message, "");
        }

        State(Feedback feedback, String message, String courseCode) {
            this.courseCode = courseCode;
            this.feedback = feedback;
            this.success = feedback == Feedback.SUCCESS;
            this.message = message;
        }
    }
}
