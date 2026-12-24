import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/**
 * Unit test: Code coverage testing of UserRegistration.registerAdmin.
 * Cases A, B and C give MC/DC for: rs.next() && rs.getInt(1) > 0
 */
class RegisterAdminTest {

    private Connection connection;
    private ResultSet nameCount;
    private ResultSet newUserId;
    private PreparedStatement insertAdmin;

    @BeforeEach
    void setUpFakeDatabase() throws SQLException {
        connection = mock(Connection.class);
        nameCount = mock(ResultSet.class);
        newUserId = mock(ResultSet.class);
        insertAdmin = mock(PreparedStatement.class);
        PreparedStatement checkName = mock(PreparedStatement.class);
        PreparedStatement insertUser = mock(PreparedStatement.class);

        when(connection.prepareStatement(contains("SELECT COUNT(*)"))).thenReturn(checkName);
        when(connection.prepareStatement(contains("INSERT INTO user"), anyInt())).thenReturn(insertUser);
        when(connection.prepareStatement(contains("INSERT INTO admin"))).thenReturn(insertAdmin);
        when(checkName.executeQuery()).thenReturn(nameCount);
        when(insertUser.getGeneratedKeys()).thenReturn(newUserId);

        // Normal case: the username is free and the new user gets ID 7.
        when(nameCount.next()).thenReturn(true);
        when(nameCount.getInt(1)).thenReturn(0);
        when(newUserId.next()).thenReturn(true);
        when(newUserId.getInt(1)).thenReturn(7);
    }

    @Test
    @DisplayName("MC/DC case A: username is taken -> refused")
    void caseANameTaken() throws SQLException {
        when(nameCount.getInt(1)).thenReturn(1);

        assertEquals(false, register());

        verify(insertAdmin, never()).executeUpdate();
        verify(connection, never()).commit();
    }

    @Test
    @DisplayName("MC/DC case B: username is free -> registered")
    void caseBNameFree() throws SQLException {
        assertEquals(true, register());

        verify(insertAdmin).setInt(2, 7);
        verify(connection).commit();
        verify(connection, never()).rollback();
    }

    @Test
    @DisplayName("MC/DC case C: the count returns no row -> registered")
    void caseCNoRow() throws SQLException {
        when(nameCount.next()).thenReturn(false);

        assertEquals(true, register());

        verify(connection).commit();
    }

    @Test
    @DisplayName("No ID for the new user -> everything is undone")
    void noGeneratedId() throws SQLException {
        when(newUserId.next()).thenReturn(false);

        assertEquals(false, register());

        verify(connection).rollback();
        verify(connection, never()).commit();
    }

    @Test
    @DisplayName("The last INSERT fails -> everything is undone")
    void lastInsertFails() throws SQLException {
        when(insertAdmin.executeUpdate()).thenThrow(new SQLException("fake failure"));

        assertEquals(false, register());

        verify(connection).rollback();
        verify(connection, never()).commit();
    }

    @Test
    @DisplayName("No connection -> refused")
    void noConnection() {
        connection = null;

        assertEquals(false, register());
    }

    @Test
    @DisplayName("Database fails -> refused")
    void databaseError() throws SQLException {
        when(nameCount.next()).thenThrow(new SQLException("fake failure"));

        assertEquals(false, register());
    }

    private boolean register() {
        try (MockedStatic<DatabaseConnector> database = mockStatic(DatabaseConnector.class)) {
            database.when(DatabaseConnector::getConnection).thenReturn(connection);
            return new UserRegistration().registerAdmin(
                    "boss", "Abcdef1!", "boss@test.local", "0691234567");
        }
    }
}
