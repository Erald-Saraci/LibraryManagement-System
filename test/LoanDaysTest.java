import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Unit test: Boundary value testing of Customer.isValidLoanDays.
 * Valid range: 1 to 30 days. Both sides of the range are invalid.
 */
class LoanDaysTest {

    @ParameterizedTest(name = "{0} days -> {1} ({2})")
    @CsvSource({
            "0,  false, just below the minimum",
            "1,  true,  minimum",
            "2,  true,  just above the minimum",
            "15, true,  normal value",
            "29, true,  just below the maximum",
            "30, true,  maximum",
            "31, false, just above the maximum"
    })
    void checksLoanDays(int days, boolean expected, String reason) {
        assertEquals(expected, Customer.isValidLoanDays(days), reason);
    }
}