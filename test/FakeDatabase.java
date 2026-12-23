import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.mockito.MockedStatic;

/** Helper for the unit tests: a fake database, so no MySQL is needed. */
final class FakeDatabase {

    private final Connection connection = mock(Connection.class);

    /** The fake answer for a SELECT that contains the given text. */
    ResultSet query(String sqlPart) throws SQLException {
        ResultSet rows = mock(ResultSet.class);
        PreparedStatement statement = update(sqlPart, 0);
        when(statement.executeQuery()).thenReturn(rows);
        return rows;
    }

    /** The fake command for an INSERT, UPDATE or DELETE that contains the given text. */
    PreparedStatement update(String sqlPart, int changedRows) throws SQLException {
        PreparedStatement statement = mock(PreparedStatement.class);
        when(statement.executeUpdate()).thenReturn(changedRows);
        when(connection.prepareStatement(contains(sqlPart))).thenReturn(statement);
        return statement;
    }

    /** Every command that contains the given text now fails. */
    void failOn(String sqlPart) throws SQLException {
        when(connection.prepareStatement(contains(sqlPart))).thenThrow(new SQLException("fake failure"));
    }

    String run(Runnable action) {
        PrintStream realOutput = System.out;
        PrintStream realErrors = System.err;
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        System.setOut(new PrintStream(printed, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
        try (MockedStatic<DatabaseConnector> database = mockStatic(DatabaseConnector.class)) {
            database.when(DatabaseConnector::getConnection).thenReturn(connection);
            action.run();
        } finally {
            System.setOut(realOutput);
            System.setErr(realErrors);
        }
        return printed.toString(StandardCharsets.UTF_8);
    }
}