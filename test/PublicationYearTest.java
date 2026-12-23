import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Unit test: Boundary value testing of Book.isValidPublicationYear.
 * Valid range: 0 to 3000. Both sides of the range are invalid.
 */
class PublicationYearTest {

    @ParameterizedTest(name = "year {0} -> {1} ({2})")
    @CsvSource({
            "-1,   false, just below the minimum",
            "0,    true,  minimum",
            "1,    true,  just above the minimum",
            "1500, true,  normal value",
            "2999, true,  just below the maximum",
            "3000, true,  maximum",
            "3001, false, just above the maximum"
    })
    void checksPublicationYear(int year, boolean expected, String reason) {
        assertEquals(expected, Book.isValidPublicationYear(year), reason);
    }
}