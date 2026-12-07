package ratemycourse.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.beans.PropertyChangeListener;
import java.util.concurrent.ExecutionException;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import ratemycourse.interfaceadapter.compare.CompareCoursesController;
import ratemycourse.interfaceadapter.compare.CompareCoursesViewModel;
import ratemycourse.interfaceadapter.compare.CompareCoursesViewModel.State;
import ratemycourse.view.theme.DashboardUi;
import ratemycourse.view.theme.Theme;

public final class CompareCoursesView extends JPanel {
    private final JTextField first = DashboardUi.input(10);
    private final JTextField second = DashboardUi.input(10);
    private final JButton compare = DashboardUi.primary("Compare");
    private final JLabel status = DashboardUi.status("Comparison status");
    private final JPanel results = DashboardUi.panel(new BorderLayout());
    private final CompareCoursesController controller;
    private final CompareCoursesViewModel model;
    private String lastFirstCode;
    private String lastSecondCode;
    private boolean refreshPending;
    private State renderedState;
    private final PropertyChangeListener listener = event -> SwingUtilities.invokeLater(this::renderWhenReady);

    public CompareCoursesView(CompareCoursesController controller, CompareCoursesViewModel model, String catalogLabel) {
        super(new BorderLayout(0, Theme.MD));
        this.controller = controller;
        this.model = model;
        DashboardUi.page(this);
        JPanel heading = DashboardUi.panel(new BorderLayout(0, Theme.MD));
        heading.add(DashboardUi.heading("Compare courses", "Catalogue  ·  " + catalogLabel,
                "Review source: " + model.reviewSource), BorderLayout.NORTH);
        JPanel inputs = DashboardUi.card(new GridBagLayout(), Theme.MD);
        DashboardUi.formItem(inputs, DashboardUi.field("First course code", first), 0, 1);
        DashboardUi.formItem(inputs, DashboardUi.field("Second course code", second), 1, 1);
        DashboardUi.formItem(inputs, compare, 2, 0);
        heading.add(inputs, BorderLayout.CENTER);
        add(heading, BorderLayout.NORTH);
        add(results, BorderLayout.CENTER);
        compare.addActionListener(event -> compare(first.getText(), second.getText()));
        first.addActionListener(event -> compare.doClick());
        second.addActionListener(event -> compare.doClick());
    }

    @Override
    public void addNotify() {
        super.addNotify();
        model.addListener(listener);
        renderWhenReady();
    }

    @Override
    public void removeNotify() {
        model.removeListener(listener);
        super.removeNotify();
    }

    /** Called on the EDT after a confirmed submission, including one that finishes while a comparison is running. */
    public void reviewsChanged() {
        refreshPending = lastFirstCode != null;
        refreshIfNeeded();
    }

    /** Refresh the last requested pair on return, leaving any edits in the input fields intact. */
    public void refreshIfNeeded() {
        if (refreshPending && isVisible() && compare.isEnabled()) {
            refreshPending = false;
            compare(lastFirstCode, lastSecondCode);
        }
    }

    private void compare(String firstCode, String secondCode) {
        lastFirstCode = firstCode;
        lastSecondCode = secondCode;
        setBusy(true);
        renderedState = null;
        status.setForeground(Theme.MUTED);
        showMessage("Loading comparison…", "Checking courses. The catalog may take a minute to wake up.");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.compare(firstCode, secondCode);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                }
                catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    model.showError("Comparison was interrupted. Please retry.");
                }
                catch (ExecutionException exception) {
                    model.showError("Comparison could not finish. Please retry.");
                }
                setBusy(false);
                refreshIfNeeded();
                renderWhenReady();
            }
        }.execute();
    }

    private void renderWhenReady() {
        if (compare.isEnabled() && !refreshPending) {
            State state = model.getState();
            if (state != renderedState) {
                render(state);
                renderedState = state;
            }
        }
    }

    private void setBusy(boolean busy) {
        first.setEnabled(!busy);
        second.setEnabled(!busy);
        compare.setEnabled(!busy);
    }

    private void render(State state) {
        status.setForeground(Theme.MUTED);
        if (state.courses.isEmpty()) {
            if (state.errorMessage.isEmpty()) {
                showMessage("Choose a pair of courses", "Enter two full course codes. For the live catalogue, try CSC207H1 and PSY100H1.");
            }
            else {
                status.setForeground(Theme.ERROR);
                showMessage("Comparison unavailable", state.errorMessage);
            }
        }
        else {
            status.setText("Review averages are out of 5.");
            status.setToolTipText(null);
            status.setHorizontalAlignment(JLabel.LEADING);
            JPanel columns = new JPanel(new GridLayout(1, 2, Theme.MD, 0)) {
                @Override
                public Dimension getMaximumSize() {
                    return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
                }
            };
            columns.setOpaque(false);
            columns.add(ComparisonCard.create(state.courses.get(0), "First course results"));
            columns.add(ComparisonCard.create(state.courses.get(1), "Second course results"));
            JPanel stack = DashboardUi.panel(null);
            stack.setLayout(new BoxLayout(stack, BoxLayout.PAGE_AXIS));
            stack.add(columns);
            stack.add(Box.createVerticalGlue());
            JPanel comparison = DashboardUi.panel(new BorderLayout(0, Theme.SM));
            comparison.add(status, BorderLayout.NORTH);
            comparison.add(stack, BorderLayout.CENTER);
            replaceResults(comparison);
        }
    }

    private void showMessage(String title, String message) {
        JPanel card = DashboardUi.card(new BorderLayout(), Theme.LG);
        status.setText(message);
        status.setToolTipText(message);
        card.add(DashboardUi.state(title, status), BorderLayout.CENTER);
        replaceResults(card);
    }

    private void replaceResults(JPanel content) {
        results.removeAll();
        results.add(content, BorderLayout.CENTER);
        results.revalidate();
        results.repaint();
    }
}
