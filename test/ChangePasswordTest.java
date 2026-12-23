import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.mindrot.jbcrypt.BCrypt;

/** Unit test: Customer.changePassword with a fake database. */
class ChangePasswordTest {

    private static final String OLD_HASH = BCrypt.hashpw("Test@1234", BCrypt.gensalt(4));

    private FakeDatabase database;
    private ResultSet savedPassword;
    private PreparedStatement updatePassword;
    private Customer customer;

    @BeforeEach
    void setUpFakeDatabase() throws SQLException {
        database = new FakeDatabase();
        savedPassword = database.query("SELECT Password");
        updatePassword = database.update("UPDATE user", 1);
        when(savedPassword.next()).thenReturn(true);
        when(savedPassword.getString("Password")).thenReturn(OLD_HASH);
        customer = new Customer("anna", OLD_HASH, "anna@test.local", "0691234567",
                "CID-1", "MID-1", "Standard", "CUSTOMER");
    }

    @Test
    @DisplayName("Right old password -> password changed")
    void changed() throws SQLException {
        String output = database.run(() -> customer.changePassword("Test@1234", "NewPass1!"));

        assertTrue(output.contains("Password changed successfully!"), output);
        assertTrue(BCrypt.checkpw("NewPass1!", customer.getPasswordHash()));
        verify(updatePassword).executeUpdate();
    }

    @Test
    @DisplayName("Wrong old password -> nothing changes")
    void wrongOldPassword() throws SQLException {
        String output = database.run(() -> customer.changePassword("Wrong@1234", "NewPass1!"));

        assertTrue(output.contains("Error: Old password is incorrect."), output);
        assertEquals(OLD_HASH, customer.getPasswordHash());
        verify(updatePassword, never()).executeUpdate();
    }

    @Test
    @DisplayName("Database fails -> error message and nothing changes")
    void databaseError() throws SQLException {
        when(savedPassword.next()).thenThrow(new SQLException("fake failure"));

        String output = database.run(() -> customer.changePassword("Test@1234", "NewPass1!"));

        assertTrue(output.contains("Database error changing password."), output);
        assertEquals(OLD_HASH, customer.getPasswordHash());
    }
}
