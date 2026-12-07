package ratemycourse.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.beans.PropertyChangeListener;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import ratemycourse.interfaceadapter.submitreview.SubmitReviewController;
import ratemycourse.interfaceadapter.submitreview.SubmitReviewViewModel;
import ratemycourse.interfaceadapter.submitreview.SubmitReviewViewModel.State;

/** Swing form for submitting a course review through the UC2 controller. */
public final class SubmitReviewView extends JPanel {
    private final SubmitReviewController controller;
    private final SubmitReviewViewModel viewModel;
    private final JTextField courseCode = new JTextField(12);
    private final JTextField term = new JTextField(14);
    private final JComboBox<String> enjoyment = ratings();
    private final JComboBox<String> difficulty = ratings();
    private final JComboBox<String> workload = ratings();
    private final JTextArea comment = new JTextArea(5, 30);
    private final JLabel status = new JLabel();
    private final JButton submit = new JButton("Submit review");
    private final PropertyChangeListener listener = event -> SwingUtilities.invokeLater(
            () -> render((State) event.getNewValue()));

    public SubmitReviewView(SubmitReviewController controller, SubmitReviewViewModel viewModel) {
        super(new BorderLayout(8, 8));
        this.controller = controller;
        this.viewModel = viewModel;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JPanel fields = new JPanel(new FlowLayout(FlowLayout.LEADING));
        addField(fields, "Course code", courseCode);
        addField(fields, "Term", term);
        addField(fields, "Enjoyment", enjoyment);
        addField(fields, "Difficulty", difficulty);
        addField(fields, "Workload", workload);
        JPanel body = new JPanel(new BorderLayout(4, 4));
        body.add(new JLabel("Comment (optional)"), BorderLayout.NORTH);
        body.add(new JScrollPane(comment), BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout());
        footer.add(status, BorderLayout.CENTER);
        footer.add(submit, BorderLayout.EAST);
        add(fields, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
        submit.addActionListener(event -> submitReview());
        render(viewModel.getState());
    }

    private static JComboBox<String> ratings() {
        return new JComboBox<>(new String[]{"Select", "1", "2", "3", "4", "5"});
    }

    private static void addField(JPanel panel, String title, java.awt.Component field) {
        JLabel label = new JLabel(title);
        label.setLabelFor(field);
        panel.add(label);
        panel.add(field);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        viewModel.addListener(listener);
        render(viewModel.getState());
    }

    @Override
    public void removeNotify() {
        viewModel.removeListener(listener);
        super.removeNotify();
    }

    private void submitReview() {
        String code = courseCode.getText();
        String selectedTerm = term.getText();
        String enjoymentValue = selected(enjoyment);
        String difficultyValue = selected(difficulty);
        String workloadValue = selected(workload);
        String commentValue = comment.getText();
        String authorId = controller.getActiveProfileId();
        submit.setEnabled(false);
        controller.submissionStarted();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.submit(code, selectedTerm, enjoymentValue, difficultyValue, workloadValue, commentValue,
                        authorId);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                }
                catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    controller.reportUnexpectedFailure();
                }
                catch (java.util.concurrent.ExecutionException exception) {
                    controller.reportUnexpectedFailure();
                }
                finally {
                    submit.setEnabled(true);
                }
            }
        }.execute();
    }

    private static String selected(JComboBox<String> rating) {
        Object value = rating.getSelectedItem();
        return value == null ? "" : value.toString();
    }

    private void render(State state) {
        status.setText(state.message);
    }
}
