import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.SQLException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Integration test: Boundary value testing of Library.filterByYear.
 * MySQL compares the years, so this test needs the library_test database.
 * The search is always 2000 to 2010. Only the year of the book changes.
 */
class FilterByYearTest {

    @BeforeEach
    void resetDatabase() throws SQLException {
        TestDatabase.reset();
    }

    @ParameterizedTest(name = "book from {0} -> found = {1}")
    @CsvSource({
            "1999, false",
            "2000, true",
            "2001, true",
            "2005, true",
            "2009, true",
            "2010, true",
            "2011, false"
    })
    void yearBoundaries(int year, boolean expected) {
        Administrator.addBook("Boundary Book", "Test Author", "Test", "BVT-1", year);

        boolean found = new Library().filterByYear(2000, 2010).stream()
                .anyMatch(book -> book.getTitle().equals("Boundary Book"));

        assertEquals(expected, found);
    }
}
