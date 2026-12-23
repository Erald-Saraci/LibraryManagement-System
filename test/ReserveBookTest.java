import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit test: Decision table testing of Customer.reserveBook.
 * One test per rule.
 */
class ReserveBookTest {

    private final Customer customer = new Customer(
            "ana", "hash", "a@test.al", "0690000000", "C1", "M1", "Standard", "Customer");

    private FakeDatabase database;
    private ResultSet book;
    private ResultSet pendingCount;
    private PreparedStatement insertReservation;

    @BeforeEach
    void setUpFakeDatabase() throws SQLException {
        database = new FakeDatabase();
        book = database.query("FROM books");
        pendingCount = database.query("SELECT COUNT(*) FROM reservations");
        insertReservation = database.update("INSERT INTO reservations", 1);
    }

    @Test
    @DisplayName("Rule 1: book does not exist -> not found")
    void rule1NotFound() throws SQLException {
        when(book.next()).thenReturn(false);

        String output = reserve();

        assertTrue(output.contains("Book not found: Dune"), output);
        verify(insertReservation, never()).executeUpdate();
    }

    @Test
    @DisplayName("Rule 2: book is available -> told to borrow it")
    void rule2Available() throws SQLException {
        bookExists(true);

        String output = reserve();

        assertTrue(output.contains("You can borrow it directly."), output);
        verify(insertReservation, never()).executeUpdate();
    }

    @Test
    @DisplayName("Rule 3: customer already reserved it -> refused")
    void rule3AlreadyReserved() throws SQLException {
        bookExists(false);
        pendingReservations(1);

        String output = reserve();

        assertTrue(output.contains("You have already reserved this book."), output);
        verify(insertReservation, never()).executeUpdate();
    }

    @Test
    @DisplayName("Rule 4: book is taken and not reserved yet -> reservation created")
    void rule4Reserved() throws SQLException {
        bookExists(false);
        pendingReservations(0);

        String output = reserve();

        assertTrue(output.contains("Success! Reserved 'Dune'."), output);
        verify(insertReservation).setString(2, "C1");
        verify(insertReservation).setString(3, "TEST-004");
        verify(insertReservation).executeUpdate();
    }

    private String reserve() {
        return database.run(() -> customer.reserveBook("Dune", "Frank Herbert"));
    }

    private void bookExists(boolean available) throws SQLException {
        when(book.next()).thenReturn(true);
        when(book.getString("ISBN")).thenReturn("TEST-004");
        when(book.getBoolean("Availability")).thenReturn(available);
    }

    private void pendingReservations(int count) throws SQLException {
        when(pendingCount.next()).thenReturn(true);
        when(pendingCount.getInt(1)).thenReturn(count);
    }
}