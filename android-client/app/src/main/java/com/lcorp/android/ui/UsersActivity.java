package com.lcorp.android.ui;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lcorp.android.R;
import com.lcorp.android.model.AdminModels;
import com.lcorp.android.model.Role;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import retrofit2.Call;

public final class UsersActivity extends AdminPageActivity<AdminModels.User> {
    public static final class PasswordNotice extends ViewModel {
        private String password;
    }

    private PasswordNotice notice;
    private boolean saving;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!setupPage(state, R.string.users, false, () -> edit(null))) {
            return;
        }
        notice = new ViewModelProvider(this).get(PasswordNotice.class);
        if (notice.password == null) {
            reloadPage();
        } else {
            showTemporaryPassword();
        }
    }

    @Override
    protected Call<AdminModels.Page<AdminModels.User>> pageCall(int page, int size, String query) {
        return api().users(page, size);
    }

    @Override
    protected void renderRow(AdminModels.User user) {
        List<String> roles = new ArrayList<>();
        if (user.hasRole(Role.ADMIN)) {
            roles.add(getString(R.string.role_admin));
        }
        if (user.hasRole(Role.EDITOR)) {
            roles.add(getString(R.string.role_editor));
        }
        if (user.hasRole(Role.VIEWER)) {
            roles.add(getString(R.string.role_viewer));
        }
        String details = getString(user.enabled ? R.string.user_enabled : R.string.user_disabled)
                + " · " + String.join(", ", roles);
        if (user.passwordChangeRequired) {
            details += "\n" + getString(R.string.user_password_pending);
        }
        row(user.displayName, user.email, details, () -> showActions(user));
    }

    private void showActions(AdminModels.User user) {
        if (saving) {
            return;
        }
        String[] actions = {getString(R.string.edit_user), getString(R.string.reset_user_password)};
        new MaterialAlertDialogBuilder(this).setTitle(user.email).setItems(actions, (dialog, selected) -> {
            if (selected == 0) {
                edit(user);
            } else {
                confirmReset(user);
            }
        }).setNegativeButton(R.string.close, null).show();
    }

    private void edit(AdminModels.User user) {
        if (saving || !isAdmin()) {
            return;
        }
        View layout = getLayoutInflater().inflate(R.layout.dialog_admin_user, null);
        EditText name = layout.findViewById(R.id.admin_user_name);
        EditText email = layout.findViewById(R.id.admin_user_email);
        CheckBox viewer = layout.findViewById(R.id.admin_role_viewer);
        CheckBox editor = layout.findViewById(R.id.admin_role_editor);
        CheckBox admin = layout.findViewById(R.id.admin_role_admin);
        CheckBox enabled = layout.findViewById(R.id.admin_user_enabled);
        TextView status = layout.findViewById(R.id.admin_editor_error);
        boolean self = user != null && user.id.equals(currentUser().getId());
        name.setText(user == null ? "" : user.displayName);
        email.setText(user == null ? "" : user.email);
        viewer.setChecked(user == null || user.hasRole(Role.VIEWER));
        editor.setChecked(user != null && user.hasRole(Role.EDITOR));
        admin.setChecked(user != null && user.hasRole(Role.ADMIN));
        enabled.setChecked(user == null || user.enabled);
        admin.setEnabled(!self);
        enabled.setEnabled(!self);
        enabled.setVisibility(user == null ? View.GONE : View.VISIBLE);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(user == null ? R.string.new_user : R.string.edit_user)
                .setView(layout).setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save_form, null).create();
        dialog.setOnShowListener(item -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
            String fullName = name.getText().toString().trim();
            String login = email.getText().toString().trim();
            if (fullName.isEmpty()) {
                name.setError(getString(R.string.required_field));
                return;
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(login).matches()) {
                email.setError(getString(R.string.enter_email));
                return;
            }
            Set<Role> roles = EnumSet.noneOf(Role.class);
            if (viewer.isChecked()) {
                roles.add(Role.VIEWER);
            }
            if (editor.isChecked()) {
                roles.add(Role.EDITOR);
            }
            if (admin.isChecked()) {
                roles.add(Role.ADMIN);
            }
            if (roles.isEmpty()) {
                status.setText(R.string.choose_user_role);
                status.setVisibility(View.VISIBLE);
                return;
            }
            if (!saving && isAdmin()) {
                AdminModels.UserPayload payload = new AdminModels.UserPayload(login, fullName,
                        user == null ? null : enabled.isChecked(), roles, user == null ? null : user.version);
                saveUser(user, payload, dialog, button, status);
            }
        }));
        dialog.show();
    }

    private void saveUser(AdminModels.User user, AdminModels.UserPayload payload, AlertDialog dialog,
                          View button, TextView status) {
        saving = true;
        button.setEnabled(false);
        dialog.setCancelable(false);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
        status.setVisibility(View.VISIBLE);
        status.setText(R.string.saving);
        java.util.function.Consumer<ApiFailure> failed = error -> {
            saving = false;
            button.setEnabled(true);
            dialog.setCancelable(true);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
            status.setText(errorText(error));
            if (error.code() == 409) {
                reloadPage();
            }
        };
        if (user == null) {
            exchange(api().createUser(payload), password -> {
                dialog.dismiss();
                receivePassword(password);
            }, failed);
        } else {
            exchange(api().updateUser(user.id, payload), updated -> {
                saving = false;
                dialog.dismiss();
                reloadPage();
            }, failed);
        }
    }

    private void confirmReset(AdminModels.User user) {
        new MaterialAlertDialogBuilder(this).setTitle(R.string.reset_user_password)
                .setMessage(getString(R.string.confirm_password_reset, user.email))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm, (dialog, which) -> {
                    if (saving || !isAdmin()) {
                        return;
                    }
                    saving = true;
                    exchange(api().resetUserPassword(user.id, new AdminModels.ResetPassword(user.version)),
                            this::receivePassword, error -> {
                                saving = false;
                                new MaterialAlertDialogBuilder(this).setMessage(errorText(error))
                                        .setPositiveButton(android.R.string.ok, null).show();
                                if (error.code() == 409) {
                                    reloadPage();
                                }
                            });
                }).show();
    }

    private void receivePassword(AdminModels.TemporaryPassword password) {
        saving = false;
        notice.password = password.value;
        if (notice.password != null) {
            showTemporaryPassword();
        } else {
            reloadPage();
        }
    }

    private void showTemporaryPassword() {
        View layout = getLayoutInflater().inflate(R.layout.dialog_temporary_password, null);
        TextView value = layout.findViewById(R.id.temporary_password_value);
        value.setText(notice.password);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this).setTitle(R.string.temporary_password)
                .setView(layout).setCancelable(false)
                .setPositiveButton(R.string.close, (item, which) -> {
                    notice.password = null;
                    value.setText(null);
                    reloadPage();
                }).create();
        Window window = dialog.getWindow();
        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
        dialog.show();
    }
}
