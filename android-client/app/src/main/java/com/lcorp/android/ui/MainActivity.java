package com.lcorp.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.lcorp.android.R;
import com.lcorp.android.model.CurrentUser;
import com.lcorp.android.model.Role;
import com.lcorp.android.security.PasswordPolicy;

import java.util.ArrayList;
import java.util.List;

public final class MainActivity extends AppCompatActivity {
    private AccountViewModel account;
    private AccountViewModel.Screen shownScreen;
    private OnBackPressedCallback closePassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        account = new ViewModelProvider(this).get(AccountViewModel.class);
        closePassword = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                account.closePasswordForm();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, closePassword);
        account.state().observe(this, this::render);
    }

    private void render(AccountViewModel.State state) {
        if (shownScreen != state.screen()) {
            shownScreen = state.screen();
            switch (shownScreen) {
                case LOGIN -> showLogin();
                case PASSWORD -> showPasswordForm();
                case MENU -> showMenu();
            }
        }

        closePassword.setEnabled(false);
        switch (shownScreen) {
            case LOGIN -> setEnabled(R.id.sign_in, !state.busy());
            case PASSWORD -> updatePasswordForm(state);
            case MENU -> updateMenu(state);
        }
        TextView status = findViewById(R.id.account_status);
        status.setVisibility(state.message() == 0 ? View.GONE : View.VISIBLE);
        if (state.message() != 0) {
            status.setText(state.message());
        }
    }

    private void showLogin() {
        setScreen(R.layout.activity_login);
        EditText emailField = findViewById(R.id.login_email);
        EditText passwordField = findViewById(R.id.login_password);
        findViewById(R.id.sign_in).setOnClickListener(view -> {
            String email = emailField.getText().toString().trim();
            String password = passwordField.getText().toString();
            if (email.length() > 254 || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailField.setError(getString(R.string.enter_email));
                return;
            }
            if (password.isEmpty() || password.length() > 256) {
                passwordField.setError(getString(R.string.enter_password));
                return;
            }
            hideKeyboard(view);
            passwordField.getText().clear();
            account.signIn(email, password);
        });
    }

    private void showPasswordForm() {
        setScreen(R.layout.activity_change_password);
        EditText currentField = findViewById(R.id.current_password);
        EditText newField = findViewById(R.id.new_password);
        EditText confirmationField = findViewById(R.id.confirm_password);
        findViewById(R.id.save_password).setOnClickListener(view -> {
            String current = currentField.getText().toString();
            String updated = newField.getText().toString();
            if (current.isEmpty() || current.length() > 256) {
                currentField.setError(getString(R.string.enter_password));
                return;
            }
            if (!PasswordPolicy.isValid(updated) || current.equals(updated)) {
                newField.setError(getString(R.string.invalid_new_password));
                return;
            }
            if (!updated.contentEquals(confirmationField.getText())) {
                confirmationField.setError(getString(R.string.password_mismatch));
                return;
            }
            hideKeyboard(view);
            currentField.getText().clear();
            newField.getText().clear();
            confirmationField.getText().clear();
            account.changePassword(current, updated);
        });
        findViewById(R.id.cancel_password).setOnClickListener(view -> account.closePasswordForm());
        findViewById(R.id.password_sign_out).setOnClickListener(view -> account.signOut());
    }

    private void updatePasswordForm(AccountViewModel.State state) {
        boolean required = state.user().isPasswordChangeRequired();
        findViewById(R.id.password_required).setVisibility(required ? View.VISIBLE : View.GONE);
        findViewById(R.id.cancel_password).setVisibility(required ? View.GONE : View.VISIBLE);
        findViewById(R.id.password_sign_out).setVisibility(required ? View.VISIBLE : View.GONE);
        setEnabled(R.id.save_password, !state.busy());
        setEnabled(R.id.cancel_password, !state.busy());
        setEnabled(R.id.password_sign_out, !state.busy());
        closePassword.setEnabled(!required);
    }

    private void showMenu() {
        setScreen(R.layout.activity_main);
        findViewById(R.id.open_requests).setOnClickListener(view ->
                startActivity(new Intent(this, RequestsActivity.class)));
        findViewById(R.id.open_analytics).setOnClickListener(view ->
                startActivity(new Intent(this, AnalyticsActivity.class)));
        findViewById(R.id.open_clients).setOnClickListener(view ->
                startActivity(new Intent(this, ClientsActivity.class)));
        findViewById(R.id.open_users).setOnClickListener(view ->
                startActivity(new Intent(this, UsersActivity.class)));
        findViewById(R.id.open_audit).setOnClickListener(view ->
                startActivity(new Intent(this, AuditActivity.class)));
        findViewById(R.id.reload_profile).setOnClickListener(view -> account.reloadProfile());
        findViewById(R.id.open_password).setOnClickListener(view -> account.openPasswordForm());
        findViewById(R.id.sign_out).setOnClickListener(view -> account.signOut());
    }

    private void updateMenu(AccountViewModel.State state) {
        CurrentUser user = state.user();
        ((TextView) findViewById(R.id.account_name)).setText(user.getDisplayName());
        ((TextView) findViewById(R.id.account_email)).setText(user.getEmail());
        ((TextView) findViewById(R.id.account_roles)).setText(roleNames(user));
        findViewById(R.id.admin_sections).setVisibility(user.hasRole(Role.ADMIN) ? View.VISIBLE : View.GONE);
        setEnabled(R.id.reload_profile, !state.busy());
        setEnabled(R.id.open_password, !state.busy());
        setEnabled(R.id.sign_out, !state.busy());
        setEnabled(R.id.open_requests, !state.busy());
        setEnabled(R.id.open_analytics, !state.busy());
        setEnabled(R.id.open_clients, !state.busy());
        setEnabled(R.id.open_users, !state.busy());
        setEnabled(R.id.open_audit, !state.busy());
    }

    private String roleNames(CurrentUser user) {
        List<String> labels = new ArrayList<>();
        if (user.hasRole(Role.ADMIN)) {
            labels.add(getString(R.string.role_admin));
        }
        if (user.hasRole(Role.EDITOR)) {
            labels.add(getString(R.string.role_editor));
        }
        if (user.hasRole(Role.VIEWER)) {
            labels.add(getString(R.string.role_viewer));
        }
        return String.join(", ", labels);
    }

    private void setEnabled(int viewId, boolean enabled) {
        findViewById(viewId).setEnabled(enabled);
    }

    private void setScreen(int layout) {
        setContentView(layout);
        ScreenInsets.apply(findViewById(R.id.account_screen));
    }

    private void hideKeyboard(View view) {
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(view.getWindowToken(), 0);
    }
}
