package com.lcorp.android.ui;

import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lcorp.android.R;

abstract class EditFormActivity extends ProtectedActivity {
    protected void enableSave(boolean enabled) {
        findViewById(R.id.form_save).setEnabled(enabled);
    }

    protected void formMessage(CharSequence message, boolean offerReload) {
        TextView status = findViewById(R.id.form_status);
        status.setText(message);
        status.setVisibility(message == null ? View.GONE : View.VISIBLE);
        findViewById(R.id.form_reload).setVisibility(offerReload ? View.VISIBLE : View.GONE);
    }

    protected void confirmReload(boolean formLoaded, Runnable reload) {
        if (!formLoaded) {
            reload.run();
            return;
        }
        new MaterialAlertDialogBuilder(this).setMessage(R.string.reload_form_warning)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.reload_section, (dialog, which) -> reload.run()).show();
    }

    protected String input(int id) {
        return ((EditText) findViewById(id)).getText().toString().trim();
    }

    protected void putInput(int id, CharSequence text) {
        ((EditText) findViewById(id)).setText(text);
    }

    protected void fieldError(int id, int message) {
        EditText field = findViewById(id);
        field.requestFocus();
        field.setError(getString(message));
    }

    protected void hideKeyboard(View view) {
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(view.getWindowToken(), 0);
    }
}
