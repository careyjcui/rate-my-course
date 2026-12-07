package ratemycourse.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.util.EnumMap;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import ratemycourse.interfaceadapter.ViewManagerModel;
import ratemycourse.interfaceadapter.ViewManagerModel.Screen;

/** Owns the navigation bar and one persistent card per registered use-case view. */
public final class ViewManager extends JPanel {
    private final CardLayout layout = new CardLayout();
    private final JPanel cards = new JPanel(layout);
    private final JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEADING));
    private final ButtonGroup group = new ButtonGroup();
    private final EnumMap<Screen, JToggleButton> buttons = new EnumMap<>(Screen.class);
    private final ViewManagerModel model;
    private final ratemycourse.profile.ActiveProfile activeProfile;
    private final JComboBox<String> profileSelector = new JComboBox<>();
    private boolean refreshingProfiles;

    public ViewManager(ViewManagerModel model) {
        this(model, new ratemycourse.profile.ActiveProfile("demo-profile"));
    }

    public ViewManager(ViewManagerModel model, ratemycourse.profile.ActiveProfile activeProfile) {
        super(new BorderLayout());
        this.model = model;
        this.activeProfile = activeProfile;
        JPanel shell = new JPanel(new BorderLayout());
        shell.add(navigation, BorderLayout.CENTER);
        JPanel profile = new JPanel(new FlowLayout(FlowLayout.TRAILING));
        profile.add(new JLabel("Active profile:"));
        profileSelector.setEditable(true);
        refreshProfiles();
        profileSelector.addActionListener(event -> {
            Object selected = profileSelector.getSelectedItem();
            if (!refreshingProfiles && selected != null && !selected.toString().isBlank()) {
                try {
                    activeProfile.selectOrCreate(selected.toString());
                } catch (IllegalArgumentException exception) {
                    JOptionPane.showMessageDialog(this, "Enter a nonblank profile name.", "Profile", JOptionPane.WARNING_MESSAGE);
                }
            }
        });
        profile.add(profileSelector);
        shell.add(profile, BorderLayout.EAST);
        add(shell, BorderLayout.NORTH);
        add(cards, BorderLayout.CENTER);
        activeProfile.addListener(event -> refreshProfiles());
        model.addListener(event -> showActive());
    }

    private void refreshProfiles() {
        String current = activeProfile.getId();
        refreshingProfiles = true;
        profileSelector.removeAllItems();
        activeProfile.getProfiles().stream().sorted().forEach(profileSelector::addItem);
        profileSelector.setSelectedItem(current);
        refreshingProfiles = false;
    }

    public void addView(Screen screen, JPanel view) {
        if (buttons.containsKey(screen)) {
            throw new IllegalArgumentException("Screen already registered: " + screen);
        }
        JToggleButton button = new JToggleButton(screen.title);
        button.addActionListener(event -> model.navigateTo(screen));
        buttons.put(screen, button);
        group.add(button);
        navigation.add(button);
        cards.add(view, screen.name());
        if (screen == model.getActive()) {
            showActive();
        }
    }

    private void showActive() {
        Screen active = model.getActive();
        buttons.get(active).setSelected(true);
        layout.show(cards, active.name());
    }
}
