package ratemycourse.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextPane;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import ratemycourse.interfaceadapter.compare.CompareCoursesViewModel;
import ratemycourse.interfaceadapter.compare.CompareCoursesViewModel.Column;
import ratemycourse.interfaceadapter.compare.CompareCoursesViewModel.ReviewDisplay;
import ratemycourse.view.theme.DashboardUi;
import ratemycourse.view.theme.RatingIndicator;
import ratemycourse.view.theme.Theme;

/** One immutable comparison result. Both cards anchor their rating rows at the same bottom edge. */
final class ComparisonCard {
    private ComparisonCard() {
    }

    static JPanel create(Column course, String name) {
        JPanel card = DashboardUi.card(new BorderLayout(0, Theme.SM), Theme.LG);
        card.getAccessibleContext().setAccessibleName(name);
        JTextPane metadata = new JTextPane() {
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return true;
            }
        };
        metadata.setEditable(false);
        metadata.setBackground(Theme.PAPER);
        metadata.setBorder(null);
        metadata.getAccessibleContext().setAccessibleName(name + " metadata");
        StyledDocument document = metadata.getStyledDocument();
        line(document, course.code, Theme.SECTION, Theme.BLUE, Theme.XS);
        line(document, course.title, Theme.TITLE.deriveFont(24f), Theme.NAVY, Theme.MD);
        line(document, "Faculty: " + course.faculty, Theme.BODY, Theme.INK, Theme.XS);
        line(document, "Credits: " + course.credits, Theme.BODY, Theme.INK, Theme.MD);
        line(document, "Official listings", Theme.LABEL, Theme.MUTED, Theme.XS);
        List<String> links = course.calendarLinks;
        line(document, links.isEmpty() ? CompareCoursesViewModel.MISSING_METADATA : String.join("\n", links),
                Theme.SMALL, Theme.INK, 0);
        metadata.setCaretPosition(0);
        card.add(DashboardUi.scroll(metadata), BorderLayout.CENTER);
        card.add(reviews(course.reviews), BorderLayout.SOUTH);
        return card;
    }

    private static void line(StyledDocument document, String text, Font font, Color color, int spaceAfter) {
        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setFontFamily(style, font.getFamily());
        StyleConstants.setFontSize(style, font.getSize());
        StyleConstants.setBold(style, font.isBold());
        StyleConstants.setForeground(style, color);
        StyleConstants.setSpaceBelow(style, spaceAfter);
        int start = document.getLength();
        try {
            document.insertString(start, text + "\n", style);
            document.setParagraphAttributes(start, text.length(), style, false);
        }
        catch (BadLocationException exception) {
            throw new IllegalStateException("Invalid metadata document position", exception);
        }
    }

    private static JPanel reviews(ReviewDisplay reviews) {
        JPanel panel = DashboardUi.panel(new BorderLayout(0, Theme.SM));
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(Theme.MD, 0, 0, 0)));
        JPanel heading = DashboardUi.panel(new BorderLayout(Theme.SM, 0));
        JLabel count = DashboardUi.section("Reviews: " + reviews.count);
        count.getAccessibleContext().setAccessibleName("Review count");
        heading.add(count, BorderLayout.WEST);
        JLabel note = DashboardUi.text(reviews.note, Theme.SMALL, Theme.MUTED);
        note.setHorizontalAlignment(JLabel.TRAILING);
        note.setToolTipText(reviews.note);
        heading.add(note, BorderLayout.CENTER);
        panel.add(heading, BorderLayout.NORTH);
        JPanel metrics = DashboardUi.panel(new GridLayout(3, 1, 0, Theme.XS));
        metric(metrics, "Enjoyment", reviews.enjoyment);
        metric(metrics, "Difficulty", reviews.difficulty);
        metric(metrics, "Workload", reviews.workload);
        panel.add(metrics, BorderLayout.CENTER);
        return panel;
    }

    private static void metric(JPanel panel, String name, String value) {
        JPanel row = DashboardUi.panel(new BorderLayout(Theme.SM, 0));
        row.setBorder(BorderFactory.createEmptyBorder(Theme.XS, 0, Theme.XS, 0));
        JLabel label = DashboardUi.text(name, Theme.BODY, Theme.INK);
        RatingIndicator rating = new RatingIndicator(name, value);
        label.setLabelFor(rating);
        row.add(label, BorderLayout.WEST);
        row.add(rating, BorderLayout.CENTER);
        panel.add(row);
    }
}
