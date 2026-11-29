package com.eventsapp.common.util;

import java.util.ArrayList;
import java.util.List;

/** Checks that a password is strong enough. */
public final class PasswordValidator {

    public static final int MIN_LENGTH = 8;
    public static final String SPECIAL_SYMBOLS = "!@#$%^&*()_+-=?";

    private PasswordValidator() {
    }

    /** Returns a list of problems. An empty list means the password is valid. */
    public static List<String> validate(String password) {
        List<String> problems = new ArrayList<>();

        if (password == null) {
            problems.add("Password cannot be empty.");
            return problems;
        }
        if (password.length() < MIN_LENGTH) {
            problems.add("Password must be at least " + MIN_LENGTH + " characters long.");
        }

        boolean upper = false, lower = false, digit = false, special = false;
        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) upper = true;
            else if (Character.isLowerCase(c)) lower = true;
            else if (Character.isDigit(c)) digit = true;
            else if (SPECIAL_SYMBOLS.indexOf(c) >= 0) special = true;
        }

        if (!upper) problems.add("Password must contain at least one uppercase letter.");
        if (!lower) problems.add("Password must contain at least one lowercase letter.");
        if (!digit) problems.add("Password must contain at least one number.");
        if (!special) problems.add("Password must contain at least one symbol from: " + SPECIAL_SYMBOLS);
        if (password.contains(" ")) problems.add("Password must not contain spaces.");

        return problems;
    }

    public static boolean isValid(String password) {
        return validate(password).isEmpty();
    }
}
