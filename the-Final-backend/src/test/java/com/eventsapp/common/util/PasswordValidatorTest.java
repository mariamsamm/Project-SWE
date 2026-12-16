package com.eventsapp.common.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UNIT TEST - PasswordValidator.
 * Forces every error message once, plus the length boundary (7 vs 8 characters).
 */
class PasswordValidatorTest {

    @Test
    @DisplayName("A strong password has no problems")
    void strongPassword() {
        assertThat(PasswordValidator.validate("EventHub#2026")).isEmpty();
        assertThat(PasswordValidator.isValid("EventHub#2026")).isTrue();
    }

    @Test
    @DisplayName("Boundary: 7 characters is too short, 8 is OK")
    void lengthBoundary() {
        assertThat(PasswordValidator.validate("Abcd12!"))
                .anyMatch(p -> p.contains("at least 8"));
        assertThat(PasswordValidator.validate("Abcde12!")).isEmpty();
    }

    @Test
    @DisplayName("Null password gives exactly one message")
    void nullPassword() {
        assertThat(PasswordValidator.validate(null)).containsExactly("Password cannot be empty.");
    }

    @Test
    @DisplayName("Missing uppercase letter")
    void noUppercase() {
        assertThat(PasswordValidator.validate("eventhub#2026")).anyMatch(p -> p.contains("uppercase"));
    }

    @Test
    @DisplayName("Missing lowercase letter")
    void noLowercase() {
        assertThat(PasswordValidator.validate("EVENTHUB#2026")).anyMatch(p -> p.contains("lowercase"));
    }

    @Test
    @DisplayName("Missing number")
    void noDigit() {
        assertThat(PasswordValidator.validate("EventHub#Pass")).anyMatch(p -> p.contains("number"));
    }

    @Test
    @DisplayName("Missing symbol")
    void noSymbol() {
        assertThat(PasswordValidator.validate("EventHub2026")).anyMatch(p -> p.contains("symbol"));
    }

    @Test
    @DisplayName("Spaces are not allowed")
    void noSpaces() {
        assertThat(PasswordValidator.validate("Event Hub#2026")).anyMatch(p -> p.contains("spaces"));
    }

    @Test
    @DisplayName("A very weak password lists every problem")
    void everyProblem() {
        List<String> problems = PasswordValidator.validate("abc");

        assertThat(problems).hasSize(4); // too short, no uppercase, no number, no symbol
        assertThat(PasswordValidator.isValid("abc")).isFalse();
    }
}
