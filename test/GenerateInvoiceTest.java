import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit test: Decision table of Administrator.generateInvoice. */
class GenerateInvoiceTest {

    private FakeDatabase database;
    private ResultSet adminCount;
    private ResultSet customer;
    private PreparedStatement insertInvoice;

    @BeforeEach
    void setUpFakeDatabase() throws SQLException {
        database = new FakeDatabase();
        adminCount = database.query("JOIN admin");
        customer = database.query("JOIN customer");
        insertInvoice = database.update("INSERT INTO invoice", 1);

        // Normal case: anna is a customer, and an administrator is logged in.
        when(adminCount.next()).thenReturn(true);
        when(adminCount.getInt(1)).thenReturn(0);
        when(customer.next()).thenReturn(true);
        when(customer.getString("CID")).thenReturn("CID-1");
        Main.currentUser = new Administrator(
                "boss", "hash", "boss@test.local", "0690000001", "AID-1", "ADMIN");
    }

    @AfterEach
    void nobodyLoggedIn() {
        Main.currentUser = null;
    }

    @Test
    @DisplayName("Rule 1: the name belongs to an administrator -> refused")
    void rule1Administrator() throws SQLException {
        when(adminCount.getInt(1)).thenReturn(1);

        String output = generateInvoice();

        assertTrue(output.contains("Error: Cannot issue an invoice to an Administrator!"), output);
        verify(insertInvoice, never()).executeUpdate();
    }

    @Test
    @DisplayName("Rule 2: the customer does not exist -> not found")
    void rule2UnknownCustomer() throws SQLException {
        when(customer.next()).thenReturn(false);

        String output = generateInvoice();

        assertTrue(output.contains("Error: Customer 'anna' not found."), output);
        verify(insertInvoice, never()).executeUpdate();
    }

    @Test
    @DisplayName("Rule 3: a customer is logged in -> admins only")
    void rule3CustomerLoggedIn() throws SQLException {
        Main.currentUser = new Customer("ben", "hash", "ben@test.local", "0690000002",
                "CID-2", "MID-2", "Standard", "CUSTOMER");

        String output = generateInvoice();

        assertTrue(output.contains("Error: only a logged-in administrator can issue an invoice."), output);
        verify(insertInvoice, never()).executeUpdate();
    }

    @Test
    @DisplayName("Rule 3: nobody is logged in -> admins only")
    void rule3NobodyLoggedIn() throws SQLException {
        Main.currentUser = null;

        String output = generateInvoice();

        assertTrue(output.contains("Error: only a logged-in administrator can issue an invoice."), output);
        verify(insertInvoice, never()).executeUpdate();
    }

    @Test
    @DisplayName("Rule 4: everything is right -> invoice created")
    void rule4Created() throws SQLException {
        String output = generateInvoice();

        assertTrue(output.contains("LIBRARY INVOICE"), output);
        assertTrue(output.contains("Issued By:    boss"), output);
        assertTrue(output.contains("Bill To:      anna"), output);
        verify(insertInvoice).setString(eq(1), startsWith("INV-"));
        verify(insertInvoice).setDouble(3, 25.5);
        verify(insertInvoice).setString(4, "AID-1");
        verify(insertInvoice).setString(5, "CID-1");
        verify(insertInvoice).executeUpdate();
    }

    @Test
    @DisplayName("Database fails -> error message")
    void databaseError() throws SQLException {
        when(adminCount.next()).thenThrow(new SQLException("fake failure"));

        String output = generateInvoice();

        assertTrue(output.contains("Database error generating invoice."), output);
        verify(insertInvoice, never()).executeUpdate();
    }

    private String generateInvoice() {
        return database.run(() -> Administrator.generateInvoice("anna", 25.5));
    }
}
