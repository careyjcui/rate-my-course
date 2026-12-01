package ratemycourse.interfaceadapter.submitreview;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import ratemycourse.usecase.submitreview.SubmitReviewOutputData;

public final class SubmitReviewViewModel {
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private volatile SubmitReviewOutputData state = new SubmitReviewOutputData(true, "Enter the course and ratings.");

    public SubmitReviewOutputData getState() {
        return state;
    }

    public void addListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public void removeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }

    void show(SubmitReviewOutputData next) {
        SubmitReviewOutputData previous = state;
        state = next;
        changes.firePropertyChange("state", previous, next);
    }
}
