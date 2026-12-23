import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

/** Unit test: logInCustomer, logInAdmin and logOut with a fake connection. */
class LogInTest {

    private static final String HASH = BCrypt.hashpw("Test@1234", BCrypt.gensalt(4));

    private final Connection connection = mock(Connection.class);
    private final ResultSet account = mock(ResultSet.class);

    @BeforeEach
    void setUpAccount() throws SQLException {
        Main.currentUser = null;
        PreparedStatement statement = mock(PreparedStatement.class);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(account);
        when(account.next()).thenReturn(true);
        when(account.getString("Username")).thenReturn("anna");
        when(account.getString("Password")).thenReturn(HASH);
        when(account.getString("CID")).thenReturn("CID-1");
        when(account.getString("MembershipType")).thenReturn("Standard");
        when(account.getString("AID")).thenReturn("AID-1");
    }

    @AfterEach
    void nobodyLoggedIn() {
        Main.currentUser = null;
    }

    @Test
    @DisplayName("Customer, right password -> logged in")
    void customerLogsIn() {
        assertTrue(LogIn.logInCustomer(connection, "anna", "Test@1234"));
        assertEquals("CID-1", assertInstanceOf(Customer.class, Main.currentUser).getCustomerID());
    }

    @Test
    @DisplayName("Customer, wrong password -> refused")
    void customerWrongPassword() {
        assertFalse(LogIn.logInCustomer(connection, "anna", "Wrong@1234"));
        assertNull(Main.currentUser);
    }

    @Test
    @DisplayName("Customer, unknown username -> refused")
    void customerUnknown() throws SQLException {
        when(account.next()).thenReturn(false);

        assertFalse(LogIn.logInCustomer(connection, "nobody", "Test@1234"));
        assertNull(Main.currentUser);
    }

    @Test
    @DisplayName("Customer, database fails -> refused")
    void customerDatabaseError() throws SQLException {
        when(account.next()).thenThrow(new SQLException("fake failure"));

        assertFalse(LogIn.logInCustomer(connection, "anna", "Test@1234"));
        assertNull(Main.currentUser);
    }

    @Test
    @DisplayName("Admin, right password -> logged in")
    void adminLogsIn() {
        assertTrue(LogIn.logInAdmin(connection, "anna", "Test@1234"));
        assertEquals("AID-1", assertInstanceOf(Administrator.class, Main.currentUser).getAdminID());
    }

    @Test
    @DisplayName("Admin, wrong password -> refused")
    void adminWrongPassword() {
        assertFalse(LogIn.logInAdmin(connection, "anna", "Wrong@1234"));
        assertNull(Main.currentUser);
    }

    @Test
    @DisplayName("Admin, unknown username -> refused")
    void adminUnknown() throws SQLException {
        when(account.next()).thenReturn(false);

        assertFalse(LogIn.logInAdmin(connection, "nobody", "Test@1234"));
        assertNull(Main.currentUser);
    }

    @Test
    @DisplayName("Admin, database fails -> refused")
    void adminDatabaseError() throws SQLException {
        when(account.next()).thenThrow(new SQLException("fake failure"));

        assertFalse(LogIn.logInAdmin(connection, "anna", "Test@1234"));
        assertNull(Main.currentUser);
    }

    @Test
    @DisplayName("Log out -> nobody is logged in")
    void logOut() {
        LogIn.logInCustomer(connection, "anna", "Test@1234");

        LogIn.logOut();

        assertNull(Main.currentUser);
    }
}
