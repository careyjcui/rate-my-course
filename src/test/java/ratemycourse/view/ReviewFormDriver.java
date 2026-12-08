package ratemycourse.view;

import java.awt.Component;
import java.awt.Container;
import javax.swing.JComboBox;
import javax.swing.JLabel;

/** Drives the real labelled controls without depending on their layout order. */
public final class ReviewFormDriver {
    private ReviewFormDriver() {
    }

    public static void fill(Container form, String enjoyment, String difficulty, String workload) {
        choose(form, "Semester", "Fall");
        choose(form, "Year", "2026");
        choose(form, "Enjoyment", enjoyment);
        choose(form, "Difficulty", difficulty);
        choose(form, "Workload", workload);
    }

    private static void choose(Container form, String label, String value) {
        JComboBox<?> box = find(form, label);
        if (box == null) {
            throw new AssertionError("Missing control: " + label);
        }
        box.setSelectedItem(value);
    }

    private static JComboBox<?> find(Container parent, String text) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JLabel && text.equals(((JLabel) child).getText())
                    && ((JLabel) child).getLabelFor() instanceof JComboBox) {
                return (JComboBox<?>) ((JLabel) child).getLabelFor();
            }
            if (child instanceof Container) {
                JComboBox<?> nested = find((Container) child, text);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }
}
