import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Integration test: Administrator and Customer + DatabaseConnector + the real library_test database.
 * Bottom-up: first the connection, then single methods, then methods in a row.
 */
class CatalogueIntegrationTest {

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
    @DisplayName("Level 1: the connector reads the 6 starting books")
    void readsStartingBooks() throws SQLException {
        assertEquals("6", TestDatabase.value("SELECT COUNT(*) FROM books"));
    }

    // ---------- Level 2: one method + DatabaseConnector + MySQL ----------

    @Test
    @DisplayName("Level 2: addBook saves the new book as available")
    void addSavesBook() throws SQLException {
        run(() -> Administrator.addBook("Emma", "Jane Austen", "Romance", "NEW-1", 1815));

        assertEquals("Emma", bookColumn("Title", "NEW-1"));
        assertEquals("1815", bookColumn("PublishYear", "NEW-1"));
        assertEquals("1", bookColumn("CAST(Availability AS SIGNED)", "NEW-1"));
    }

    @Test
    @DisplayName("Level 2: addBook refuses an ISBN that is already used")
    void addRefusesDuplicate() throws SQLException {
        String output = run(() -> Administrator.addBook("Emma", "Jane Austen", "Romance", "TEST-001", 1815));

        assertTrue(output.contains("already exists!"), output);
        assertEquals("1984", bookColumn("Title", "TEST-001"));
    }

    @Test
    @DisplayName("Level 2: removeBook deletes a book nobody has borrowed")
    void removeDeletesBook() throws SQLException {
        run(() -> Administrator.removeBook("1984", "George Orwell"));

        assertNull(bookColumn("Title", "TEST-001"));
    }

    @Test
    @DisplayName("Level 2: removeBook cannot delete a book that is on loan")
    void removeKeepsBorrowedBook() throws SQLException {
        String output = run(() -> Administrator.removeBook("Dune", "Frank Herbert"));

        assertTrue(output.contains("Database error removing book."), output);
        assertEquals("Dune", bookColumn("Title", "TEST-004"));
    }

    @Test
    @DisplayName("Level 2: the update methods change the right columns")
    void updatesChangeColumns() throws SQLException {
        run(() -> Administrator.updateBookGenre("1984", "George Orwell", "Classic"));
        run(() -> Administrator.updateBookYear("1984", "George Orwell", 1950));
        run(() -> Administrator.updateBookAvailability("1984", "George Orwell", false));

        assertEquals("Classic", bookColumn("Genre", "TEST-001"));
        assertEquals("1950", bookColumn("PublishYear", "TEST-001"));
        assertEquals("0", bookColumn("CAST(Availability AS SIGNED)", "TEST-001"));
    }

    @Test
    @DisplayName("Level 2: reserveBook saves a pending reservation")
    void reserveSavesReservation() throws SQLException {
        String output = run(() -> premium.reserveBook("Broken April", "Ismail Kadare"));

        assertTrue(output.contains("Success! Reserved 'Broken April'."), output);
        assertEquals("Pending", reservationStatus("CID-TEST-1", "TEST-005"));
    }

    @Test
    @DisplayName("Level 2: cancelReservation marks the reservation as cancelled")
    void cancelMarksReservation() throws SQLException {
        run(() -> standard.cancelReservation("Dune"));

        assertEquals("Cancelled", reservationStatus("CID-TEST-2", "TEST-004"));
    }

    // ---------- Level 3: several methods in a row ----------

    @Test
    @DisplayName("Level 3: add a book, change its title and author, then remove it")
    void addUpdateRemove() throws SQLException {
        run(() -> Administrator.addBook("Ema", "J. Austen", "Romance", "NEW-1", 1815));
        run(() -> Administrator.updateBookTitle("Ema", "J. Austen", "Emma"));
        run(() -> Administrator.updateBookAuthor("Emma", "J. Austen", "Jane Austen"));
        assertEquals("Emma", bookColumn("Title", "NEW-1"));
        assertEquals("Jane Austen", bookColumn("Author", "NEW-1"));

        String output = run(() -> Administrator.removeBook("Emma", "Jane Austen"));

        assertTrue(output.contains("Success! Removed book: Emma"), output);
        assertNull(bookColumn("Title", "NEW-1"));
    }

    @Test
    @DisplayName("Level 3: reserve a taken book -> it is ready when the other person returns it")
    void reserveThenReturn() throws SQLException {
        run(() -> premium.reserveBook("Broken April", "Ismail Kadare"));

        String output = run(() -> standard.returnBook("Broken April", "Ismail Kadare"));

        assertTrue(output.contains("Next in queue: premium_test"), output);
        assertEquals("Ready", reservationStatus("CID-TEST-1", "TEST-005"));
    }

    // ---------- Helpers ----------

    private static String bookColumn(String column, String isbn) throws SQLException {
        return TestDatabase.value("SELECT " + column + " FROM books WHERE ISBN = ?", isbn);
    }

    private static String reservationStatus(String customerId, String isbn) throws SQLException {
        return TestDatabase.value(
                "SELECT Status FROM reservations WHERE CID = ? AND ISBN = ?", customerId, isbn);
    }

    private static String run(Runnable action) {
        PrintStream realOutput = System.out;
        PrintStream realErrors = System.err;
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        System.setOut(new PrintStream(printed, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
        try {
            action.run();
        } finally {
            System.setOut(realOutput);
            System.setErr(realErrors);
        }
        return printed.toString(StandardCharsets.UTF_8);
    }
}