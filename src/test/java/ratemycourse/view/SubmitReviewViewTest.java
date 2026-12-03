package ratemycourse.view;

import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import ratemycourse.dataaccess.InMemoryReviewRepository;
import ratemycourse.entity.Course;
import ratemycourse.interfaceadapter.submitreview.SubmitReviewController;
import ratemycourse.interfaceadapter.submitreview.SubmitReviewPresenter;
import ratemycourse.interfaceadapter.submitreview.SubmitReviewViewModel;
import ratemycourse.usecase.submitreview.SubmitReviewInteractor;

import static org.junit.jupiter.api.Assertions.*;

class SubmitReviewViewTest {
    private static final Course COURSE = new Course("CSC207H1", "Software Design", "Arts and Science",
            new BigDecimal("0.5"), List.of());

    @Test
    void unexpectedWorkerFailureReplacesPreviousSuccessMessage() throws Exception {
        AtomicInteger lookups = new AtomicInteger();
        CountDownLatch continueSecondLookup = new CountDownLatch(1);
        InMemoryReviewRepository reviews = new InMemoryReviewRepository();
        SubmitReviewViewModel model = new SubmitReviewViewModel();
        SubmitReviewController controller = new SubmitReviewController(new SubmitReviewInteractor(code -> {
            if (lookups.incrementAndGet() == 1) {
                return Optional.of(COURSE);
            }
            try {
                assertTrue(continueSecondLookup.await(5, TimeUnit.SECONDS));
            }
            catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(exception);
            }
            throw new IllegalStateException("unexpected catalog failure");
        }, reviews, new SubmitReviewPresenter(model)));
        SubmitReviewView view = onEdt(() -> {
            SubmitReviewView panel = new SubmitReviewView(controller, model);
            JPanel host = new JPanel();
            host.setVisible(false);
            host.add(panel);
            host.addNotify();
            return panel;
        });
        try {
            onEdt(() -> {
                List<JTextField> fields = children(view, JTextField.class);
                fields.get(0).setText("CSC207H1");
                fields.get(1).setText("Fall 2026");
                children(view, JComboBox.class).forEach(rating -> rating.setSelectedItem("4"));
                button(view, "Submit review").doClick(0);
                return null;
            });
            awaitUi(() -> button(view, "Submit review").isEnabled()
                    && labelText(view).equals("Review submitted for CSC207H1."));

            onEdt(() -> {
                button(view, "Submit review").doClick(0);
                assertEquals("Submitting review...", model.getState().message);
                return null;
            });
            awaitUi(() -> labelText(view).equals("Submitting review..."));
            continueSecondLookup.countDown();
            awaitUi(() -> labelText(view).equals("Could not submit the review. Please retry."));
        }
        finally {
            onEdt(() -> {
                view.getParent().removeNotify();
                return null;
            });
        }
    }

    private static String labelText(Container parent) {
        List<JLabel> labels = children(parent, JLabel.class);
        return labels.get(labels.size() - 1).getText();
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
            assertTrue(System.nanoTime() < deadline, "Timed out waiting for the Swing worker");
            Thread.sleep(10);
        }
    }

    private static <T> T onEdt(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }
}
