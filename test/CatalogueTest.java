import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit test: removing and updating books, and cancelling a reservation. */
class CatalogueTest {

    private final FakeDatabase database = new FakeDatabase();
    private final Customer customer = new Customer(
            "ana", "hash", "a@test.al", "0690000000", "C1", "M1", "Standard", "Customer");

    // ---------- removeBook ----------

    @Test
    @DisplayName("removeBook: book exists -> removed")
    void removesBook() throws SQLException {
        PreparedStatement delete = database.update("DELETE FROM books", 1);

        String output = database.run(() -> Administrator.removeBook("1984", "George Orwell"));

        assertTrue(output.contains("Success! Removed book: 1984"), output);
        verify(delete).setString(1, "1984");
        verify(delete).setString(2, "George Orwell");
    }

    @Test
    @DisplayName("removeBook: unknown book -> not found")
    void removeUnknownBook() throws SQLException {
        database.update("DELETE FROM books", 0);

        String output = database.run(() -> Administrator.removeBook("Nothing", "Nobody"));

        assertTrue(output.contains("Book not found: Nothing"), output);
    }

    @Test
    @DisplayName("removeBook: database fails -> error message")
    void removeWithDatabaseError() throws SQLException {
        database.failOn("DELETE FROM books");

        String output = database.run(() -> Administrator.removeBook("1984", "George Orwell"));

        assertTrue(output.contains("Database error removing book."), output);
    }

    // ---------- updateBookTitle, updateBookAuthor, updateBookGenre (they all call updateField) ----------

    @Test
    @DisplayName("updateBookTitle changes the Title column")
    void updatesTitle() throws SQLException {
        PreparedStatement update = database.update("SET Title = ?", 1);

        String output = database.run(() ->
                Administrator.updateBookTitle("1984", "George Orwell", "Animal Farm"));

        assertTrue(output.contains("Title updated successfully."), output);
        verify(update).setString(1, "Animal Farm");
        verify(update).setString(2, "1984");
        verify(update).setString(3, "George Orwell");
    }

    @Test
    @DisplayName("updateBookAuthor changes the Author column")
    void updatesAuthor() throws SQLException {
        PreparedStatement update = database.update("SET Author = ?", 1);

        String output = database.run(() ->
                Administrator.updateBookAuthor("1984", "George Orwell", "Eric Blair"));

        assertTrue(output.contains("Author updated successfully."), output);
        verify(update).setString(1, "Eric Blair");
    }

    @Test
    @DisplayName("updateBookGenre changes the Genre column")
    void updatesGenre() throws SQLException {
        PreparedStatement update = database.update("SET Genre = ?", 1);

        String output = database.run(() ->
                Administrator.updateBookGenre("1984", "George Orwell", "Classic"));

        assertTrue(output.contains("Genre updated successfully."), output);
        verify(update).setString(1, "Classic");
    }

    @Test
    @DisplayName("updateBookTitle: unknown book -> not found")
    void updateUnknownBook() throws SQLException {
        database.update("SET Title = ?", 0);

        String output = database.run(() ->
                Administrator.updateBookTitle("Nothing", "Nobody", "Something"));

        assertTrue(output.contains("Book not found."), output);
    }

    @Test
    @DisplayName("updateBookTitle: database fails -> error message")
    void updateWithDatabaseError() throws SQLException {
        database.failOn("SET Title = ?");

        String output = database.run(() ->
                Administrator.updateBookTitle("1984", "George Orwell", "Animal Farm"));

        assertTrue(output.contains("Database error updating Title."), output);
    }

    // ---------- updateBookYear and updateBookAvailability ----------

    @Test
    @DisplayName("updateBookYear: book exists -> year updated")
    void updatesYear() throws SQLException {
        PreparedStatement update = database.update("SET PublishYear = ?", 1);

        String output = database.run(() -> Administrator.updateBookYear("1984", "George Orwell", 1950));

        assertTrue(output.contains("Year updated successfully."), output);
        verify(update).setInt(1, 1950);
    }

    @Test
    @DisplayName("updateBookYear: unknown book -> not found")
    void updateYearOfUnknownBook() throws SQLException {
        database.update("SET PublishYear = ?", 0);

        String output = database.run(() -> Administrator.updateBookYear("Nothing", "Nobody", 1950));

        assertTrue(output.contains("Book not found."), output);
    }

    @Test
    @DisplayName("updateBookYear: database fails -> error message")
    void updateYearWithDatabaseError() throws SQLException {
        database.failOn("SET PublishYear = ?");

        String output = database.run(() -> Administrator.updateBookYear("1984", "George Orwell", 1950));

        assertTrue(output.contains("Database error updating year."), output);
    }

    @Test
    @DisplayName("updateBookAvailability: book exists -> availability updated")
    void updatesAvailability() throws SQLException {
        PreparedStatement update = database.update("SET Availability = ?", 1);

        String output = database.run(() ->
                Administrator.updateBookAvailability("1984", "George Orwell", false));

        assertTrue(output.contains("Availability updated successfully."), output);
        verify(update).setBoolean(1, false);
    }

    @Test
    @DisplayName("updateBookAvailability: unknown book -> not found")
    void updateAvailabilityOfUnknownBook() throws SQLException {
        database.update("SET Availability = ?", 0);

        String output = database.run(() ->
                Administrator.updateBookAvailability("Nothing", "Nobody", true));

        assertTrue(output.contains("Book not found."), output);
    }

    @Test
    @DisplayName("updateBookAvailability: database fails -> error message")
    void updateAvailabilityWithDatabaseError() throws SQLException {
        database.failOn("SET Availability = ?");

        String output = database.run(() ->
                Administrator.updateBookAvailability("1984", "George Orwell", true));

        assertTrue(output.contains("Database error updating availability."), output);
    }

    // ---------- cancelReservation ----------

    @Test
    @DisplayName("cancelReservation: active reservation -> cancelled")
    void cancelsReservation() throws SQLException {
        PreparedStatement cancel = database.update("SET r.Status = 'Cancelled'", 1);

        String output = database.run(() -> customer.cancelReservation("Dune"));

        assertTrue(output.contains("Reservation for 'Dune' cancelled successfully."), output);
        verify(cancel).setString(1, "Dune");
        verify(cancel).setString(2, "C1");
    }

    @Test
    @DisplayName("cancelReservation: no reservation -> says so")
    void cancelWithoutReservation() throws SQLException {
        database.update("SET r.Status = 'Cancelled'", 0);

        String output = database.run(() -> customer.cancelReservation("1984"));

        assertTrue(output.contains("No active reservation found for '1984'."), output);
    }

    @Test
    @DisplayName("cancelReservation: database fails -> error message")
    void cancelWithDatabaseError() throws SQLException {
        database.failOn("SET r.Status = 'Cancelled'");

        String output = database.run(() -> customer.cancelReservation("Dune"));

        assertTrue(output.contains("Database error cancelling reservation."), output);
    }
}