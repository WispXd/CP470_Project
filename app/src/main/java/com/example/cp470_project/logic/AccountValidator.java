package com.example.cp470_project.logic;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Rules for sign-up and login input. Pure Java (no Android classes) so it can be unit tested.
 *
 * <p>Each check returns a {@link Result}; the screens turn that into an error message.
 */
public final class AccountValidator {

    public static final int USERNAME_MIN = 3;
    public static final int USERNAME_MAX = 20;
    public static final int PASSWORD_MIN = 6;

    /** Letters, digits, dots and underscores only. */
    private static final Pattern USERNAME_CHARS = Pattern.compile("[a-z0-9._]+");
    /** Deliberately loose: something@something.something */
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");

    public enum Result {
        OK,
        EMPTY,
        TOO_SHORT,
        TOO_LONG,
        INVALID_CHARACTERS,
        INVALID_EMAIL,
        PASSWORDS_DIFFERENT
    }

    private AccountValidator() {
    }

    /** Usernames are case-insensitive: "Ethan " and "ethan" are the same account. */
    public static String normaliseUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    public static Result checkUsername(String username) {
        String name = normaliseUsername(username);
        if (name.isEmpty()) {
            return Result.EMPTY;
        }
        if (name.length() < USERNAME_MIN) {
            return Result.TOO_SHORT;
        }
        if (name.length() > USERNAME_MAX) {
            return Result.TOO_LONG;
        }
        if (!USERNAME_CHARS.matcher(name).matches()) {
            return Result.INVALID_CHARACTERS;
        }
        return Result.OK;
    }

    public static Result checkPassword(String password) {
        if (password == null || password.isEmpty()) {
            return Result.EMPTY;
        }
        if (password.length() < PASSWORD_MIN) {
            return Result.TOO_SHORT;
        }
        return Result.OK;
    }

    public static Result checkPasswordsMatch(String password, String confirmation) {
        if (confirmation == null || confirmation.isEmpty()) {
            return Result.EMPTY;
        }
        return confirmation.equals(password) ? Result.OK : Result.PASSWORDS_DIFFERENT;
    }

    /** Email is optional: blank is fine, but anything typed must look like an address. */
    public static Result checkEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return Result.OK;
        }
        return EMAIL.matcher(email.trim()).matches() ? Result.OK : Result.INVALID_EMAIL;
    }
}
