package ratemycourse.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.beans.PropertyChangeListener;
import java.util.concurrent.ExecutionException;
import java.util.ArrayDeque;
import java.util.Deque;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import ratemycourse.interfaceadapter.savedcourses.SavedCoursesController;
import ratemycourse.interfaceadapter.savedcourses.SavedCoursesViewModel;
import ratemycourse.interfaceadapter.savedcourses.SavedCoursesViewModel.State;

/** Shared UC4 card. All controller operations run off the EDT; only display values reach Swing. */
public final class SavedCoursesView extends JPanel {
    private final SavedCoursesController controller;
    private final SavedCoursesViewModel model;
    private final Deque<PendingSave> pendingSaves = new ArrayDeque<>();
    private final JTextField courseCode = new JTextField(12);
    private final JButton save = new JButton("Save course");
    private final JButton refresh = new JButton("Refresh");
    private final JButton remove = new JButton("Remove selected course");
    private final JLabel status = new JLabel();
    private final JLabel profileLabel = new JLabel();
    private final DefaultListModel<String> rows = new DefaultListModel<>();
    private final JList<String> courses = new JList<>(rows);
    private final JTextArea details = new JTextArea();
    private final PropertyChangeListener listener = event -> {
        if (SwingUtilities.isEventDispatchThread()) {
            render();
        } else {
            SwingUtilities.invokeLater(this::render);
        }
    };
    private State rendered;
    private boolean busy;
    private boolean refreshRequested;

    public SavedCoursesView(SavedCoursesController controller, SavedCoursesViewModel model, String profileId) {
        super(new BorderLayout(8, 8));
        this.controller = controller;
        this.model = model;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING));
        profileLabel.setText("Demo profile: " + profileId);
        actions.add(profileLabel);
        JLabel label = new JLabel("Course code");
        label.setLabelFor(courseCode);
        actions.add(label);
        actions.add(courseCode);
        actions.add(save);
        actions.add(refresh);
        actions.add(remove);
        courses.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        courses.getAccessibleContext().setAccessibleName("Saved courses in saved order");
        details.getAccessibleContext().setAccessibleName("Saved course information");
        status.getAccessibleContext().setAccessibleName("Saved courses status");
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        courses.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showSelection();
            }
        });
        JSplitPane content = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(courses), new JScrollPane(details));
        content.setResizeWeight(0.5);
        add(actions, BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        save.addActionListener(event -> saveCourse(courseCode.getText()));
        courseCode.addActionListener(event -> saveCourse(courseCode.getText()));
        refresh.addActionListener(event -> refresh());
        remove.addActionListener(event -> {
            int index = courses.getSelectedIndex();
            if (index >= 0) {
                String code = rendered.courses.get(index).code;
                String selectedProfileId = controller.getActiveProfileId();
                run("Removing saved course...", () -> controller.remove(code, selectedProfileId));
            }
        });
        render();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        model.addListener(listener);
        render();
    }

    @Override
    public void removeNotify() {
        model.removeListener(listener);
        super.removeNotify();
    }

    /** Called by navigation as well as Refresh. A running request already owns the latest list update. */
    public void refresh() {
        String profileId = controller.getActiveProfileId();
        run("Loading saved courses...", () -> controller.load(profileId));
    }

    /** Entry point shared with UC1's selected-course action. */
    public void saveCourse(String code) {
        saveCourse(code, controller.getActiveProfileId());
    }

    private void saveCourse(String code, String profileId) {
        if (busy) {
            pendingSaves.addLast(new PendingSave(code, profileId));
            return;
        }
        courseCode.setText(code);
        run("Saving course...", () -> {
            controller.save(code, profileId);
            if (model.getState().error.isEmpty()) {
                controller.load(profileId);
            }
        });
    }

    private void run(String message, Runnable action) {
        if (busy) {
            refreshRequested = true;
            return;
        }
        busy = true;
        status.setText(message);
        updateButtons();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                action.run();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    controller.reportUnexpectedFailure();
                } catch (ExecutionException exception) {
                    controller.reportUnexpectedFailure();
                } finally {
                    busy = false;
                    render();
                    if (refreshRequested) {
                        refreshRequested = false;
                        refresh();
                        return;
                    }
                    if (!pendingSaves.isEmpty()) {
                        PendingSave pending = pendingSaves.removeFirst();
                        saveCourse(pending.code, pending.profileId);
                    }
                }
            }
        }.execute();
    }

    private void render() {
        State state = model.getState();
        if (busy) {
            if (rendered == null || !rendered.profileId.equals(state.profileId)) {
                rendered = state;
                rows.clear();
                courses.clearSelection();
                details.setText("Select a saved course to inspect its information.");
                status.setText(state.message);
                profileLabel.setText("Demo profile: " + state.profileId);
                updateButtons();
            }
            return;
        }
        if (state != rendered) {
            int selected = courses.getSelectedIndex();
            String code = rendered != null && selected >= 0 ? rendered.courses.get(selected).code : null;
            rendered = state;
            rows.clear();
            for (int index = 0; index < state.courses.size(); index++) {
                rows.addElement(state.courses.get(index).label);
                if (state.courses.get(index).code.equals(code)) {
                    courses.setSelectedIndex(index);
                }
            }
        }
        status.setText(state.message);
        profileLabel.setText("Demo profile: " + state.profileId);
        showSelection();
    }

    private void showSelection() {
        int index = courses.getSelectedIndex();
        details.setText(index < 0 ? "Select a saved course to inspect its information." : rendered.courses.get(index).details);
        details.setCaretPosition(0);
        updateButtons();
    }

    private void updateButtons() {
        save.setEnabled(!busy);
        refresh.setEnabled(!busy);
        courseCode.setEnabled(!busy);
        remove.setEnabled(!busy && courses.getSelectedIndex() >= 0);
    }

    private static final class PendingSave {
        private final String code;
        private final String profileId;

        private PendingSave(String code, String profileId) {
            this.code = code;
            this.profileId = profileId;
        }
    }
}
