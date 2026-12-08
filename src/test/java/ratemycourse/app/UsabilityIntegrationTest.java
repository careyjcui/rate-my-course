package ratemycourse.app;

import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ratemycourse.dataaccess.JsonReviewRepository;
import ratemycourse.dataaccess.JsonSavedCourseRepository;
import ratemycourse.dataaccess.TsvCourseCatalogue;
import ratemycourse.view.ReviewFormDriver;
import ratemycourse.view.ViewManager;

import static org.junit.jupiter.api.Assertions.*;
import static ratemycourse.app.CourseFlowDriver.button;
import static ratemycourse.app.CourseFlowDriver.children;
import static ratemycourse.app.CourseFlowDriver.edt;
import static ratemycourse.app.CourseFlowDriver.field;
import static ratemycourse.app.CourseFlowDriver.label;
import static ratemycourse.app.CourseFlowDriver.list;
import static ratemycourse.app.CourseFlowDriver.review;

class UsabilityIntegrationTest {
    @TempDir
    Path directory;

    @Test
    void clearingFiltersKeepsTheQueryAndExposesTheCourse() throws Exception {
        CourseFlowDriver ui = open();
        try {
            ui.find("mat", "CSC");
            assertTrue(edt(() -> label(ui.search, "Subject CSC   ·   All levels")));
            ui.click(ui.search, "Clear filters");
            ui.select(ui.search, "MAT137Y1");
            assertEquals("mat", edt(() -> field(ui.search, 0).getText()));
            assertEquals("", edt(() -> field(ui.search, 1).getText()));
        } finally {
            close(ui);
        }
    }

    @Test
    void shortcutsManualAbbreviationsAndDuplicateUseTheSamePersistentCourse() throws Exception {
        CourseFlowDriver ui = open();
        try {
            ui.find("csc207", "");
            ui.select(ui.search, "CSC207H1");
            ui.await("empty inspector", () -> label(ui.search, "No reviews yet."));
            ui.startCompare(ui.search);
            edt(() -> {
                field(ui.compare, 1).setText("mat137");
                return null;
            });
            ui.click(ui.compare, "Compare");
            ui.await("successful comparison", () -> label(ui.compare, "Reviews: 0"));
            ui.click(ui.shell, "Find courses");
            ui.click(ui.search, "Write review");
            edt(() -> {
                assertTrue(ui.submit.isVisible());
                assertEquals("CSC207H1", field(ui.submit, 0).getText());
                field(ui.submit, 0).setText("cSc207");
                ReviewFormDriver.fill(ui.submit, "5", "2", "1");
                children(ui.submit, JTextArea.class).get(0).setText("A test of shared review storage.");
                return null;
            });
            ui.click(ui.submit, "Submit review");
            ui.await("confirmed submission", () -> label(ui.submit, "Review submitted for CSC207H1."));
            ui.click(ui.submit, "View course reviews");
            ui.await("refreshed inspector", () -> label(ui.search, "1 review") && review(ui.search).contains("A test of shared"));
            assertTrue(edt(() -> review(ui.search).contains("demo-profile   ·   fall 2026")));
            ui.click(ui.shell, "Compare courses");
            ui.await("updated comparison", () -> label(ui.compare, "Reviews: 1") && label(ui.compare, "5.00"));
            ui.click(ui.shell, "Submit review");
            edt(() -> {
                field(ui.submit, 0).setText(" CSC207H1 ");
                return null;
            });
            ui.click(ui.submit, "Submit review");
            ui.await("duplicate warning", () -> label(ui.submit, "You have already reviewed CSC207H1 for this term."));
            assertEquals(1, new JsonReviewRepository(directory.resolve("reviews.json")).detailsFor("CSC207H1").size());
            ui.click(ui.shell, "Saved courses");
            ui.await("saved list loaded", () -> button(ui.saved, "Save course").isEnabled());
            assertFalse(edt(() -> button(ui.saved, "Compare course").isEnabled()));
            edt(() -> {
                field(ui.saved, 0).setText("csc207");
                return null;
            });
            ui.click(ui.saved, "Save course");
            ui.select(ui.saved, "CSC207H1");
            ui.await("saved inspector", () -> review(ui.saved).contains("A test of shared"));
            ui.startCompare(ui.saved);
            ui.click(ui.shell, "Saved courses");
            ui.select(ui.saved, "CSC207H1");
            ui.click(ui.saved, "Write review");
            assertEquals("CSC207H1", edt(() -> field(ui.submit, 0).getText()));
        } finally {
            close(ui);
        }
        CourseFlowDriver restarted = open();
        try {
            restarted.click(restarted.shell, "Saved courses");
            restarted.select(restarted.saved, "CSC207H1");
            restarted.await("persistent comment", () -> review(restarted.saved).contains("A test of shared"));
            edt(() -> {
                JComboBox<?> profile = children(restarted.shell, JComboBox.class).get(0);
                profile.setSelectedItem("Second profile");
                button(restarted.shell, "Use profile").doClick(0);
                return null;
            });
            restarted.await("profile isolation", () -> list(restarted.saved).getModel().getSize() == 0
                    && !button(restarted.saved, "Compare course").isEnabled());
        } finally {
            close(restarted);
        }
    }

    @Test
    void legacyReviewKeepsItsTermAndMissingCommentAndAuthorAreReadable() throws Exception {
        Files.writeString(directory.resolve("reviews.json"), "{\"schemaVersion\":1,\"reviews\":[{\"courseCode\":\"CSC207H1\","
                + "\"term\":\"winter\",\"enjoyment\":3,\"difficulty\":2,\"workload\":1,\"comment\":\"\"}]}");
        CourseFlowDriver ui = open();
        try {
            ui.find("csc207", "");
            ui.select(ui.search, "CSC207H1");
            ui.await("unattributed review", () -> review(ui.search).contains("Anonymous   ·   winter"));
            assertTrue(edt(() -> review(ui.search).contains("No written comment.")));
        } finally {
            close(ui);
        }
    }

    @Test
    void manualSubmissionRequiresBothTermControlsAndOpensTheCourseOutsideCurrentResults() throws Exception {
        CourseFlowDriver ui = open();
        try {
            ui.find("mat137", "");
            ui.click(ui.shell, "Submit review");
            edt(() -> {
                field(ui.submit, 0).setText("CSC207");
                ReviewFormDriver.fill(ui.submit, "4", "3", "2");
                children(ui.submit, JComboBox.class).stream().filter(box -> "year".equals(box.getName()))
                        .findFirst().orElseThrow().setSelectedIndex(0);
                return null;
            });
            ui.click(ui.submit, "Submit review");
            ui.await("term validation", () -> label(ui.submit, "Choose the semester and year you took this course."));
            assertFalse(Files.exists(directory.resolve("reviews.json")));
            edt(() -> {
                ReviewFormDriver.fill(ui.submit, "4", "3", "2");
                return null;
            });
            ui.click(ui.submit, "Submit review");
            ui.await("confirmed review", () -> label(ui.submit, "Review submitted for CSC207H1."));
            ui.click(ui.submit, "View course reviews");
            ui.await("new exact search and selection", () -> label(ui.search, "1 review") && review(ui.search).contains("fall 2026"));
            assertEquals("CSC207H1", edt(() -> field(ui.search, 0).getText()));
        } finally {
            close(ui);
        }
    }

    private CourseFlowDriver open() throws Exception {
        return edt(() -> {
            TsvCourseCatalogue catalog = TsvCourseCatalogue.bundledDemo();
            JsonReviewRepository store = new JsonReviewRepository(directory.resolve("reviews.json"));
            ViewManager shell = new AppBuilder(catalog, catalog, "Test catalogue", store, "Local reviews", store,
                    new JsonSavedCourseRepository(directory.resolve("saved.json")), "demo-profile").build();
            JPanel host = new JPanel();
            host.setVisible(false);
            host.add(shell);
            host.addNotify();
            return new CourseFlowDriver(shell, 5);
        });
    }

    private static void close(CourseFlowDriver ui) throws Exception {
        edt(() -> {
            ui.shell.getParent().removeNotify();
            return null;
        });
    }
}
