package ratemycourse.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.util.EnumMap;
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

    public ViewManager(ViewManagerModel model) {
        super(new BorderLayout());
        this.model = model;
        add(navigation, BorderLayout.NORTH);
        add(cards, BorderLayout.CENTER);
        model.addListener(event -> showActive());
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
