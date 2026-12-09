package com.example.cp470_project.auth;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import com.example.cp470_project.BaseActivity;
import com.example.cp470_project.MainActivity;
import com.example.cp470_project.R;
import com.example.cp470_project.model.User;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * First screen of the app. Skips straight to the home screen if someone is already signed in,
 * otherwise asks for a username and password (or offers the built-in demo account).
 */
public class LoginActivity extends BaseActivity {

    private UserStore userStore;
    private TextInputLayout usernameLayout;
    private TextInputLayout passwordLayout;
    private TextInputEditText usernameInput;
    private TextInputEditText passwordInput;

    /** Opens the login screen as a fresh task, so Back can't return to signed-in screens. */
    public static Intent newSignedOutIntent(Context context) {
        return new Intent(context, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
    }

    /** Opens the home screen as a fresh task, so Back doesn't return to login/sign-up. */
    static void goHome(Context context) {
        context.startActivity(new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }
    /** OnCreate show username and password input fields */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userStore = new UserStore(this);
        if (userStore.isLoggedIn()) {
            goHome(this);
            finish();
            return;
        }

        setContentView(R.layout.activity_login);
        setUpToolbar(getString(R.string.login_title), false);

        usernameLayout = findViewById(R.id.layout_username);
        passwordLayout = findViewById(R.id.layout_password);
        usernameInput = findViewById(R.id.input_username);
        passwordInput = findViewById(R.id.input_password);

        findViewById(R.id.btn_login).setOnClickListener(v -> attemptLogin());
        findViewById(R.id.btn_go_register).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
        findViewById(R.id.btn_use_demo).setOnClickListener(v -> {
            usernameInput.setText(UserStore.DEMO_USERNAME);
            passwordInput.setText(UserStore.DEMO_PASSWORD);
            attemptLogin();
        });
        passwordInput.setOnEditorActionListener((v, actionId, event) -> {
            attemptLogin();
            return true;
        });
    }

    @Override
    protected boolean showsAppShortcuts() {
        return false; // Scan / Pantry / Recipes need a signed-in user
    }

    @Override
    protected int getHelpTextRes() {
        return R.string.help_login;
    }

    @Override
    protected int getVersionTextRes() {
        return R.string.version_login;
    }

    private void attemptLogin() {
        usernameLayout.setError(null);
        passwordLayout.setError(null);

        String username = RegisterActivity.text(usernameInput);
        String password = passwordInput.getText() == null ? "" : passwordInput.getText().toString();

        boolean valid = true;
        if (username.isEmpty()) {
            usernameLayout.setError(getString(R.string.auth_error_username_empty));
            valid = false;
        }
        if (password.isEmpty()) {
            passwordLayout.setError(getString(R.string.auth_error_password_empty));
            valid = false;
        }
        if (!valid) {
            return;
        }

        User user = userStore.login(username, password);
        if (user == null) {
            // Same message for both cases, so the screen doesn't reveal which usernames exist.
            passwordLayout.setError(getString(R.string.login_error_wrong));
            return;
        }
        goHome(this);
        finish();
    }
}
