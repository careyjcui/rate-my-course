package ratemycourse.app;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import ratemycourse.view.CompareCoursesView;
import ratemycourse.view.CourseBrowser;
import ratemycourse.view.SavedCoursesView;
import ratemycourse.view.SubmitReviewView;
import ratemycourse.view.ViewManager;

import static org.junit.jupiter.api.Assertions.*;

/** Drives the assembled Swing screens on the EDT, including background completion and navigation. */
final class CourseFlowDriver {
    final ViewManager shell;
    final CourseBrowser search;
    final CompareCoursesView compare;
    final SubmitReviewView submit;
    final SavedCoursesView saved;
    private final int timeout;

    CourseFlowDriver(ViewManager shell, int timeout) {
        this.shell = shell;
        this.timeout = timeout;
        search = children(shell, CourseBrowser.class).get(0);
        compare = children(shell, CompareCoursesView.class).get(0);
        submit = children(shell, SubmitReviewView.class).get(0);
        saved = children(shell, SavedCoursesView.class).get(0);
    }

    void click(Container view, String name) throws Exception {
        await(name + " enabled", () -> button(view, name).isEnabled());
        edt(() -> {
            button(view, name).doClick(0);
            return null;
        });
    }

    void find(String text, String subject) throws Exception {
        await("search ready", () -> button(search, "Search").isEnabled());
        edt(() -> {
            field(search, 0).setText(text);
            field(search, 1).setText(subject);
            button(search, "Search").doClick(0);
            return null;
        });
        await("search complete", () -> button(search, "Search").isEnabled());
    }

    void select(Container view, String code) throws Exception {
        await("catalogue row " + code, () -> index(view, code) >= 0);
        edt(() -> {
            list(view).setSelectedIndex(index(view, code));
            return null;
        });
    }

    private static int index(Container view, String code) {
        JList<?> list = list(view);
        for (int i = 0; i < list.getModel().getSize(); i++) {
            if (list.getModel().getElementAt(i).toString().startsWith(code + " —")) {
                return i;
            }
        }
        return -1;
    }

    static JList<?> list(Container view) {
        return children(view, JList.class).get(0);
    }

    void startCompare(Container source) throws Exception {
        click(source, "Compare course");
        edt(() -> {
            assertTrue(compare.isVisible());
            assertEquals("CSC207H1", field(compare, 0).getText());
            assertEquals("", field(compare, 1).getText());
            assertTrue(label(compare, "Choose a pair of courses"));
            return null;
        });
    }

    void await(String description, BooleanSupplier condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(timeout);
        while (!edt(condition::getAsBoolean)) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Timed out waiting for " + description);
            }
            Thread.sleep(20);
        }
    }

    static boolean label(Container parent, String text) {
        return children(parent, JLabel.class).stream().anyMatch(label -> text.equals(label.getText()));
    }

    static String review(Container view) {
        return children(view, JTextArea.class).stream()
                .filter(area -> "Individual course review".equals(area.getAccessibleContext().getAccessibleName()))
                .map(JTextArea::getText).findFirst().orElse("");
    }

    static AbstractButton button(Container parent, String text) {
        return children(parent, AbstractButton.class).stream().filter(button -> text.equals(button.getText())).findFirst().orElseThrow();
    }

    static JTextField field(Container view, int index) {
        return children(view, JTextField.class).get(index);
    }

    static <T extends Component> List<T> children(Container parent, Class<T> type) {
        List<T> result = new ArrayList<>();
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child)) {
                result.add(type.cast(child));
            }
            if (child instanceof Container) {
                result.addAll(children((Container) child, type));
            }
        }
        return result;
    }

    static <T> T edt(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }
}
