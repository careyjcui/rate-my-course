package ratemycourse.view;

import java.awt.GridLayout;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.BorderFactory;
import javax.swing.border.Border;
import javax.swing.JPanel;
import ratemycourse.view.theme.DashboardUi;
import ratemycourse.view.theme.Theme;

/** Course shortcuts keep navigation in the composition root. */
public final class CourseInspectorActions extends JPanel {
    private final JButton compare = DashboardUi.secondary("Compare course");
    private final JButton write = DashboardUi.secondary("Write review");
    private String code;

    public CourseInspectorActions(Consumer<String> startComparison, Consumer<String> startReview) {
        super(new GridLayout(1, 2, Theme.XS, 0));
        setOpaque(false);
        Border padding = BorderFactory.createEmptyBorder(Theme.SM, Theme.SM, Theme.SM, Theme.SM);
        compare.setBorder(padding);
        write.setBorder(padding);
        add(compare);
        add(write);
        compare.addActionListener(event -> startComparison.accept(code));
        write.addActionListener(event -> startReview.accept(code));
        select(null);
    }

    void select(String selected) {
        code = selected;
        compare.setEnabled(code != null);
        write.setEnabled(code != null);
    }
}
