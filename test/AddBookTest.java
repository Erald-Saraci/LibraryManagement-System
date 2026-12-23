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
 * Unit test: Code coverage testing of Administrator.addBook.
 * Cases A, B and C give MC/DC for: rs.next() && rs.getInt(1) > 0
 */
class AddBookTest {

    private FakeDatabase database;
    private ResultSet isbnCount;
    private PreparedStatement insertBook;

    @BeforeEach
    void setUpFakeDatabase() throws SQLException {
        database = new FakeDatabase();
        isbnCount = database.query("SELECT COUNT(*) FROM books");
        insertBook = database.update("INSERT INTO books", 1);
    }

    @Test
    @DisplayName("MC/DC case A: ISBN is already used -> refused")
    void caseADuplicate() throws SQLException {
        when(isbnCount.next()).thenReturn(true);
        when(isbnCount.getInt(1)).thenReturn(1);

        String output = addBook();

        assertTrue(output.contains("A book with ISBN NEW-1 already exists!"), output);
        verify(insertBook, never()).executeUpdate();
    }

    @Test
    @DisplayName("MC/DC case B: ISBN is not used -> book added")
    void caseBNewBook() throws SQLException {
        when(isbnCount.next()).thenReturn(true);
        when(isbnCount.getInt(1)).thenReturn(0);

        String output = addBook();

        assertTrue(output.contains("Success: Book 'Emma' added."), output);
        verify(insertBook).setString(1, "NEW-1");
        verify(insertBook).setString(2, "Emma");
        verify(insertBook).setString(3, "Jane Austen");
        verify(insertBook).setString(4, "Romance");
        verify(insertBook).setInt(5, 1815);
        verify(insertBook).executeUpdate();
    }

    @Test
    @DisplayName("MC/DC case C: the count returns no row -> book added")
    void caseCNoRow() throws SQLException {
        when(isbnCount.next()).thenReturn(false);

        String output = addBook();

        assertTrue(output.contains("Success: Book 'Emma' added."), output);
        verify(insertBook).executeUpdate();
    }

    @Test
    @DisplayName("Database fails -> error message")
    void databaseError() throws SQLException {
        when(isbnCount.next()).thenThrow(new SQLException("fake failure"));

        String output = addBook();

        assertTrue(output.contains("Database error adding book."), output);
        verify(insertBook, never()).executeUpdate();
    }

    private String addBook() {
        return database.run(() ->
                Administrator.addBook("Emma", "Jane Austen", "Romance", "NEW-1", 1815));
    }
}