import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit test: Decision table of UserRegistration.validateRegistration. */
class RegistrationRulesTest {

    private static final String REQUIRED = "Username and Password are required.";
    private static final String BAD_EMAIL = "Invalid Email Address.";
    private static final String BAD_PHONE = "Phone number must contain digits only.";

    @Test
    @DisplayName("Rule 1: no username -> required")
    void rule1NoUserName() {
        assertEquals(REQUIRED, check("  ", "Abcdef1!", "anna@test.local", "0691234567"));
    }

    @Test
    @DisplayName("Rule 1: no password -> required")
    void rule1NoPassword() {
        assertEquals(REQUIRED, check("anna", "", "anna@test.local", "0691234567"));
    }

    @Test
    @DisplayName("Rule 2: weak password -> refused")
    void rule2WeakPassword() {
        String error = check("anna", "abc", "anna@test.local", "0691234567");
        assertTrue(error.startsWith("Password must be 8 characters long"), error);
    }

    @Test
    @DisplayName("Rule 3: email without @ -> invalid email")
    void rule3EmailWithoutAt() {
        assertEquals(BAD_EMAIL, check("anna", "Abcdef1!", "anna.test.local", "0691234567"));
    }

    @Test
    @DisplayName("Rule 3: email without a dot -> invalid email")
    void rule3EmailWithoutDot() {
        assertEquals(BAD_EMAIL, check("anna", "Abcdef1!", "anna@test", "0691234567"));
    }

    @Test
    @DisplayName("Rule 4: letters in the phone number -> invalid phone")
    void rule4LettersInPhone() {
        assertEquals(BAD_PHONE, check("anna", "Abcdef1!", "anna@test.local", "069ABC"));
    }

    @Test
    @DisplayName("Rule 4: empty phone number -> invalid phone")
    void rule4EmptyPhone() {
        assertEquals(BAD_PHONE, check("anna", "Abcdef1!", "anna@test.local", ""));
    }

    @Test
    @DisplayName("Rule 5: everything valid -> no error")
    void rule5AllValid() {
        assertNull(check("anna", "Abcdef1!", "anna@test.local", "0691234567"));
    }

    private static String check(String userName, String password, String email, String phone) {
        return UserRegistration.validateRegistration(userName, password, email, phone);
    }
}
