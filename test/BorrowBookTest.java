import static org.junit.jupiter.api.Assertions.assertTrue;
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
 * Unit test: Code coverage testing of Customer.borrowBook.
 * Covers every statement and every branch, and gives MC/DC for the two
 * combined conditions.
 */
class BorrowBookTest {

    private static final LocalDate BORROW_DATE = LocalDate.of(2026, 12, 22);
    private static final LocalDate DUE_DATE = LocalDate.of(2026, 12, 29);

    // A Standard member can have 2 books at most.
    private final Customer customer = new Customer(
            "Beni", "hash", "e@test.al", "0690000000", "C1", "M1", "Standard", "Customer");

    private Connection connection;
    private ResultSet loanCount;
    private ResultSet book;
    private ResultSet readyReservation;
    private ResultSet pendingReservations;
    private PreparedStatement markUnavailable;
    private PreparedStatement insertLoan;
    private PreparedStatement completeReservation;

    @BeforeEach
    void setUpFakeDatabase() throws SQLException {
        connection = mock(Connection.class);
        loanCount = fakeQuery("FROM borrowed");
        book = fakeQuery("FROM books");
        readyReservation = fakeQuery("Status = 'Ready'");
        pendingReservations = fakeQuery("Status = 'Pending'");
        markUnavailable = fakeUpdate("UPDATE books");
        insertLoan = fakeUpdate("INSERT INTO borrowed");
        completeReservation = fakeUpdate("SET Status = 'Completed'");

        // Normal starting point: the customer has 1 book and no reservations.
        currentLoans(1);
        when(readyReservation.next()).thenReturn(false);
    }

    @Test
    @DisplayName("Loan limit reached -> refused")
    void loanLimitReached() throws SQLException {
        currentLoans(2);

        String output = borrowBook();

        assertTrue(output.contains("Limit reached!"), output);
        nothingWasSaved();
    }

    @Test
    @DisplayName("Unknown book -> not found")
    void bookNotFound() throws SQLException {
        when(book.next()).thenReturn(false);

        String output = borrowBook();

        assertTrue(output.contains("Book not found: 1984"), output);
        nothingWasSaved();
    }

    @Test
    @DisplayName("MC/DC case A: unavailable, no reservation ready -> refused")
    void caseAUnavailable() throws SQLException {
        bookExists(false);
        pendingReservationsOfCustomer(0);

        String output = borrowBook();

        assertTrue(output.contains("Use 'Reserve Book' to join the queue."), output);
        nothingWasSaved();
    }

    @Test
    @DisplayName("MC/DC case B: available, no reservation ready -> borrowed")
    void caseBAvailable() throws SQLException {
        bookExists(true);

        String output = borrowBook();

        assertTrue(output.contains("borrowed '1984' successfully! Due: 2026-12-29"), output);
        verify(markUnavailable).executeUpdate();
        verify(insertLoan).setDate(4, Date.valueOf(DUE_DATE));
        verify(insertLoan).executeUpdate();
        verify(completeReservation, never()).executeUpdate();
    }

    @Test
    @DisplayName("MC/DC case C: unavailable, but kept for this customer -> borrowed")
    void caseCReservationReady() throws SQLException {
        bookExists(false);
        when(readyReservation.next()).thenReturn(true);
        when(readyReservation.getString("ReservationID")).thenReturn("RES-1");

        String output = borrowBook();

        assertTrue(output.contains("borrowed '1984' successfully!"), output);
        verify(insertLoan).executeUpdate();
        verify(completeReservation).setString(1, "RES-1");
        verify(completeReservation).executeUpdate();
    }

    @Test
    @DisplayName("Unavailable and already in the queue -> told so")
    void alreadyInQueue() throws SQLException {
        bookExists(false);
        pendingReservationsOfCustomer(1);

        String output = borrowBook();

        assertTrue(output.contains("You are already in the reservation queue."), output);
        nothingWasSaved();
    }

    @Test
    @DisplayName("Queue check returns no row -> treated as not in the queue")
    void queueCheckReturnsNoRow() throws SQLException {
        bookExists(false);
        when(pendingReservations.next()).thenReturn(false);

        String output = borrowBook();

        assertTrue(output.contains("Use 'Reserve Book' to join the queue."), output);
        nothingWasSaved();
    }

    @Test
    @DisplayName("Database fails -> error message")
    void databaseError() throws SQLException {
        when(book.next()).thenThrow(new SQLException("fake failure"));

        String output = borrowBook();

        assertTrue(output.contains("Database error during borrow process."), output);
        nothingWasSaved();
    }

    private void currentLoans(int count) throws SQLException {
        when(loanCount.next()).thenReturn(true);
        when(loanCount.getInt(1)).thenReturn(count);
    }

    private void bookExists(boolean available) throws SQLException {
        when(book.next()).thenReturn(true);
        when(book.getString("ISBN")).thenReturn("TEST-001");
        when(book.getBoolean("Availability")).thenReturn(available);
    }

    private void pendingReservationsOfCustomer(int count) throws SQLException {
        when(pendingReservations.next()).thenReturn(true);
        when(pendingReservations.getInt(1)).thenReturn(count);
    }

    private void nothingWasSaved() throws SQLException {
        verify(markUnavailable, never()).executeUpdate();
        verify(insertLoan, never()).executeUpdate();
        verify(completeReservation, never()).executeUpdate();
    }

    private ResultSet fakeQuery(String sqlPart) throws SQLException {
        ResultSet rows = mock(ResultSet.class);
        PreparedStatement statement = fakeUpdate(sqlPart);
        when(statement.executeQuery()).thenReturn(rows);
        return rows;
    }

    private PreparedStatement fakeUpdate(String sqlPart) throws SQLException {
        PreparedStatement statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(contains(sqlPart))).thenReturn(statement);
        return statement;
    }


    private String borrowBook() {
        PrintStream realOutput = System.out;
        PrintStream realErrors = System.err;
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        System.setOut(new PrintStream(printed, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
        try (MockedStatic<DatabaseConnector> database = mockStatic(DatabaseConnector.class)) {
            database.when(DatabaseConnector::getConnection).thenReturn(connection);
            customer.borrowBook("1984", "George Orwell", BORROW_DATE, 7);
        } finally {
            System.setOut(realOutput);
            System.setErr(realErrors);
        }
        return printed.toString(StandardCharsets.UTF_8);
    }
}