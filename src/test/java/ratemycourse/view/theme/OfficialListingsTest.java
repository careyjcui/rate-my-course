package ratemycourse.view.theme;

import java.net.URI;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class OfficialListingsTest {
    @Test
    void opensTheExactWebAddressForTheSelectedCourseAndReplacesOldActions() throws Exception {
        String first = "https://artsci.calendar.utoronto.ca/search-courses?page=32";
        String second = "https://example.edu/calendar?course=CSC207H1&year=2026#details";
        BlockingQueue<URI> opened = new LinkedBlockingQueue<>();
        OfficialListings[] panel = new OfficialListings[1];
        SwingUtilities.invokeAndWait(() -> {
            panel[0] = new OfficialListings(uri -> {
                assertFalse(SwingUtilities.isEventDispatchThread());
                opened.add(uri);
            });
            panel[0].setListings("CSC207H1", List.of(first));
            JButton link = (JButton) panel[0].getComponent(0);
            assertEquals("View official listing", link.getText());
            assertEquals(first, link.getToolTipText());
            assertNotNull(link.getInputMap().get(javax.swing.KeyStroke.getKeyStroke("released ENTER")));
            link.doClick(0);
        });
        assertEquals(URI.create(first), opened.poll(5, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            panel[0].setListings("CSC207H1", List.of(first, "file:///tmp/course", second));
            JButton link = (JButton) panel[0].getComponent(0);
            assertEquals(2, link.getComponentPopupMenu().getComponentCount());
            ((JMenuItem) link.getComponentPopupMenu().getComponent(1)).doClick(0);
            panel[0].setListings("PSY100H1", List.of());
            assertEquals(1, panel[0].getComponentCount());
            assertEquals("Official listings: Not provided", ((JLabel) panel[0].getComponent(0)).getText());
        });
        assertEquals(URI.create(second), opened.poll(5, TimeUnit.SECONDS));
    }
}
