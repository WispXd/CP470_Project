package com.example.cp470_project.auth;

import android.os.Bundle;
import android.widget.Toast;

import com.example.cp470_project.BaseActivity;
import com.example.cp470_project.R;
import com.example.cp470_project.logic.AccountValidator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Sign-up form. On success the new user is signed in and taken to the home screen. */
public class RegisterActivity extends BaseActivity {

    private UserStore userStore;
    private TextInputLayout usernameLayout;
    private TextInputLayout emailLayout;
    private TextInputLayout passwordLayout;
    private TextInputLayout confirmLayout;
    private TextInputEditText nameInput;
    private TextInputEditText usernameInput;
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private TextInputEditText confirmInput;

    static String text(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        setUpToolbar(getString(R.string.register_title), true);
        userStore = new UserStore(this);

        usernameLayout = findViewById(R.id.layout_username);
        emailLayout = findViewById(R.id.layout_email);
        passwordLayout = findViewById(R.id.layout_password);
        confirmLayout = findViewById(R.id.layout_confirm);
        nameInput = findViewById(R.id.input_display_name);
        usernameInput = findViewById(R.id.input_username);
        emailInput = findViewById(R.id.input_email);
        passwordInput = findViewById(R.id.input_password);
        confirmInput = findViewById(R.id.input_confirm);

        findViewById(R.id.btn_register).setOnClickListener(v -> attemptRegister());
    }

    @Override
    protected boolean showsAppShortcuts() {
        return false;
    }

    @Override
    protected int getHelpTextRes() {
        return R.string.help_register;
    }

    @Override
    protected int getVersionTextRes() {
        return R.string.version_register;
    }

    private void attemptRegister() {
        // Passwords are not trimmed: spaces are allowed in them.
        String password = passwordInput.getText() == null ? "" : passwordInput.getText().toString();
        String confirm = confirmInput.getText() == null ? "" : confirmInput.getText().toString();
        String username = text(usernameInput);
        String email = text(emailInput);
        String name = text(nameInput);

        String usernameError = AuthMessages.username(this, AccountValidator.checkUsername(username));
        String emailError = AuthMessages.email(this, AccountValidator.checkEmail(email));
        String passwordError = AuthMessages.password(this, AccountValidator.checkPassword(password));
        String confirmError = AuthMessages.confirmation(this,
                AccountValidator.checkPasswordsMatch(password, confirm));

        usernameLayout.setError(usernameError);
        emailLayout.setError(emailError);
        passwordLayout.setError(passwordError);
        confirmLayout.setError(confirmError);
        if (usernameError != null || emailError != null || passwordError != null || confirmError != null) {
            return;
        }

        if (userStore.register(username, password, name, email) == UserStore.RegisterResult.USERNAME_TAKEN) {
            usernameLayout.setError(getString(R.string.register_error_taken));
            return;
        }
        userStore.login(username, password);
        Toast.makeText(this, R.string.register_done, Toast.LENGTH_SHORT).show();
        LoginActivity.goHome(this);
        finish();
    }
}
