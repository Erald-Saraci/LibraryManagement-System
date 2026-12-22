import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Integration test: Customer + DatabaseConnector + the real library_test database.
 * Bottom-up: first the connection, then single methods, then methods in a row.
 */
class LoanIntegrationTest {

    private static final LocalDate TODAY = LocalDate.now();

    private Customer premium;
    private Customer standard;

    @BeforeEach
    void startWithTheSameData() throws SQLException {
        TestDatabase.reset();
        premium = new Customer("premium_test", "hash", "premium@test.local", "0690000002",
                "CID-TEST-1", "MID-TEST-1", "Premium", "CUSTOMER");
        standard = new Customer("standard_test", "hash", "standard@test.local", "0690000003",
                "CID-TEST-2", "MID-TEST-2", "Standard", "CUSTOMER");
    }

    // ---------- Level 1: DatabaseConnector + MySQL ----------

    @Test
    @DisplayName("Level 1: the connector opens the test database")
    void connectsToTestDatabase() throws SQLException {
        assertEquals("library_test", TestDatabase.value("SELECT DATABASE()"));
    }

    // ---------- Level 2: one Customer method + DatabaseConnector + MySQL ----------

    @Test
    @DisplayName("Level 2: borrowBook saves the loan and marks the book unavailable")
    void borrowSavesLoan() throws SQLException {
        String output = run(() -> premium.borrowBook("1984", "George Orwell", TODAY, 7));

        assertTrue(output.contains("borrowed '1984' successfully!"), output);
        assertEquals("0", availability("TEST-001"));
        assertEquals(TODAY.plusDays(7).toString(), dueDate("CID-TEST-1", "TEST-001"));
    }

    @Test
    @DisplayName("Level 2: returnBook removes the loan and makes the book available")
    void returnFreesBook() throws SQLException {
        String output = run(() -> standard.returnBook("Broken April", "Ismail Kadare"));

        assertTrue(output.contains("Book is now available for borrowing."), output);
        assertEquals("1", availability("TEST-005"));
        assertNull(dueDate("CID-TEST-2", "TEST-005"));
    }

    @Test
    @DisplayName("Level 2: requestExtension is denied for an overdue book")
    void extensionDeniedWhenOverdue() throws SQLException {
        String output = run(() -> standard.requestExtension("Broken April"));

        assertTrue(output.contains("Request Denied: Book is overdue."), output);
        assertEquals(TODAY.minusDays(4).toString(), dueDate("CID-TEST-2", "TEST-005"));
    }

    @Test
    @DisplayName("Level 2: requestExtension is denied when someone else is waiting")
    void extensionDeniedWhenReserved() throws SQLException {
        String output = run(() -> premium.requestExtension("Dune"));

        assertTrue(output.contains("Request Denied: Another user has reserved this book."), output);
        assertEquals(TODAY.plusDays(5).toString(), dueDate("CID-TEST-1", "TEST-004"));
    }

    @Test
    @DisplayName("Level 2: showMyBorrowedBooks reads the loan from the database")
    void showsLoansFromDatabase() {
        String output = run(premium::showMyBorrowedBooks);

        assertTrue(output.contains("Dune"), output);
        assertTrue(output.contains("Frank Herbert"), output);
    }

    // ---------- Level 3: several methods in a row ----------

    @Test
    @DisplayName("Level 3: borrow, then extend -> due date moves by 3 days")
    void borrowThenExtend() throws SQLException {
        run(() -> premium.borrowBook("1984", "George Orwell", TODAY, 7));
        String output = run(() -> premium.requestExtension("1984"));

        assertTrue(output.contains("Success!"), output);
        assertEquals(TODAY.plusDays(10).toString(), dueDate("CID-TEST-1", "TEST-001"));
    }

    @Test
    @DisplayName("Level 3: Standard member can have 2 books, the 3rd is refused")
    void standardLimitWithRealLoans() throws SQLException {
        run(() -> standard.borrowBook("1984", "George Orwell", TODAY, 7));
        assertEquals(2, standard.getCurrentBorrowedCount());

        String output = run(() -> standard.borrowBook("Clean Code", "Robert C. Martin", TODAY, 7));

        assertTrue(output.contains("Limit reached!"), output);
        assertEquals(2, standard.getCurrentBorrowedCount());
        assertEquals("1", availability("TEST-002"));
    }

    @Test
    @DisplayName("Level 3: returned book is kept for the next person, who then borrows it")
    void returnThenNextPersonBorrows() throws SQLException {
        run(() -> premium.returnBook("Dune", "Frank Herbert"));
        assertEquals("Ready", reservationStatus("RES-TEST-1"));
        assertEquals("0", availability("TEST-004"));

        String output = run(() -> standard.borrowBook("Dune", "Frank Herbert", TODAY, 7));

        assertTrue(output.contains("borrowed 'Dune' successfully!"), output);
        assertEquals("Completed", reservationStatus("RES-TEST-1"));
        assertEquals(TODAY.plusDays(7).toString(), dueDate("CID-TEST-2", "TEST-004"));
    }

    // ---------- Helpers ----------

    private static String availability(String isbn) throws SQLException {
        return TestDatabase.value("SELECT CAST(Availability AS SIGNED) FROM books WHERE ISBN = ?", isbn);
    }

    private static String dueDate(String customerId, String isbn) throws SQLException {
        return TestDatabase.value(
                "SELECT DATE_FORMAT(ReturnDate, '%Y-%m-%d') FROM borrowed WHERE CID = ? AND ISBN = ?",
                customerId, isbn);
    }

    private static String reservationStatus(String reservationId) throws SQLException {
        return TestDatabase.value(
                "SELECT Status FROM reservations WHERE ReservationID = ?", reservationId);
    }

    private static String run(Runnable action) {
        PrintStream realOutput = System.out;
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        System.setOut(new PrintStream(printed, true, StandardCharsets.UTF_8));
        try {
            action.run();
        } finally {
            System.setOut(realOutput);
        }
        return printed.toString(StandardCharsets.UTF_8);
    }
}