package com.example.cp470_project.auth;

import android.os.Bundle;
import android.text.format.DateFormat;
import android.widget.TextView;
import android.widget.Toast;

import com.example.cp470_project.BaseActivity;
import com.example.cp470_project.R;
import com.example.cp470_project.logic.AccountValidator;
import com.example.cp470_project.model.User;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Date;

/** Shows the signed-in user's details, lets them edit name/email, sign out or delete the account. */
public class ProfileActivity extends BaseActivity {

    private UserStore userStore;
    private TextInputEditText nameInput;
    private TextInputEditText emailInput;
    private TextInputLayout emailLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userStore = new UserStore(this);
        User user = userStore.getCurrentUser();
        if (user == null) {
            startActivity(LoginActivity.newSignedOutIntent(this));
            finish();
            return;
        }

        setContentView(R.layout.activity_profile);
        setUpToolbar(getString(R.string.profile_title), true);

        nameInput = findViewById(R.id.input_display_name);
        emailInput = findViewById(R.id.input_email);
        emailLayout = findViewById(R.id.layout_email);

        TextView usernameView = findViewById(R.id.profile_username);
        TextView sinceView = findViewById(R.id.profile_since);
        usernameView.setText(getString(R.string.profile_username, user.getUsername()));
        String since = DateFormat.getMediumDateFormat(this).format(new Date(user.getCreatedAt()));
        sinceView.setText(getString(R.string.profile_since, since));
        nameInput.setText(user.getDisplayName());
        emailInput.setText(user.getEmail());

        findViewById(R.id.btn_save_profile).setOnClickListener(v -> save());
        findViewById(R.id.btn_logout).setOnClickListener(v -> {
            userStore.logout();
            Toast.makeText(this, R.string.profile_logged_out, Toast.LENGTH_SHORT).show();
            startActivity(LoginActivity.newSignedOutIntent(this));
            finish();
        });
        findViewById(R.id.btn_delete_account).setOnClickListener(v ->
                new MaterialAlertDialogBuilder(this)
                        .setMessage(R.string.profile_delete_confirm)
                        .setNegativeButton(R.string.action_cancel, null)
                        .setPositiveButton(R.string.action_delete, (d, w) -> {
                            userStore.deleteCurrentAccount();
                            startActivity(LoginActivity.newSignedOutIntent(this));
                            finish();
                        })
                        .show());
    }

    @Override
    protected int getHelpTextRes() {
        return R.string.help_profile;
    }

    @Override
    protected int getVersionTextRes() {
        return R.string.version_profile;
    }

    private void save() {
        String email = RegisterActivity.text(emailInput);
        String emailError = AuthMessages.email(this, AccountValidator.checkEmail(email));
        emailLayout.setError(emailError);
        if (emailError != null) {
            return;
        }
        userStore.updateProfile(RegisterActivity.text(nameInput), email);
        Toast.makeText(this, R.string.profile_saved, Toast.LENGTH_SHORT).show();
    }
}
