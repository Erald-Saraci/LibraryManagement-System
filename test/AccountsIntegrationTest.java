import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Integration tests (bottom-up): accounts and search with the real library_test database. */
class AccountsIntegrationTest {

    private final UserRegistration registration = new UserRegistration();
    private final Library library = new Library();

    @BeforeEach
    void resetDatabase() throws SQLException {
        TestDatabase.reset();
        Main.currentUser = null;
    }

    @AfterEach
    void nobodyLoggedIn() {
        Main.currentUser = null;
    }

    @Test
    @DisplayName("Connector: a real connection opens")
    void connectionOpens() throws SQLException {
        try (Connection connection = DatabaseConnector.getConnection()) {
            assertTrue(connection.isValid(2));
        }
    }

    @Test
    @DisplayName("Register, then log in with the new account")
    void registerThenLogIn() throws SQLException {
        assertTrue(registration.registerCustomer(
                "anna", "Abcdef1!", "anna@test.local", "0691234567", "Standard"));

        assertTrue(logInCustomer("anna", "Abcdef1!"));
        assertEquals("anna", assertInstanceOf(Customer.class, Main.currentUser).getUserName());
        assertEquals("CUSTOMER", Main.currentUser.getRole());
    }

    @Test
    @DisplayName("Register a taken username -> refused, no second row")
    void registerTakenName() throws SQLException {
        assertFalse(registration.registerCustomer(
                "premium_test", "Abcdef1!", "other@test.local", "0691234567", "Standard"));

        assertEquals("1", TestDatabase.value(
                "SELECT COUNT(*) FROM user WHERE Username = ?", "premium_test"));
    }

    @Test
    @DisplayName("Admin logs in as admin, but not as customer")
    void adminLogIn() throws SQLException {
        assertFalse(logInCustomer("admin_test", "Test@1234"));
        assertNull(Main.currentUser);

        try (Connection connection = DatabaseConnector.getConnection()) {
            assertTrue(LogIn.logInAdmin(connection, "admin_test", "Test@1234"));
        }
        assertInstanceOf(Administrator.class, Main.currentUser);
    }

    @Test
    @DisplayName("Change password -> only the new one works")
    void changePassword() throws SQLException {
        assertTrue(logInCustomer("premium_test", "Test@1234"));
        ((Customer) Main.currentUser).changePassword("Test@1234", "NewPass1!");
        LogIn.logOut();

        assertFalse(logInCustomer("premium_test", "Test@1234"));
        assertTrue(logInCustomer("premium_test", "NewPass1!"));
    }

    @Test
    @DisplayName("Search: all, by genre and available books")
    void search() {
        assertEquals(6, library.getAllBooks().size());
        assertEquals(List.of("Clean Code", "Refactoring"), titles(library.filterByGenre("Software")));
        assertEquals(List.of("1984", "Clean Code", "Refactoring", "The Hobbit"),
                titles(library.getAvailableBooks()));
        assertTrue(library.filterByGenre("Cooking").isEmpty());
    }

    private static boolean logInCustomer(String userName, String password) throws SQLException {
        try (Connection connection = DatabaseConnector.getConnection()) {
            return LogIn.logInCustomer(connection, userName, password);
        }
    }

    private static List<String> titles(List<Book> books) {
        return books.stream().map(Book::getTitle).sorted().toList();
    }
}
