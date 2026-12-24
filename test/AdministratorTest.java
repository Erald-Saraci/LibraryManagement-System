import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.when;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit test: fines, the list of borrowed books, the master password and the admin details. */
class AdministratorTest {

    private final FakeDatabase database = new FakeDatabase();

    @Test
    @DisplayName("One book is 4 days late -> fine of $2.0")
    void overdueFine() throws SQLException {
        ResultSet rows = database.query("FROM borrowed");
        when(rows.next()).thenReturn(true, false);
        when(rows.getString("Username")).thenReturn("anna");
        when(rows.getString("Title")).thenReturn("Emma");
        when(rows.getDate("ReturnDate")).thenReturn(Date.valueOf(LocalDate.now().minusDays(4)));

        String output = database.run(Administrator::calculateOverdueFines);

        assertTrue(output.contains("User: anna"), output);
        assertTrue(output.contains("Days Overdue: 4"), output);
        assertTrue(output.contains("Fine: $2.0"), output);
    }

    @Test
    @DisplayName("Nothing is late -> message")
    void nothingOverdue() throws SQLException {
        database.query("FROM borrowed");

        String output = database.run(Administrator::calculateOverdueFines);

        assertTrue(output.contains("No books are currently overdue."), output);
    }

    @Test
    @DisplayName("Fines, database fails -> error message")
    void finesDatabaseError() throws SQLException {
        database.failOn("FROM borrowed");

        String output = database.run(Administrator::calculateOverdueFines);

        assertTrue(output.contains("Database error checking fines."), output);
    }

    @Test
    @DisplayName("One borrowed book -> it is listed")
    void borrowedBooks() throws SQLException {
        ResultSet rows = database.query("FROM borrowed");
        when(rows.next()).thenReturn(true, false);
        when(rows.getString("Username")).thenReturn("anna");
        when(rows.getString("Title")).thenReturn("Emma");

        String output = database.run(Administrator::showAllBorrowedBooks);

        assertTrue(output.contains("Customer:    anna"), output);
        assertTrue(output.contains("Title:       Emma"), output);
    }

    @Test
    @DisplayName("Nothing is borrowed -> message")
    void nothingBorrowed() throws SQLException {
        database.query("FROM borrowed");

        String output = database.run(Administrator::showAllBorrowedBooks);

        assertTrue(output.contains("No books are currently borrowed."), output);
    }

    @Test
    @DisplayName("Borrowed books, database fails -> error message")
    void borrowedDatabaseError() throws SQLException {
        database.failOn("FROM borrowed");

        String output = database.run(Administrator::showAllBorrowedBooks);

        assertTrue(output.contains("Database error fetching borrowed books."), output);
    }

    @Test
    @DisplayName("Master password: only the right one is accepted")
    void masterPassword() {
        String masterPassword = System.getenv("ADMIN_MASTER_PASSWORD");
        assumeTrue(masterPassword != null, "Skipped: run this test with Maven.");
        UserRegistration registration = new UserRegistration();

        assertTrue(registration.checkAdminPass(masterPassword));
        assertFalse(registration.checkAdminPass("wrong password"));
    }

    @Test
    @DisplayName("Admin ID and toString show the admin details")
    void details() {
        Administrator admin = new Administrator(
                "boss", "hash", "boss@test.local", "0690000001", "AID-1", "ADMIN");

        assertEquals("AID-1", admin.getAdminID());
        assertEquals("Username: boss, Email: boss@test.local, Phone Number: 0690000001, "
                + "Admin ID: AID-1, Status: ADMIN", admin.toString());
    }
}
