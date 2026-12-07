package ratemycourse.view.theme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;
import ratemycourse.interfaceadapter.search.SearchViewModel.Row;

/** Two-line result with a leading selection rule and a separate keyboard focus outline. */
public final class CourseListRenderer extends JPanel implements ListCellRenderer<Row> {
    private final JLabel code = DashboardUi.text("", Theme.LABEL, Theme.BLUE);
    private final JLabel title = DashboardUi.text("", Theme.BODY, Theme.INK);

    public CourseListRenderer() {
        super(new BorderLayout(0, Theme.XS));
        add(code, BorderLayout.NORTH);
        add(title, BorderLayout.CENTER);
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends Row> list, Row row, int index,
            boolean selected, boolean focused) {
        Color surface = selected ? Theme.TINT : Theme.PAPER;
        setBackground(surface);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, Theme.XS, 1, 1, focused ? Theme.BLUE : surface),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, selected ? 3 : 0, 1, 0, selected ? Theme.BLUE : Theme.LINE),
                        BorderFactory.createEmptyBorder(Theme.SM, Theme.SM, Theme.SM, Theme.SM))));
        code.setText(row.code);
        title.setText(row.title);
        title.setFont(selected ? Theme.BODY.deriveFont(Font.BOLD) : Theme.BODY);
        setToolTipText(row.label);
        getAccessibleContext().setAccessibleName(row.label);
        return this;
    }
}
