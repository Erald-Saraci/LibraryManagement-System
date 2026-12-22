import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

/**
 * Helper for the integration tests. It puts the local library_test database
 * back to the same starting data, and reads values from it.
 */
final class TestDatabase {

    private static final String PASSWORD_HASH =
            "$2a$10$WlyoqJho8Tt6LHYN0PmSc.ISprwcSI7XeWPETLnfs3kYYjFB9S8Fi";

    private TestDatabase() { }

    /** Removes all rows and adds the starting data again. */
    static void reset() throws SQLException {
        // Never touch any database except the local test one.
        String url = System.getenv("DB_URL");
        assumeTrue(url != null && url.contains("localhost") && url.contains("library_test"),
                "Skipped: DB_URL does not point to the local library_test database.");

        try (Connection connection = open(); Statement sql = connection.createStatement()) {
            for (String table : new String[] {
                    "reservations", "borrowed", "invoice", "books",
                    "customer", "admin", "membership", "user"}) {
                sql.executeUpdate("DELETE FROM " + table);
            }

            sql.executeUpdate("INSERT INTO user (ID, Username, Password, Email, PhoneNumber, Role) VALUES "
                    + "(1, 'admin_test', '" + PASSWORD_HASH + "', 'admin@test.local', '0690000001', 'ADMIN'), "
                    + "(2, 'premium_test', '" + PASSWORD_HASH + "', 'premium@test.local', '0690000002', 'CUSTOMER'), "
                    + "(3, 'standard_test', '" + PASSWORD_HASH + "', 'standard@test.local', '0690000003', 'CUSTOMER')");
            sql.executeUpdate("INSERT INTO admin (AID, userID) VALUES ('AID-TEST-1', 1)");
            sql.executeUpdate("INSERT INTO membership (MID, MembershipType, MembershipCost) VALUES "
                    + "('MID-TEST-1', 'Premium', 0), ('MID-TEST-2', 'Standard', 0)");
            sql.executeUpdate("INSERT INTO customer (CID, userID, MembershipID) VALUES "
                    + "('CID-TEST-1', 2, 'MID-TEST-1'), ('CID-TEST-2', 3, 'MID-TEST-2')");
            sql.executeUpdate("INSERT INTO books (ISBN, Title, Author, Genre, PublishYear, Availability) VALUES "
                    + "('TEST-001', '1984', 'George Orwell', 'Dystopian', 1949, true), "
                    + "('TEST-002', 'Clean Code', 'Robert C. Martin', 'Software', 2008, true), "
                    + "('TEST-003', 'The Hobbit', 'J.R.R. Tolkien', 'Fantasy', 1937, true), "
                    + "('TEST-004', 'Dune', 'Frank Herbert', 'Science Fiction', 1965, false), "
                    + "('TEST-005', 'Broken April', 'Ismail Kadare', 'Fiction', 1978, false), "
                    + "('TEST-006', 'Refactoring', 'Martin Fowler', 'Software', 1999, true)");

            // premium_test has Dune, and standard_test is waiting for it.
            // standard_test has Broken April, which is 4 days overdue.
            LocalDate today = LocalDate.now();
            sql.executeUpdate("INSERT INTO borrowed (BorrowID, CID, BorrowDate, ReturnDate, ISBN) VALUES "
                    + "('BOR-TEST-1', 'CID-TEST-1', '" + today.minusDays(2) + "', '" + today.plusDays(5) + "', 'TEST-004'), "
                    + "('BOR-TEST-2', 'CID-TEST-2', '" + today.minusDays(14) + "', '" + today.minusDays(4) + "', 'TEST-005')");
            sql.executeUpdate("INSERT INTO reservations (ReservationID, CID, ISBN, ReservedDate, Status) VALUES "
                    + "('RES-TEST-1', 'CID-TEST-2', 'TEST-004', '" + today + "', 'Pending')");
        }
    }

    /** Returns the first value of a query as text, or null when there is no row. */
    static String value(String query, String... parameters) throws SQLException {
        try (Connection connection = DatabaseConnector.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {
            for (int i = 0; i < parameters.length; i++) {
                statement.setString(i + 1, parameters[i]);
            }
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getString(1) : null;
            }
        }
    }

    private static Connection open() {
        try {
            return DatabaseConnector.getConnection();
        } catch (SQLException e) {
            assumeTrue(false, "Skipped: set up library_test first. " + e.getMessage());
            return null;
        }
    }
}