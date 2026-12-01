package ratemycourse.interfaceadapter.search;

import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import ratemycourse.entity.Course;
import ratemycourse.usecase.gateway.CourseSearchPage;
import ratemycourse.usecase.gateway.DataAccessException;
import ratemycourse.usecase.search.CourseData;
import ratemycourse.usecase.search.SearchCourses;
import ratemycourse.usecase.search.SearchInputBoundary;
import ratemycourse.usecase.search.SearchRequest;
import ratemycourse.usecase.search.SearchResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchPresentationTest {
    @Test
    void emptyPageRetainsTheTotalWithoutDisplayingAnInvalidRange() {
        SearchViewModel model = new SearchViewModel();
        new SearchPresenter(model).present(SearchResponse.success(List.of(), 20,
                new SearchRequest("", "", 0, 2, 20)));
        assertTrue(model.getState().status.contains("20 matching courses"));
        assertTrue(model.getState().status.contains("no results on page 2"));
        assertFalse(model.getState().status.contains("21–20"));
    }

    @Test
    void presenterFormatsMissingMetadataAndRetainsZeroCreditsAndOfficialLinks() {
        SearchViewModel model = new SearchViewModel();
        CourseData missing = new CourseData(new Course("CSC207H1", "", "", null, List.of()));
        String listing = "https://example.org/aps111";
        CourseData zero = new CourseData(new Course("APS111H1", "Engineering", "Applied Science",
                BigDecimal.ZERO, List.of(listing)));

        new SearchPresenter(model).present(SearchResponse.success(List.of(missing, zero), 2,
                new SearchRequest("", "", 0)));

        SearchViewModel.Row missingRow = model.getState().courses.get(0);
        assertEquals("CSC207H1 — Not provided", missingRow.label);
        assertTrue(missingRow.details.contains("Faculty: Not provided\n"));
        assertTrue(missingRow.details.contains("Credits: Not provided\n"));
        assertTrue(missingRow.details.contains("Description not provided by the public catalog."));
        assertTrue(missingRow.details.contains("Official listings:\nNot provided"));
        String zeroDetails = model.getState().courses.get(1).details;
        assertTrue(zeroDetails.contains("Credits: 0\n"));
        assertTrue(zeroDetails.contains("Official listings:\n" + listing));
    }

    @Test
    void outputBoundaryReplacesFailureWithRetryResultsAndClearsOldResultsOnLaterSearches() {
        SearchViewModel viewModel = new SearchViewModel();
        List<SearchViewModel.State> published = new ArrayList<>();
        PropertyChangeListener listener = event -> published.add((SearchViewModel.State) event.getNewValue());
        viewModel.addListener(listener);
        AtomicBoolean unavailable = new AtomicBoolean(true);
        SearchInputBoundary search = new SearchCourses((query, page, pageSize) -> {
            if (unavailable.get()) {
                throw new DataAccessException("Offline", new IOException("Offline"));
            }
            List<Course> courses = query.equals("nonexistent") ? List.of()
                    : List.of(new Course("CSC207H1", "Software Design", "Arts & Science", null, List.of()));
            return new CourseSearchPage(courses, courses.size(), page, pageSize);
        }, new SearchPresenter(viewModel));
        SearchRequest request = new SearchRequest("CSC207", "", 0);

        search.execute(request);
        assertFalse(viewModel.getState().error.isEmpty());
        assertEquals(List.of(viewModel.getState()), published);

        unavailable.set(false);
        search.execute(request);
        assertTrue(viewModel.getState().error.isEmpty());
        assertEquals("CSC207H1", viewModel.getState().courses.get(0).code);
        assertEquals(viewModel.getState(), published.get(1));

        search.execute(new SearchRequest("nonexistent", "", 0));
        assertTrue(viewModel.getState().error.isEmpty());
        assertTrue(viewModel.getState().courses.isEmpty());
        assertEquals(viewModel.getState(), published.get(2));

        viewModel.removeListener(listener);
        unavailable.set(true);
        search.execute(request);
        assertFalse(viewModel.getState().error.isEmpty());
        assertTrue(viewModel.getState().courses.isEmpty());
        assertEquals(3, published.size());
    }
}
