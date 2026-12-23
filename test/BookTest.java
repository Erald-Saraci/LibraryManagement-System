import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit test: the getters, setters and toString of Book. */
class BookTest {

    private final Book book = new Book("1984", "George Orwell", "Dystopian", "TEST-001", 1949, true);

    @Test
    @DisplayName("Getters return the values given to the constructor")
    void gettersReturnConstructorValues() {
        assertEquals("1984", book.getTitle());
        assertEquals("George Orwell", book.getAuthor());
        assertEquals("Dystopian", book.getGenre());
        assertEquals("TEST-001", book.getISBN());
        assertEquals(1949, book.getPublicationYear());
        assertTrue(book.isAvailable());
    }

    @Test
    @DisplayName("Setters replace every value")
    void settersReplaceValues() {
        book.setTitle("Emma");
        book.setAuthor("Jane Austen");
        book.setGenre("Romance");
        book.setISBN("TEST-777");
        book.setPublicationYear(1815);
        book.setAvailable(false);

        assertEquals("Emma", book.getTitle());
        assertEquals("Jane Austen", book.getAuthor());
        assertEquals("Romance", book.getGenre());
        assertEquals("TEST-777", book.getISBN());
        assertEquals(1815, book.getPublicationYear());
        assertFalse(book.isAvailable());
    }

    @Test
    @DisplayName("toString shows all details of the book")
    void toStringShowsDetails() {
        assertEquals("Book title is: 1984, Author is: George Orwell, ISBN is: TEST-001, "
                + "Genre: Dystopian, Published in: 1949, Availability: true", book.toString());
    }
}