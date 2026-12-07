package com.example.cp470_project.auth;

import android.content.Context;

import androidx.annotation.Nullable;

import com.example.cp470_project.R;
import com.example.cp470_project.logic.AccountValidator;
import com.example.cp470_project.logic.AccountValidator.Result;

/** Turns AccountValidator results into the error text shown under each field (null = no error). */
final class AuthMessages {

    private AuthMessages() {
    }

    @Nullable
    static String username(Context context, Result result) {
        switch (result) {
            case EMPTY:
                return context.getString(R.string.auth_error_username_empty);
            case TOO_SHORT:
            case TOO_LONG:
                return context.getString(R.string.auth_error_username_length,
                        AccountValidator.USERNAME_MIN, AccountValidator.USERNAME_MAX);
            case INVALID_CHARACTERS:
                return context.getString(R.string.auth_error_username_chars);
            default:
                return null;
        }
    }

    @Nullable
    static String password(Context context, Result result) {
        switch (result) {
            case EMPTY:
                return context.getString(R.string.auth_error_password_empty);
            case TOO_SHORT:
                return context.getString(R.string.auth_error_password_short, AccountValidator.PASSWORD_MIN);
            default:
                return null;
        }
    }

    @Nullable
    static String confirmation(Context context, Result result) {
        switch (result) {
            case EMPTY:
                return context.getString(R.string.auth_error_confirm_empty);
            case PASSWORDS_DIFFERENT:
                return context.getString(R.string.auth_error_passwords_different);
            default:
                return null;
        }
    }

    @Nullable
    static String email(Context context, Result result) {
        return result == Result.INVALID_EMAIL ? context.getString(R.string.auth_error_email) : null;
    }
}
