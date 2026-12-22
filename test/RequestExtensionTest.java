import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/**
 * Unit test: Decision table testing of Customer.requestExtension.
 * One test per rule.
 */
class RequestExtensionTest {

    private static final String TITLE = "1984";
    private static final LocalDate TODAY = LocalDate.now();

    private final Customer customer = new Customer(
            "Beni", "hash", "e@test.al", "0690000000", "C1", "M1", "Standard", "Customer");

    private Connection connection;
    private PreparedStatement update;
    private ResultSet loan;
    private ResultSet reservations;

    @BeforeEach
    void setUpFakeDatabase() throws SQLException {
        connection = mock(Connection.class);
        update = mock(PreparedStatement.class);
        loan = mock(ResultSet.class);
        reservations = mock(ResultSet.class);
        PreparedStatement findLoan = mock(PreparedStatement.class);
        PreparedStatement findReservations = mock(PreparedStatement.class);

        when(connection.prepareStatement(contains("FROM borrowed"))).thenReturn(findLoan);
        when(connection.prepareStatement(contains("FROM reservations"))).thenReturn(findReservations);
        when(connection.prepareStatement(startsWith("UPDATE borrowed"))).thenReturn(update);
        when(findLoan.executeQuery()).thenReturn(loan);
        when(findReservations.executeQuery()).thenReturn(reservations);
    }

    @Test
    @DisplayName("Rule 1: book is not on loan -> not borrowed")
    void rule1NotBorrowed() throws SQLException {
        when(loan.next()).thenReturn(false);

        String output = requestExtension();

        assertTrue(output.contains("You do not have '1984' borrowed."), output);
        verify(update, never()).executeUpdate();
    }

    @Test
    @DisplayName("Rule 2: loan is overdue -> denied")
    void rule2Overdue() throws SQLException {
        loanDueOn(TODAY.minusDays(1));

        String output = requestExtension();

        assertTrue(output.contains("Request Denied: Book is overdue."), output);
        verify(update, never()).executeUpdate();
    }

    @Test
    @DisplayName("Rule 3: someone else reserved it -> denied")
    void rule3Reserved() throws SQLException {
        loanDueOn(TODAY.plusDays(5));
        reservationsByOthers(1);

        String output = requestExtension();

        assertTrue(output.contains("Request Denied: Another user has reserved this book."), output);
        verify(update, never()).executeUpdate();
    }

    @Test
    @DisplayName("Rule 4: not overdue, not reserved -> 3 days added")
    void rule4Extended() throws SQLException {
        loanDueOn(TODAY.plusDays(5));
        reservationsByOthers(0);

        String output = requestExtension();

        assertTrue(output.contains("Success! Return date extended by 3 days"), output);
        verify(update).setDate(1, Date.valueOf(TODAY.plusDays(8)));
        verify(update).executeUpdate();
    }

    private void loanDueOn(LocalDate dueDate) throws SQLException {
        when(loan.next()).thenReturn(true);
        when(loan.getDate("ReturnDate")).thenReturn(Date.valueOf(dueDate));
        when(loan.getString("ISBN")).thenReturn("TEST-001");
    }

    private void reservationsByOthers(int count) throws SQLException {
        when(reservations.next()).thenReturn(true);
        when(reservations.getInt(1)).thenReturn(count);
    }

    /** Runs the method with the fake database and returns what it printed. */
    private String requestExtension() {
        PrintStream realOutput = System.out;
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        System.setOut(new PrintStream(printed, true, StandardCharsets.UTF_8));
        try (MockedStatic<DatabaseConnector> database = mockStatic(DatabaseConnector.class)) {
            database.when(DatabaseConnector::getConnection).thenReturn(connection);
            customer.requestExtension(TITLE);
        } finally {
            System.setOut(realOutput);
        }
        return printed.toString(StandardCharsets.UTF_8);
    }
}