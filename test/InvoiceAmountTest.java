import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Unit test: Boundary value testing of the invoice amount (0.01 to 10000). */
class InvoiceAmountTest {

    @ParameterizedTest(name = "{0} -> valid = {1}")
    @CsvSource({
            "0.00,     false",
            "0.01,     true",
            "0.02,     true",
            "5000.00,  true",
            "9999.99,  true",
            "10000.00, true",
            "10000.01, false"
    })
    void amountBoundaries(double amount, boolean expected) {
        assertEquals(expected, Administrator.isValidInvoiceAmount(amount));
    }

    @Test
    @DisplayName("NaN (not a number) -> refused")
    void notANumber() {
        assertFalse(Administrator.isValidInvoiceAmount(Double.parseDouble("NaN")));
    }
}
