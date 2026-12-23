import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit test: the methods of User. User is abstract, so a Customer object is used. */
class UserTest {

    private final User user = new Customer("anna", "hash", "anna@test.local", "0691234567",
            "CID-1", "MID-1", "Standard", "CUSTOMER");

    @Test
    @DisplayName("Getters return the values from the constructor")
    void getters() {
        assertEquals("anna", user.getUserName());
        assertEquals("hash", user.getPasswordHash());
        assertEquals("anna@test.local", user.getEmail());
        assertEquals("0691234567", user.getPhoneNumber());
        assertEquals("CUSTOMER", user.getRole());
    }

    @Test
    @DisplayName("Setters change the values")
    void setters() {
        user.setUserName("ben");
        user.setEmail("ben@test.local");
        user.setPhoneNumber("0697654321");

        assertEquals("ben", user.getUserName());
        assertEquals("ben@test.local", user.getEmail());
        assertEquals("0697654321", user.getPhoneNumber());
    }

    @Test
    @DisplayName("toString shows the user details, but never the password hash")
    void text() {
        String text = user.toString();

        assertTrue(text.startsWith(
                "Username: anna, Email: anna@test.local, Phone Number: 0691234567"), text);
        assertTrue(!text.contains("hash"), text);
    }
}
