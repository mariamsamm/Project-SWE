package com.eventsapp.common.util;

import com.eventsapp.common.exception.BadRequestException;

import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * Input checks. The EMAIL is the user's identity (there is no username),
 * so every method that receives an email calls requireValidEmail() first.
 */
public final class InputValidator {

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public static final String EMAIL_RULES = "Invalid email format. Example: name@example.com";
    public static final String FULL_NAME_RULES =
            "Full name must be 2-60 characters, start with a letter, and use only letters, spaces, ' . -";
    public static final String BIRTH_DATE_RULES =
            "Date of birth must be a real date in the past (not more than 120 years ago).";

    public static final String PHONE_RULES =
            "Phone number must be 5-20 characters: digits, spaces, + or - only.";

    private InputValidator() {
    }

    // ---------- Phone (optional) ----------

    /** Returns the cleaned phone, or null when it is empty. Throws if it is not valid. */
    public static String cleanPhone(String phone) {
        if (phone == null || phone.isBlank()) return null;
        String p = phone.trim();
        if (!p.matches("^[0-9+\\- ]{5,20}$")) {
            throw new BadRequestException(PHONE_RULES);
        }
        return p;
    }

    // ---------- Email ----------

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    /** Removes spaces around the email and makes it lower case (emails are not case sensitive). */
    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    /** Returns the cleaned email, or throws if the email is not valid. */
    public static String requireValidEmail(String email) {
        if (!isValidEmail(email)) {
            throw new BadRequestException(EMAIL_RULES);
        }
        return normalizeEmail(email);
    }

    // ---------- Full name ----------

    public static boolean isValidFullName(String name) {
        if (name == null) return false;
        String n = name.trim();
        if (n.length() < 2 || n.length() > 60) return false;
        if (!Character.isLetter(n.charAt(0))) return false;
        for (char c : n.toCharArray()) {
            boolean allowed = Character.isLetter(c) || c == ' ' || c == '.' || c == '-' || c == '\'';
            if (!allowed) return false;
        }
        return true;
    }

    /** Returns the cleaned full name (extra spaces removed), or throws if it is not valid. */
    public static String requireValidFullName(String name) {
        if (!isValidFullName(name)) {
            throw new BadRequestException(FULL_NAME_RULES);
        }
        return name.trim().replaceAll("\\s+", " ");
    }

    // ---------- Date of birth (used for event age limits) ----------

    public static boolean isValidBirthDate(LocalDate date) {
        if (date == null) return false;
        LocalDate today = LocalDate.now();
        return date.isBefore(today) && date.isAfter(today.minusYears(120));
    }

    public static LocalDate requireValidBirthDate(LocalDate date) {
        if (!isValidBirthDate(date)) {
            throw new BadRequestException(BIRTH_DATE_RULES);
        }
        return date;
    }
}
