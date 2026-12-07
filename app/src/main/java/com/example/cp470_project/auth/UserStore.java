package com.example.cp470_project.auth;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.example.cp470_project.logic.AccountValidator;
import com.example.cp470_project.logic.PasswordHasher;
import com.example.cp470_project.model.User;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Keeps accounts and the signed-in session in SharedPreferences (a small key-value file that
 * survives app restarts). No database needed for the demonstration.
 *
 * <p>Each account is one entry: key {@code user_<username>} → JSON with the profile, salt and
 * password hash. The key {@code current_user} holds who is signed in.
 *
 * <p>To move to a database or a server later, only this class needs to change.
 */
public class UserStore {

    /** Built-in account so the app can be demonstrated without signing up first. */
    public static final String DEMO_USERNAME = "demo";
    public static final String DEMO_PASSWORD = "demo1234";

    private static final String PREFS = "fridgechef_accounts";
    private static final String KEY_CURRENT = "current_user";
    private static final String KEY_DEMO_CREATED = "demo_created";
    private static final String USER_PREFIX = "user_";

    private static final String F_USERNAME = "username";
    private static final String F_NAME = "displayName";
    private static final String F_EMAIL = "email";
    private static final String F_SALT = "salt";
    private static final String F_HASH = "hash";
    private static final String F_CREATED = "createdAt";

    public enum RegisterResult { OK, USERNAME_TAKEN }

    private final SharedPreferences prefs;

    public UserStore(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        ensureDemoAccount();
    }

    // ---- Accounts ----

    public boolean exists(String username) {
        return prefs.contains(key(username));
    }

    /** Creates an account. Assumes the input already passed AccountValidator. */
    public RegisterResult register(String username, String password, String displayName, String email) {
        String name = AccountValidator.normaliseUsername(username);
        if (exists(name)) {
            return RegisterResult.USERNAME_TAKEN;
        }
        String salt = PasswordHasher.newSalt();
        try {
            JSONObject json = new JSONObject()
                    .put(F_USERNAME, name)
                    .put(F_NAME, displayName.trim())
                    .put(F_EMAIL, email.trim())
                    .put(F_SALT, salt)
                    .put(F_HASH, PasswordHasher.hash(password, salt))
                    .put(F_CREATED, System.currentTimeMillis());
            prefs.edit().putString(key(name), json.toString()).apply();
            return RegisterResult.OK;
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Signs in if the password is right. Returns the user, or null for a wrong username/password. */
    @Nullable
    public User login(String username, String password) {
        JSONObject json = read(username);
        if (json == null || !PasswordHasher.matches(password, json.optString(F_SALT), json.optString(F_HASH))) {
            return null;
        }
        User user = toUser(json);
        prefs.edit().putString(KEY_CURRENT, user.getUsername()).apply();
        return user;
    }

    public void logout() {
        prefs.edit().remove(KEY_CURRENT).apply();
    }

    public boolean isLoggedIn() {
        return getCurrentUser() != null;
    }

    @Nullable
    public User getCurrentUser() {
        String current = prefs.getString(KEY_CURRENT, null);
        if (current == null) {
            return null;
        }
        JSONObject json = read(current);
        return json == null ? null : toUser(json);
    }

    /** Saves new profile details for the signed-in user. Returns false if nobody is signed in. */
    public boolean updateProfile(String displayName, String email) {
        String current = prefs.getString(KEY_CURRENT, null);
        JSONObject json = current == null ? null : read(current);
        if (json == null) {
            return false;
        }
        try {
            json.put(F_NAME, displayName.trim()).put(F_EMAIL, email.trim());
            prefs.edit().putString(key(current), json.toString()).apply();
            return true;
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Removes the signed-in account entirely and signs out. */
    public void deleteCurrentAccount() {
        String current = prefs.getString(KEY_CURRENT, null);
        if (current != null) {
            prefs.edit().remove(key(current)).remove(KEY_CURRENT).apply();
        }
    }

    /**
     * Tests only: deletes every account and the session, then recreates the demo account.
     * Uses commit() so the change is finished before the test launches an activity.
     */
    @VisibleForTesting
    public static void resetForTesting(Context context) {
        context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().clear().commit();
        new UserStore(context); // recreates the demo account
    }

    // ---- Helpers ----

    private void ensureDemoAccount() {
        // Only once, so deleting the demo account keeps it deleted.
        if (!prefs.getBoolean(KEY_DEMO_CREATED, false)) {
            if (!exists(DEMO_USERNAME)) {
                register(DEMO_USERNAME, DEMO_PASSWORD, "Demo User", "demo@example.com");
            }
            prefs.edit().putBoolean(KEY_DEMO_CREATED, true).apply();
        }
    }

    private static String key(String username) {
        return USER_PREFIX + AccountValidator.normaliseUsername(username);
    }

    @Nullable
    private JSONObject read(String username) {
        String raw = prefs.getString(key(username), null);
        if (raw == null) {
            return null;
        }
        try {
            return new JSONObject(raw);
        } catch (JSONException e) {
            return null; // corrupted entry: treat as missing
        }
    }

    private static User toUser(JSONObject json) {
        return new User(
                json.optString(F_USERNAME),
                json.optString(F_NAME),
                json.optString(F_EMAIL),
                json.optLong(F_CREATED));
    }
}
