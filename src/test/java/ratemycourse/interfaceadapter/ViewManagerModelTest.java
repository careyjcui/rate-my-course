package ratemycourse.interfaceadapter;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import ratemycourse.interfaceadapter.ViewManagerModel.Screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ViewManagerModelTest {
    @Test
    void startsOnSearchAndNotifiesListenersOncePerScreenChange() {
        ViewManagerModel model = new ViewManagerModel();
        List<Screen> visited = new ArrayList<>();
        model.addListener(event -> visited.add(model.getActive()));
        assertEquals(Screen.SEARCH, model.getActive());
        model.navigateTo(Screen.COMPARE);
        model.navigateTo(Screen.COMPARE);
        model.navigateTo(Screen.SEARCH);
        assertEquals(List.of(Screen.COMPARE, Screen.SEARCH), visited);
    }
}
