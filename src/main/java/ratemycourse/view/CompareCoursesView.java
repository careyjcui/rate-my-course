package ratemycourse.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.beans.PropertyChangeListener;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import ratemycourse.interfaceadapter.compare.CompareCoursesController;
import ratemycourse.interfaceadapter.compare.CompareCoursesViewModel;
import ratemycourse.interfaceadapter.compare.CompareCoursesViewModel.Column;
import ratemycourse.interfaceadapter.compare.CompareCoursesViewModel.State;

public final class CompareCoursesView extends JPanel {
    private final JTextField first = new JTextField(10);
    private final JTextField second = new JTextField(10);
    private final JButton compare = new JButton("Compare");
    private final JLabel status = new JLabel();
    private final JTextArea left = columnArea("First course results");
    private final JTextArea right = columnArea("Second course results");
    private final CompareCoursesController controller;
    private final CompareCoursesViewModel model;
    private String lastFirstCode;
    private String lastSecondCode;
    private boolean refreshPending;
    private final PropertyChangeListener listener = event -> SwingUtilities.invokeLater(this::renderWhenReady);

    public CompareCoursesView(CompareCoursesController controller, CompareCoursesViewModel model, String catalogLabel) {
        super(new BorderLayout());
        this.controller = controller;
        this.model = model;
        JPanel inputs = new JPanel(new FlowLayout(FlowLayout.LEADING));
        addField(inputs, "First course", first);
        addField(inputs, "Second course", second);
        inputs.add(compare);
        JPanel heading = new JPanel(new BorderLayout());
        heading.add(new JLabel(catalogLabel + "   |   Review source: " + model.reviewSource), BorderLayout.NORTH);
        heading.add(inputs, BorderLayout.CENTER);
        heading.add(status, BorderLayout.SOUTH);
        add(heading, BorderLayout.NORTH);
        JPanel columns = new JPanel(new GridLayout(1, 2, 8, 0));
        columns.add(new JScrollPane(left));
        columns.add(new JScrollPane(right));
        add(columns, BorderLayout.CENTER);
        compare.addActionListener(event -> compare(first.getText(), second.getText()));
        first.addActionListener(event -> compare.doClick());
        second.addActionListener(event -> compare.doClick());
    }

    private static void addField(JPanel inputs, String name, JTextField field) {
        JLabel label = new JLabel(name);
        label.setLabelFor(field);
        inputs.add(label);
        inputs.add(field);
    }

    private static JTextArea columnArea(String name) {
        JTextArea area = new JTextArea();
        area.getAccessibleContext().setAccessibleName(name);
        area.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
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
        status.setText("Checking courses. The catalog may take a minute to wake up.");
        left.setText("");
        right.setText("");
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
            render(model.getState());
        }
    }

    private void setBusy(boolean busy) {
        first.setEnabled(!busy);
        second.setEnabled(!busy);
        compare.setEnabled(!busy);
    }

    private void render(State state) {
        if (state.courses.isEmpty()) {
            status.setText(state.errorMessage.isEmpty() ? "Enter two full course codes." : state.errorMessage);
            left.setText("");
            right.setText("");
            return;
        }
        status.setText("Review averages are out of 5.");
        showColumn(left, state.courses.get(0));
        showColumn(right, state.courses.get(1));
    }

    private static void showColumn(JTextArea area, Column course) {
        String links = course.calendarLinks.isEmpty() ? CompareCoursesViewModel.MISSING_METADATA
                : String.join("\n", course.calendarLinks);
        area.setText(course.code + " — " + course.title + "\n\nFaculty: " + course.faculty + "\nCredits: " + course.credits
                + "\n\nReviews: " + course.reviews.count + "\nEnjoyment: " + course.reviews.enjoyment
                + "\nDifficulty: " + course.reviews.difficulty + "\nWorkload: " + course.reviews.workload
                + "\n" + course.reviews.note + "\n\nOfficial listings\n" + links);
        area.setCaretPosition(0);
    }
}
