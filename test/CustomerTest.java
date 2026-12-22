import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/**
 * Unit test: the other loan methods of Customer.
 */
class CustomerTest {

    private final Customer customer = newCustomer("Standard");

    private Connection connection;
    private ResultSet loan;
    private ResultSet queue;
    private PreparedStatement deleteLoan;
    private PreparedStatement markReady;
    private PreparedStatement markAvailable;

    @BeforeEach
    void setUpFakeDatabase() throws SQLException {
        connection = mock(Connection.class);
        loan = fakeQuery("SELECT br.ISBN");
        queue = fakeQuery("FROM reservations r");
        deleteLoan = fakeStatement("DELETE FROM borrowed");
        markReady = fakeStatement("SET Status = 'Ready'");
        markAvailable = fakeStatement("SET Availability = true");
    }

    // ---------- Getters, setter and toString ----------

    @Test
    @DisplayName("Getters return the values given to the constructor")
    void gettersReturnConstructorValues() {
        assertEquals("C1", customer.getCustomerID());
        assertEquals("M1", customer.getMembershipID());
    }

    @Test
    @DisplayName("setCustomerID changes the ID")
    void setCustomerIdChangesId() {
        customer.setCustomerID("C2");

        assertEquals("C2", customer.getCustomerID());
    }

    @Test
    @DisplayName("toString shows the profile without the password hash")
    void toStringHidesPasswordHash() {
        String text = customer.toString();

        assertTrue(text.contains("Username: Beni"), text);
        assertTrue(text.contains("Customer ID: C1"), text);
        assertTrue(text.contains("Membership ID: M1"), text);
        assertFalse(text.contains("secret-hash"), text);
    }

    // ---------- getCurrentBorrowedCount ----------

    @Test
    @DisplayName("getCurrentBorrowedCount returns the number from the database")
    void countsLoans() throws SQLException {
        ResultSet count = fakeQuery("SELECT COUNT(*) FROM borrowed");
        when(count.next()).thenReturn(true);
        when(count.getInt(1)).thenReturn(2);

        try (MockedStatic<DatabaseConnector> database = mockStatic(DatabaseConnector.class)) {
            database.when(DatabaseConnector::getConnection).thenReturn(connection);
            assertEquals(2, customer.getCurrentBorrowedCount());
        }
    }

    @Test
    @DisplayName("Premium member with 5 books cannot borrow a 6th")
    void premiumLimitIsFive() throws SQLException {
        ResultSet count = fakeQuery("SELECT COUNT(*) FROM borrowed");
        when(count.next()).thenReturn(true);
        when(count.getInt(1)).thenReturn(5);

        String output = run(() -> newCustomer("Premium")
                .borrowBook("1984", "George Orwell", LocalDate.now(), 7));

        assertTrue(output.contains("Premium membership (max 5 books)"), output);
    }

    // ---------- returnBook ----------

    @Test
    @DisplayName("returnBook: customer does not have the book -> nothing is deleted")
    void returnWithoutLoan() throws SQLException {
        when(loan.next()).thenReturn(false);

        String output = run(() -> customer.returnBook("1984", "George Orwell"));

        assertTrue(output.contains("No borrowed record found for '1984'"), output);
        verify(deleteLoan, never()).executeUpdate();
    }

    @Test
    @DisplayName("returnBook: nobody is waiting -> book becomes available")
    void returnWithEmptyQueue() throws SQLException {
        customerHasTheBook();
        when(queue.next()).thenReturn(false);

        String output = run(() -> customer.returnBook("1984", "George Orwell"));

        assertTrue(output.contains("returned '1984' successfully!"), output);
        assertTrue(output.contains("Book is now available for borrowing."), output);
        verify(deleteLoan).executeUpdate();
        verify(markAvailable).executeUpdate();
        verify(markReady, never()).executeUpdate();
    }

    @Test
    @DisplayName("returnBook: someone is waiting -> book is kept for them")
    void returnWithSomeoneWaiting() throws SQLException {
        customerHasTheBook();
        when(queue.next()).thenReturn(true);
        when(queue.getString("CID")).thenReturn("C9");
        when(queue.getString("ReservationID")).thenReturn("RES-9");
        when(queue.getString("Username")).thenReturn("ana");

        String output = run(() -> customer.returnBook("1984", "George Orwell"));

        assertTrue(output.contains("Next in queue: ana"), output);
        verify(deleteLoan).executeUpdate();
        verify(markReady).setString(1, "RES-9");
        verify(markReady).executeUpdate();
        verify(markAvailable, never()).executeUpdate();
    }

    @Test
    @DisplayName("returnBook: database fails -> error message")
    void returnWithDatabaseError() throws SQLException {
        when(loan.next()).thenThrow(new SQLException("fake failure"));

        String output = run(() -> customer.returnBook("1984", "George Orwell"));

        assertTrue(output.contains("Database error during return process."), output);
        verify(deleteLoan, never()).executeUpdate();
    }

    // ---------- showMyBorrowedBooks ----------

    @Test
    @DisplayName("showMyBorrowedBooks: one loan -> its details are printed")
    void showsLoan() throws SQLException {
        ResultSet books = fakeQuery("SELECT b.Title, b.Author, br.BorrowDate");
        when(books.next()).thenReturn(true, false);
        when(books.getString("Title")).thenReturn("1984");
        when(books.getString("Author")).thenReturn("George Orwell");
        when(books.getString("BorrowDate")).thenReturn("2026-12-22");
        when(books.getString("ReturnDate")).thenReturn("2026-12-29");

        String output = run(customer::showMyBorrowedBooks);

        assertTrue(output.contains("1984"), output);
        assertTrue(output.contains("George Orwell"), output);
        assertTrue(output.contains("2026-12-29"), output);
        assertFalse(output.contains("You have no books"), output);
    }

    @Test
    @DisplayName("showMyBorrowedBooks: no loans -> says so")
    void showsNoLoans() throws SQLException {
        ResultSet books = fakeQuery("SELECT b.Title, b.Author, br.BorrowDate");
        when(books.next()).thenReturn(false);

        String output = run(customer::showMyBorrowedBooks);

        assertTrue(output.contains("You have no books currently borrowed."), output);
    }

    @Test
    @DisplayName("showMyBorrowedBooks: database fails -> error message")
    void showWithDatabaseError() throws SQLException {
        when(connection.prepareStatement(anyString())).thenThrow(new SQLException("fake failure"));

        String output = run(customer::showMyBorrowedBooks);

        assertTrue(output.contains("Database error fetching borrowed books."), output);
    }

    // ---------- Helpers ----------

    private static Customer newCustomer(String membershipType) {
        return new Customer("Beni", "secret-hash", "e@test.al", "0690000000",
                "C1", "M1", membershipType, "Customer");
    }

    private void customerHasTheBook() throws SQLException {
        when(loan.next()).thenReturn(true);
        when(loan.getString("ISBN")).thenReturn("TEST-001");
    }

    private ResultSet fakeQuery(String sqlPart) throws SQLException {
        ResultSet rows = mock(ResultSet.class);
        PreparedStatement statement = fakeStatement(sqlPart);
        when(statement.executeQuery()).thenReturn(rows);
        return rows;
    }

    private PreparedStatement fakeStatement(String sqlPart) throws SQLException {
        PreparedStatement statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(contains(sqlPart))).thenReturn(statement);
        return statement;
    }


    private String run(Runnable action) {
        PrintStream realOutput = System.out;
        PrintStream realErrors = System.err;
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        System.setOut(new PrintStream(printed, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
        try (MockedStatic<DatabaseConnector> database = mockStatic(DatabaseConnector.class)) {
            database.when(DatabaseConnector::getConnection).thenReturn(connection);
            action.run();
        } finally {
            System.setOut(realOutput);
            System.setErr(realErrors);
        }
        return printed.toString(StandardCharsets.UTF_8);
    }
}