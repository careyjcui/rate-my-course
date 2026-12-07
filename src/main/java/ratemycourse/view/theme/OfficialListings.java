package ratemycourse.view.theme;

import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.font.TextAttribute;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingWorker;

/** Keyboard-accessible calendar links. A single row also accommodates courses listed by several calendars. */
public final class OfficialListings extends JPanel {
    @FunctionalInterface
    interface Browser {
        void open(URI uri) throws IOException;
    }

    private final Browser browser;

    public OfficialListings() {
        this(uri -> Desktop.getDesktop().browse(uri));
    }

    OfficialListings(Browser browser) {
        super(new FlowLayout(FlowLayout.LEADING, 0, 0));
        this.browser = browser;
        setOpaque(false);
    }

    public void setListings(String code, List<String> addresses) {
        removeAll();
        List<URI> links = new ArrayList<>();
        for (String address : addresses) {
            try {
                URI uri = URI.create(address);
                if (uri.getHost() != null && ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) {
                    links.add(uri);
                }
            }
            catch (IllegalArgumentException ignored) {
                // A malformed catalogue address cannot be opened as a web page.
            }
        }
        if (links.isEmpty()) {
            String message = addresses.isEmpty() ? "Official listings: Not provided" : "Official listing address unavailable";
            add(DashboardUi.text(message, Theme.SMALL, Theme.MUTED));
        }
        else {
            add(linkButton(code, links));
        }
        revalidate();
        repaint();
    }

    private JButton linkButton(String code, List<URI> links) {
        boolean single = links.size() == 1;
        String title = single ? "View official listing" : "View official listings (" + links.size() + ")";
        JButton link = new JButton(title);
        link.getAccessibleContext().setAccessibleName(title + " for " + code);
        link.setFont(Theme.ACTION.deriveFont(Map.of(TextAttribute.UNDERLINE, TextAttribute.UNDERLINE_ON)));
        link.setForeground(Theme.BLUE);
        link.setContentAreaFilled(false);
        link.setBorder(BorderFactory.createEmptyBorder(Theme.XS, Theme.XS, Theme.XS, Theme.XS));
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.getInputMap().put(KeyStroke.getKeyStroke("pressed ENTER"), "pressed");
        link.getInputMap().put(KeyStroke.getKeyStroke("released ENTER"), "released");
        if (single) {
            URI uri = links.get(0);
            link.setToolTipText(uri.toString());
            link.addActionListener(event -> open(uri));
        }
        else {
            JPopupMenu menu = new JPopupMenu();
            for (URI uri : links) {
                JMenuItem item = new JMenuItem("Listing " + (menu.getComponentCount() + 1) + " · " + uri.getHost());
                item.setFont(Theme.BODY);
                item.setToolTipText(uri.toString());
                item.addActionListener(event -> open(uri));
                menu.add(item);
            }
            link.setComponentPopupMenu(menu);
            link.addActionListener(event -> menu.show(link, 0, link.getHeight()));
        }
        return link;
    }

    private void open(URI uri) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws IOException {
                browser.open(uri);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                }
                catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
                catch (ExecutionException exception) {
                    JTextField address = new JTextField(uri.toString(), 32);
                    address.setEditable(false);
                    address.selectAll();
                    JOptionPane.showMessageDialog(OfficialListings.this,
                            new Object[]{"Copy this address into your browser to open the listing.", address},
                            "Official course listing", JOptionPane.INFORMATION_MESSAGE);
                }
            }
        }.execute();
    }
}
