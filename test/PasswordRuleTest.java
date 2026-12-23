import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Unit test: Code coverage testing of UserRegistration.isStrongPassword.
 * Each weak password breaks exactly one condition, which gives MC/DC.
 */
class PasswordRuleTest {

    @ParameterizedTest(name = "{0}: {1} -> strong = {2}")
    @CsvSource({
            "Abcdef1!, nothing broken,       true",
            "Abc1!de,  only 7 characters,    false",
            "abcdef1!, no capital letter,    false",
            "ABCDEF1!, no small letter,      false",
            "Abcdefg!, no number,            false",
            "Abcdefg1, no special character, false"
    })
    void passwordRule(String password, String brokenCondition, boolean strong) {
        assertEquals(strong, UserRegistration.isStrongPassword(password), brokenCondition);
    }
}
