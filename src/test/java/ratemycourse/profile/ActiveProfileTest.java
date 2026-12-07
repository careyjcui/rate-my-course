package ratemycourse.profile;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ActiveProfileTest {
    @Test
    void startsWithDefaultAndConfiguredProfileAndCreatesNewSelections() {
        ActiveProfile profiles = new ActiveProfile("  Alice  ");
        assertEquals("Alice", profiles.getId());
        assertTrue(profiles.getProfiles().containsAll(List.of("demo-profile", "Alice")));

        profiles.selectOrCreate("  Bob  ");
        assertEquals("Bob", profiles.getId());
        assertTrue(profiles.getProfiles().contains("Bob"));
    }

    @Test
    void switchingPublishesOneAuthoritativeActiveIdentity() {
        ActiveProfile profiles = new ActiveProfile("demo-profile");
        List<String> changes = new ArrayList<>();
        profiles.addListener(event -> changes.add((String) event.getNewValue()));

        profiles.selectOrCreate("Alice");
        profiles.selectOrCreate("Bob");

        assertEquals("Bob", profiles.getId());
        assertEquals(List.of("Alice", "Bob"), changes);
    }

    @Test
    void rejectsBlankProfileNames() {
        ActiveProfile profiles = new ActiveProfile("demo-profile");
        assertThrows(IllegalArgumentException.class, () -> profiles.selectOrCreate("  "));
        assertEquals("demo-profile", profiles.getId());
    }
}
