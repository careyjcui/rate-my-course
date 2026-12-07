package ratemycourse.view;

import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import ratemycourse.entity.Course;
import ratemycourse.interfaceadapter.search.SearchController;
import ratemycourse.interfaceadapter.search.SearchPresenter;
import ratemycourse.interfaceadapter.search.SearchViewModel;
import ratemycourse.usecase.gateway.CourseSearchPage;
import ratemycourse.usecase.gateway.DataAccessException;
import ratemycourse.usecase.search.CourseData;
import ratemycourse.usecase.search.SearchCourses;
import ratemycourse.usecase.search.SearchInputBoundary;
import ratemycourse.usecase.search.SearchRequest;
import ratemycourse.usecase.search.SearchResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CourseBrowserTest {
    private final Course design = new Course("CSC207H1", "Software Design", "Arts & Science", null, List.of());
    private final Course calculus = new Course("MAT137Y1", "Calculus with Proofs", "Arts & Science", null, List.of());
    private final SearchViewModel model = new SearchViewModel();
    private final SearchPresenter presenter = new SearchPresenter(model);

    @Test
    void externalUpdatesReplaceRowsAndDetailsOnTheSwingThread() throws Exception {
        JPanel host = attach(request -> {
            // This test publishes from outside the browser's worker.
        });
        try {
            SwingUtilities.invokeAndWait(() -> status(host).addPropertyChangeListener("text",
                    event -> assertTrue(SwingUtilities.isEventDispatchThread())));
            SearchRequest request = new SearchRequest("", "", 0);
            presenter.present(SearchResponse.success(List.of(new CourseData(design)), 1, request));
            onEdt(() -> {
                JList<?> results = results(host);
                results.setSelectedIndex(0);
                assertEquals("Software Design", find(host, JTextArea.class, "Selected course title").getText());
                assertTrue(details(host).getText().contains("Faculty: Arts & Science"));
                return null;
            });

            presenter.present(SearchResponse.success(List.of(new CourseData(calculus)), 1, request));
            onEdt(() -> {
                JList<?> results = results(host);
                assertEquals(1, results.getModel().getSize());
                assertTrue(results.getModel().getElementAt(0).toString().contains("MAT137Y1"));
                assertEquals(-1, results.getSelectedIndex());
                assertEquals("", find(host, JTextArea.class, "Selected course title").getText());
                assertEquals("", details(host).getText());
                return null;
            });

            presenter.present(SearchResponse.failure("Catalog offline", request));
            onEdt(() -> {
                assertEquals(0, results(host).getModel().getSize());
                assertEquals("", details(host).getText());
                assertEquals("Catalog offline", status(host).getText());
                assertTrue(find(host, JButton.class, "Retry").isVisible());
                return null;
            });

            SwingUtilities.invokeAndWait(host::removeNotify);
            presenter.present(SearchResponse.success(List.of(new CourseData(design)), 1, request));
            onEdt(() -> {
                assertEquals(0, results(host).getModel().getSize());
                host.addNotify();
                assertEquals(1, results(host).getModel().getSize());
                assertFalse(find(host, JButton.class, "Retry").isVisible());
                return null;
            });
        }
        finally {
            SwingUtilities.invokeAndWait(host::removeNotify);
        }
    }

    @Test
    void pagingAndRetryUseTheRenderedStateAfterTheWorkerFinishes() throws Exception {
        AtomicBoolean offline = new AtomicBoolean(true);
        SearchInputBoundary search = new SearchCourses((query, page, pageSize) -> {
            if (page == 2 && offline.get()) {
                throw new DataAccessException("Offline");
            }
            return new CourseSearchPage(List.of(page == 1 ? design : calculus), pageSize + 1, page, pageSize);
        }, presenter);
        JPanel host = attach(search);
        try {
            awaitUi(() -> find(host, JButton.class, "Next").isEnabled());
            SwingUtilities.invokeAndWait(() -> find(host, JButton.class, "Next").doClick(0));
            JButton retry = onEdt(() -> find(host, JButton.class, "Retry"));
            awaitUi(() -> retry.isVisible() && retry.isEnabled());
            onEdt(() -> {
                assertTrue(status(host).getText().contains("Offline"));
                assertEquals(0, results(host).getModel().getSize());
                return null;
            });

            offline.set(false);
            SwingUtilities.invokeAndWait(() -> retry.doClick(0));
            awaitUi(() -> find(host, JButton.class, "Previous").isEnabled());
            onEdt(() -> {
                assertFalse(retry.isVisible());
                assertFalse(find(host, JButton.class, "Next").isEnabled());
                assertTrue(results(host).getModel().getElementAt(0).toString().contains("MAT137Y1"));
                return null;
            });
        }
        finally {
            SwingUtilities.invokeAndWait(host::removeNotify);
        }
    }

    private JPanel attach(SearchInputBoundary search) throws Exception {
        return onEdt(() -> {
            JPanel host = new JPanel();
            host.setVisible(false);
            host.add(new CourseBrowser(new SearchController(search), model, "Test catalog"));
            host.addNotify();
            return host;
        });
    }

    private static JList<?> results(JPanel host) {
        return find(host, JList.class, "Matching courses");
    }

    private static JTextArea details(JPanel host) {
        return find(host, JTextArea.class, "Selected course metadata");
    }

    private static JLabel status(JPanel host) {
        return find(host, JLabel.class, "Search status");
    }

    private static <T extends Component> T find(Container parent, Class<T> type, String name) {
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child) && name.equals(child.getAccessibleContext().getAccessibleName())) {
                return type.cast(child);
            }
            if (child instanceof Container) {
                T match = find((Container) child, type, name);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    private static void awaitUi(BooleanSupplier condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!onEdt(condition::getAsBoolean)) {
            assertTrue(System.nanoTime() < deadline, "Timed out waiting for the search controls to update");
            Thread.sleep(10);
        }
    }

    private static <T> T onEdt(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }
}
