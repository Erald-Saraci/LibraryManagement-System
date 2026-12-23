import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Unit test: the four search methods of Library with a fake database. */
class LibrarySearchTest {

    private final Library library = new Library();

    @ParameterizedTest(name = "{0}: one book is found")
    @ValueSource(strings = {"all", "genre", "year", "available"})
    void oneBook(String search) throws SQLException {
        FakeDatabase database = new FakeDatabase();
        ResultSet rows = database.query("FROM books");
        when(rows.next()).thenReturn(true, false);
        when(rows.getString("Title")).thenReturn("Emma");
        when(rows.getInt("PublishYear")).thenReturn(1815);
        List<Book> found = new ArrayList<>();

        database.run(() -> found.addAll(searchFor(search).get()));

        assertEquals(1, found.size());
        assertEquals("Emma", found.get(0).getTitle());
        assertEquals(1815, found.get(0).getPublicationYear());
    }

    @ParameterizedTest(name = "{0}: the database fails -> empty list and a message")
    @ValueSource(strings = {"all", "genre", "year", "available"})
    void databaseError(String search) throws SQLException {
        FakeDatabase database = new FakeDatabase();
        database.failOn("FROM books");
        List<Book> found = new ArrayList<>();

        String output = database.run(() -> found.addAll(searchFor(search).get()));

        assertTrue(found.isEmpty());
        assertTrue(output.contains("Error f"), output);
    }

    private Supplier<List<Book>> searchFor(String search) {
        return switch (search) {
            case "all" -> library::getAllBooks;
            case "genre" -> () -> library.filterByGenre("Romance");
            case "year" -> () -> library.filterByYear(1800, 1900);
            default -> library::getAvailableBooks;
        };
    }
}
