import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Integration tests (bottom-up): admin accounts, fines and invoices with the real library_test database. */
class AdminIntegrationTest {

    private final UserRegistration registration = new UserRegistration();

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
    @DisplayName("Register an admin, then log in with the new account")
    void registerThenLogIn() throws SQLException {
        assertTrue(registration.registerAdmin("boss", "Abcdef1!", "boss@test.local", "0691234567"));

        assertTrue(logInAdmin("boss", "Abcdef1!"));
        assertEquals("ADMIN", Main.currentUser.getRole());
    }

    @Test
    @DisplayName("Register a taken username -> refused, no second row")
    void registerTakenName() throws SQLException {
        assertFalse(registration.registerAdmin(
                "admin_test", "Abcdef1!", "other@test.local", "0691234567"));

        assertEquals("1", TestDatabase.value(
                "SELECT COUNT(*) FROM user WHERE Username = ?", "admin_test"));
    }

    @Test
    @DisplayName("Admin creates an invoice -> it is saved for the right people")
    void invoiceSaved() throws SQLException {
        logInAdmin("admin_test", "Test@1234");

        Administrator.generateInvoice("premium_test", 25.50);

        assertEquals("1", TestDatabase.value("SELECT COUNT(*) FROM invoice"));
        assertEquals("AID-TEST-1", TestDatabase.value("SELECT AID FROM invoice"));
        assertEquals("CID-TEST-1", TestDatabase.value("SELECT CID FROM invoice"));
        assertEquals(25.50, Double.parseDouble(TestDatabase.value("SELECT Amount FROM invoice")));
    }

    @Test
    @DisplayName("Customer tries to create an invoice -> nothing is saved")
    void customerCannotInvoice() throws SQLException {
        try (Connection connection = DatabaseConnector.getConnection()) {
            LogIn.LogInCustomer(connection, "standard_test", "Test@1234");
        }

        Administrator.generateInvoice("premium_test", 25.50);

        assertNull(TestDatabase.value("SELECT InID FROM invoice"));
    }

    @Test
    @DisplayName("Fines: only the late book is listed")
    void overdueFines() {
        String output = print(Administrator::calculateOverdueFines);

        assertTrue(output.contains("Book: Broken April"), output);
        assertTrue(output.contains("Days Overdue: 4"), output);
        assertTrue(output.contains("Fine: $2.0"), output);
        assertFalse(output.contains("Dune"), output);
    }

    @Test
    @DisplayName("Borrowed books: the earliest due date is first")
    void borrowedBooks() {
        String output = print(Administrator::showAllBorrowedBooks);

        assertTrue(output.contains("Dune"), output);
        assertTrue(output.indexOf("Broken April") < output.indexOf("Dune"), output);
    }

    private static boolean logInAdmin(String userName, String password) throws SQLException {
        try (Connection connection = DatabaseConnector.getConnection()) {
            return LogIn.LogInAdmin(connection, userName, password);
        }
    }

    private static String print(Runnable action) {
        PrintStream realOutput = System.out;
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        System.setOut(new PrintStream(printed, true, StandardCharsets.UTF_8));
        try {
            action.run();
        } finally {
            System.setOut(realOutput);
        }
        return printed.toString(StandardCharsets.UTF_8);
    }
}
