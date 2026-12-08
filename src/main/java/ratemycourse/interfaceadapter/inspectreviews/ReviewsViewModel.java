package ratemycourse.interfaceadapter.inspectreviews;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import ratemycourse.entity.ReviewDetails;
import ratemycourse.usecase.compare.ReviewSummary;

public final class ReviewsViewModel {
    public enum Status { IDLE, LOADING, EMPTY, LOADED, UNAVAILABLE }

    public static final class State {
        public final Status status;
        public final String message;
        public final List<ReviewDetails> reviews;
        public final ReviewSummary summary;

        State(Status status, String message, List<ReviewDetails> reviews, ReviewSummary summary) {
            this.status = status;
            this.message = message;
            this.reviews = List.copyOf(reviews);
            this.summary = summary;
        }
    }

    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private volatile State state = new State(Status.IDLE, "", List.of(), null);
    private long selection;

    public State getState() {
        return state;
    }

    public void addListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    synchronized long begin(boolean selected) {
        long id = ++selection;
        publish(id, new State(selected ? Status.LOADING : Status.IDLE, selected ? "Loading reviews…" : "", List.of(), null));
        return id;
    }

    synchronized void publish(long id, State next) {
        if (id == selection) {
            State previous = state;
            state = next;
            changes.firePropertyChange("state", previous, next);
        }
    }
}
