package com.eventsapp.common.util;

import com.eventsapp.common.exception.BadRequestException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * UNIT TEST - InputValidator (sign up / profile fields).
 * Equivalence partitions (valid vs invalid inputs) and boundary values (name 1/2/60/61 characters).
 */
class InputValidatorTest {

    // ---------- email ----------

    @ParameterizedTest(name = "valid email: {0}")
    @ValueSource(strings = {"layla@eventhub.com", "mariam.samir@nu.edu.eg", " Boudy+test@gmail.com "})
    void validEmails(String email) {
        assertThat(InputValidator.isValidEmail(email)).isTrue();
    }

    @ParameterizedTest(name = "invalid email: \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"layla", "layla@", "@eventhub.com", "layla@eventhub", "la yla@eventhub.com"})
    void invalidEmails(String email) {
        assertThat(InputValidator.isValidEmail(email)).isFalse();
        assertThatThrownBy(() -> InputValidator.requireValidEmail(email))
                .isInstanceOf(BadRequestException.class)
                .hasMessage(InputValidator.EMAIL_RULES);
    }

    @Test
    @DisplayName("Emails are trimmed and made lower case (not case sensitive)")
    void normalizeEmail() {
        assertThat(InputValidator.requireValidEmail("  Layla@EventHub.COM ")).isEqualTo("layla@eventhub.com");
    }

    // ---------- full name ----------

    @Test
    @DisplayName("Name boundaries: 1 char refused, 2 accepted, 60 accepted, 61 refused")
    void nameLengthBoundaries() {
        assertThat(InputValidator.isValidFullName("A")).isFalse();
        assertThat(InputValidator.isValidFullName("Al")).isTrue();
        assertThat(InputValidator.isValidFullName("A".repeat(60))).isTrue();
        assertThat(InputValidator.isValidFullName("A".repeat(61))).isFalse();
    }

    @ParameterizedTest(name = "invalid name: \"{0}\"")
    @ValueSource(strings = {"1Layla", "Layla_Shaheen", "Layla@", " -Ahmed"})
    void invalidNames(String name) {
        assertThat(InputValidator.isValidFullName(name)).isFalse();
    }

    @Test
    @DisplayName("Names with ' . - are allowed and extra spaces are removed")
    void cleanName() {
        assertThat(InputValidator.requireValidFullName("  Abd-El   Rahman O'Neil Jr. "))
                .isEqualTo("Abd-El Rahman O'Neil Jr.");
    }

    // ---------- phone ----------

    @Test
    @DisplayName("Phone is optional: empty becomes null")
    void emptyPhone() {
        assertThat(InputValidator.cleanPhone(null)).isNull();
        assertThat(InputValidator.cleanPhone("   ")).isNull();
    }

    @Test
    @DisplayName("Phone boundaries: 4 chars refused, 5 and 20 accepted, 21 refused, letters refused")
    void phoneRules() {
        assertThat(InputValidator.cleanPhone("+20 100 123 4567")).isEqualTo("+20 100 123 4567");
        assertThat(InputValidator.cleanPhone("12345")).isEqualTo("12345");
        assertThat(InputValidator.cleanPhone("1".repeat(20))).hasSize(20);
        assertThatThrownBy(() -> InputValidator.cleanPhone("1234")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> InputValidator.cleanPhone("1".repeat(21))).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> InputValidator.cleanPhone("0100abc4567")).isInstanceOf(BadRequestException.class);
    }

    // ---------- date of birth ----------

    @Test
    @DisplayName("Date of birth must be in the past and less than 120 years ago")
    void birthDate() {
        LocalDate today = LocalDate.now();
        assertThat(InputValidator.isValidBirthDate(LocalDate.of(2004, 5, 20))).isTrue();
        assertThat(InputValidator.isValidBirthDate(today)).isFalse();
        assertThat(InputValidator.isValidBirthDate(today.plusDays(1))).isFalse();
        assertThat(InputValidator.isValidBirthDate(today.minusYears(120))).isFalse();
        assertThat(InputValidator.isValidBirthDate(null)).isFalse();
    }
}
