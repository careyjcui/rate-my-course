package ratemycourse.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class SavedCourseListTest {
    @Test
    void stripsProfileWhitespaceAndPreservesCase() {
        assertEquals("Demo-A", new SavedCourseList(" \tDemo-A\n").getProfileId());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n", "\u2003"})
    void rejectsBlankProfileIdentity(String profile) {
        assertThrows(IllegalArgumentException.class, () -> new SavedCourseList(profile));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "CSC207", "CSC 207H1", "CSC207H1/", "X207H1", "ABCDEF207H1", "CSC207H11"})
    void rejectsIncompleteOrMalformedReferences(String code) {
        SavedCourseList saved = new SavedCourseList("demo");
        assertThrows(IllegalArgumentException.class, () -> saved.add(code));
        assertThrows(IllegalArgumentException.class, () -> saved.contains(code));
        assertThrows(IllegalArgumentException.class, () -> saved.remove(code));
        assertTrue(saved.getCourseCodes().isEmpty());
    }

    @Test
    void maintainsUniqueOrderedMembershipAndAppendsReaddedReferences() {
        SavedCourseList saved = new SavedCourseList("demo", List.of(" csc207h1 ", "MAT237Y1", "CSC207H1"));
        assertEquals(List.of("CSC207H1", "MAT237Y1"), saved.getCourseCodes());
        assertTrue(saved.contains(" cSc207h1 "));
        assertFalse(saved.add("csc207h1"));
        assertFalse(saved.remove("AB123H"));
        assertTrue(saved.remove("csc207h1"));
        assertTrue(saved.add("CSC207H1"));
        assertTrue(saved.add(" ab123h "));
        assertTrue(saved.add("ABCDE456Y1"));
        assertEquals(List.of("MAT237Y1", "CSC207H1", "AB123H", "ABCDE456Y1"), saved.getCourseCodes());
    }

    @Test
    void constructorAndSnapshotsDoNotAliasMutableState() {
        List<String> source = new ArrayList<>(List.of("CSC207H1"));
        SavedCourseList saved = new SavedCourseList("demo", source);
        source.clear();
        List<String> snapshot = saved.getCourseCodes();
        saved.add("MAT237Y1");
        assertEquals(List.of("CSC207H1"), snapshot);
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
    }

    @Test
    void normalizationDoesNotDependOnDefaultLocale() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertEquals("CIV100H1", SavedCourseList.normalizeCourseCode(" civ100h1 "));
        } finally {
            Locale.setDefault(previous);
        }
    }
}
