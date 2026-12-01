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
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import ratemycourse.dataaccess.TsvCourseCatalogue;
import ratemycourse.dataaccess.InMemoryReviewRepository;
import ratemycourse.entity.Review;
import ratemycourse.view.CompareCoursesView;
import ratemycourse.view.CourseBrowser;
import ratemycourse.view.ViewManager;
import ratemycourse.view.SubmitReviewView;

import static org.junit.jupiter.api.Assertions.*;

class AppBuilderTest {
    @Test
    void submittedReviewAppearsInCourseComparison() throws Exception {
        TsvCourseCatalogue catalog = new TsvCourseCatalogue(() -> getClass().getResourceAsStream("/demo-courses.tsv"));
        InMemoryReviewRepository reviews = new InMemoryReviewRepository();
        ViewManager shell = onEdt(() -> {
            ViewManager views = new AppBuilder(catalog, catalog, "Local catalog", reviews,
                    "Submitted reviews (session-only)", reviews).build();
            JPanel host = new JPanel();
            host.setVisible(false);
            host.add(views);
            host.addNotify();
            return views;
        });
        try {
            SubmitReviewView submit = onEdt(() -> children(shell, SubmitReviewView.class).get(0));
            onEdt(() -> {
                List<JTextField> fields = children(submit, JTextField.class);
                fields.get(0).setText("CSC207H1");
                fields.get(1).setText("Fall 2026");
                List<JComboBox> ratings = children(submit, JComboBox.class);
                ratings.forEach(rating -> rating.setSelectedItem("4"));
                button(submit, "Submit review").doClick(0);
                return null;
            });
            awaitUi(() -> button(submit, "Submit review").isEnabled()
                    && children(submit, JLabel.class).stream()
                    .anyMatch(label -> label.getText().contains("Review submitted")));
            onEdt(() -> {
                button(shell, "Compare courses").doClick(0);
                CompareCoursesView compare = children(shell, CompareCoursesView.class).get(0);
                List<JTextField> fields = children(compare, JTextField.class);
                fields.get(0).setText("CSC207H1");
                fields.get(1).setText("MAT137Y1");
                button(compare, "Compare").doClick(0);
                return null;
            });
            CompareCoursesView compare = onEdt(() -> children(shell, CompareCoursesView.class).get(0));
            awaitUi(() -> button(compare, "Compare").isEnabled()
                    && children(compare, JTextArea.class).get(0).getText().contains("Reviews: 1"));
            onEdt(() -> {
                assertTrue(children(compare, JTextArea.class).get(0).getText().contains("Enjoyment: 4.00"));
                return null;
            });
        }
        finally {
            onEdt(() -> {
                shell.getParent().removeNotify();
                return null;
            });
        }
    }

    @Test
    void searchAndCompareShareOneOfflineCatalogAndKeepTheirStateAcrossNavigation() throws Exception {
        TsvCourseCatalogue catalog = new TsvCourseCatalogue(() -> getClass().getResourceAsStream("/demo-courses.tsv"));
        ViewManager shell = onEdt(() -> {
            ViewManager views = new AppBuilder(catalog, catalog, "Local catalog",
                    code -> List.of(new Review(5, 4, 3)), "Test reviews", new InMemoryReviewRepository()).build();
            // Realize lightweight components so the comparison view subscribes, even on a headless runner.
            JPanel host = new JPanel();
            host.setVisible(false);
            host.add(views);
            host.addNotify();
            return views;
        });
        try {
            CourseBrowser search = onEdt(() -> children(shell, CourseBrowser.class).get(0));
            CompareCoursesView compare = onEdt(() -> children(shell, CompareCoursesView.class).get(0));
            awaitUi(() -> children(search, JList.class).get(0).getModel().getSize() == 8);
            onEdt(() -> {
                assertTrue(search.isVisible());
                children(search, JList.class).get(0).setSelectedIndex(0);
                button(shell, "Compare courses").doClick(0);
                assertFalse(search.isVisible());
                assertTrue(compare.isVisible());
                List<JTextField> codes = children(compare, JTextField.class);
                codes.get(0).setText(" csc207h1 ");
                codes.get(1).setText("MAT137Y1");
                button(compare, "Compare").doClick(0);
                return null;
            });
            awaitUi(() -> button(compare, "Compare").isEnabled()
                    && children(compare, JTextArea.class).get(0).getText().contains("Software Design"));
            onEdt(() -> {
                List<JTextArea> results = children(compare, JTextArea.class);
                assertTrue(results.get(0).getText().contains("Enjoyment: 5.00"));
                assertTrue(results.get(1).getText().contains("MAT137Y1 — Calculus with Proofs"));
                button(shell, "Find courses").doClick(0);
                assertTrue(search.isVisible());
                assertEquals(0, children(search, JList.class).get(0).getSelectedIndex());
                button(shell, "Compare courses").doClick(0);
                assertTrue(results.get(0).getText().contains("CSC207H1"));
                children(compare, JTextField.class).get(1).setText("CSC207H1");
                button(compare, "Compare").doClick(0);
                return null;
            });
            awaitUi(() -> children(compare, JLabel.class).stream()
                    .anyMatch(label -> label.getText().equals("Choose two different courses.")));
            onEdt(() -> {
                assertTrue(children(compare, JTextArea.class).stream().allMatch(area -> area.getText().isEmpty()));
                return null;
            });
        }
        finally {
            onEdt(() -> {
                shell.getParent().removeNotify();
                return null;
            });
        }
    }

    private static AbstractButton button(Container parent, String title) {
        return children(parent, AbstractButton.class).stream().filter(item -> title.equals(item.getText()))
                .findFirst().orElseThrow();
    }

    private static <T extends Component> List<T> children(Container parent, Class<T> type) {
        List<T> matches = new ArrayList<>();
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child)) {
                matches.add(type.cast(child));
            }
            if (child instanceof Container) {
                matches.addAll(children((Container) child, type));
            }
        }
        return matches;
    }

    private static void awaitUi(BooleanSupplier condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!onEdt(condition::getAsBoolean)) {
            assertTrue(System.nanoTime() < deadline, "Timed out waiting for the Swing worker to render");
            Thread.sleep(10);
        }
    }

    private static <T> T onEdt(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }
}
