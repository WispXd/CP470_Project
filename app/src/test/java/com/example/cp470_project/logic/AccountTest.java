package com.example.cp470_project.logic;

import com.example.cp470_project.logic.AccountValidator.Result;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class AccountTest {

    @Test
    public void username_isTrimmedAndCaseInsensitive() {
        assertEquals("ethan", AccountValidator.normaliseUsername("  Ethan "));
        assertEquals("", AccountValidator.normaliseUsername(null));
    }

    @Test
    public void username_rules() {
        assertEquals(Result.OK, AccountValidator.checkUsername("max_shu.2"));
        assertEquals(Result.EMPTY, AccountValidator.checkUsername("   "));
        assertEquals(Result.TOO_SHORT, AccountValidator.checkUsername("ab"));
        assertEquals(Result.TOO_LONG, AccountValidator.checkUsername("abcdefghijklmnopqrstu"));
        assertEquals(Result.INVALID_CHARACTERS, AccountValidator.checkUsername("ethan liu"));
        assertEquals(Result.INVALID_CHARACTERS, AccountValidator.checkUsername("chef!"));
    }

    @Test
    public void password_rules() {
        assertEquals(Result.OK, AccountValidator.checkPassword("demo1234"));
        assertEquals(Result.EMPTY, AccountValidator.checkPassword(""));
        assertEquals(Result.TOO_SHORT, AccountValidator.checkPassword("12345"));
        assertEquals(Result.OK, AccountValidator.checkPasswordsMatch("secret1", "secret1"));
        assertEquals(Result.PASSWORDS_DIFFERENT, AccountValidator.checkPasswordsMatch("secret1", "Secret1"));
        assertEquals(Result.EMPTY, AccountValidator.checkPasswordsMatch("secret1", ""));
    }

    @Test
    public void email_isOptionalButMustLookValid() {
        assertEquals(Result.OK, AccountValidator.checkEmail(""));
        assertEquals(Result.OK, AccountValidator.checkEmail(null));
        assertEquals(Result.OK, AccountValidator.checkEmail("ethan@uwaterloo.ca"));
        assertEquals(Result.INVALID_EMAIL, AccountValidator.checkEmail("ethan@"));
        assertEquals(Result.INVALID_EMAIL, AccountValidator.checkEmail("not an email"));
    }

    @Test
    public void hasher_acceptsOnlyTheRightPassword() {
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash("demo1234", salt);
        assertTrue(PasswordHasher.matches("demo1234", salt, hash));
        assertFalse(PasswordHasher.matches("demo12345", salt, hash));
        assertFalse(PasswordHasher.matches(null, salt, hash));
    }

    @Test
    public void hasher_neverStoresThePlainPasswordAndSaltsDiffer() {
        String saltA = PasswordHasher.newSalt();
        String saltB = PasswordHasher.newSalt();
        assertNotEquals(saltA, saltB);
        String hash = PasswordHasher.hash("demo1234", saltA);
        assertFalse(hash.contains("demo1234"));
        assertEquals(64, hash.length()); // SHA-256 = 32 bytes = 64 hex characters
        // Same password with a different salt gives a different hash.
        assertNotEquals(hash, PasswordHasher.hash("demo1234", saltB));
    }
}
