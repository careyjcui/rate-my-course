package ratemycourse.view.theme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;

/** Two-line result with a leading selection rule and a separate keyboard focus outline. */
public final class CourseListRenderer<T> extends JPanel implements ListCellRenderer<T> {
    private final JLabel code = DashboardUi.text("", Theme.LABEL, Theme.BLUE);
    private final JLabel title = DashboardUi.text("", Theme.BODY, Theme.INK);

    private final Function<T, String> courseCode;
    private final Function<T, String> courseTitle;

    public CourseListRenderer(Function<T, String> courseCode, Function<T, String> courseTitle) {
        super(new BorderLayout(0, Theme.XS));
        this.courseCode = courseCode;
        this.courseTitle = courseTitle;
        add(code, BorderLayout.NORTH);
        add(title, BorderLayout.CENTER);
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends T> list, T row, int index,
            boolean selected, boolean focused) {
        Color surface = selected ? Theme.TINT : Theme.PAPER;
        setBackground(surface);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, Theme.XS, 1, 1, focused ? Theme.BLUE : surface),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, selected ? 3 : 0, 1, 0, selected ? Theme.BLUE : Theme.LINE),
                        BorderFactory.createEmptyBorder(Theme.SM, Theme.SM, Theme.SM, Theme.SM))));
        code.setText(courseCode.apply(row));
        title.setText(courseTitle.apply(row));
        title.setFont(selected ? Theme.BODY.deriveFont(Font.BOLD) : Theme.BODY);
        String description = code.getText() + " — " + title.getText();
        setToolTipText(description);
        getAccessibleContext().setAccessibleName(description);
        return this;
    }
}
