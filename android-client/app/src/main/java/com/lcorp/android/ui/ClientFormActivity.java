package com.lcorp.android.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;

import com.lcorp.android.R;
import com.lcorp.android.model.ClientPayload;
import com.lcorp.android.model.ClientSummary;

import retrofit2.Call;

public final class ClientFormActivity extends EditFormActivity {
    private static final String CLIENT_ID = "clientId";
    private long id;
    private long version;
    private boolean loaded;

    static Intent intent(Context context, long id) {
        return new Intent(context, ClientFormActivity.class).putExtra(CLIENT_ID, id);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        id = getIntent().getLongExtra(CLIENT_ID, 0);
        if (!showSection(R.layout.activity_client_form, id == 0 ? R.string.new_client : R.string.edit_client)) {
            return;
        }
        if (!isAdmin()) {
            enableSave(false);
            formMessage(getString(R.string.access_denied), false);
            return;
        }
        findViewById(R.id.form_save).setOnClickListener(this::save);
        findViewById(R.id.form_reload).setOnClickListener(view -> confirmReload(loaded, this::load));
        if (state != null && state.containsKey("version")) {
            version = state.getLong("version");
            loaded = true;
            enableSave(true);
        } else {
            load();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        if (loaded) {
            state.putLong("version", version);
        }
        super.onSaveInstanceState(state);
    }

    private void load() {
        if (id == 0) {
            loaded = true;
            enableSave(true);
            return;
        }
        loaded = false;
        enableSave(false);
        formMessage(getString(R.string.loading), false);
        exchange(api().client(id), client -> {
            version = client.version;
            putInput(R.id.edit_client_name, client.fullName);
            putInput(R.id.edit_client_phone, client.phone);
            putInput(R.id.edit_client_email, client.email);
            loaded = true;
            enableSave(true);
            formMessage(null, false);
        }, error -> formMessage(error.code() == 404 ? getString(R.string.client_missing) : errorText(error), true));
    }

    private void save(View view) {
        if (!loaded || !isAdmin()) {
            return;
        }
        String name = input(R.id.edit_client_name);
        String phone = input(R.id.edit_client_phone);
        String email = input(R.id.edit_client_email);
        if (name.isEmpty()) {
            fieldError(R.id.edit_client_name, R.string.required_field);
            return;
        }
        if (email.isEmpty() && phone.isEmpty()) {
            formMessage(getString(R.string.client_contact_required), false);
            return;
        }
        if (!phone.isEmpty() && (!phone.matches("\\+?[0-9() -]+")
                || phone.chars().filter(Character::isDigit).count() < 7)) {
            fieldError(R.id.edit_client_phone, R.string.invalid_client_phone);
            return;
        }
        if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            fieldError(R.id.edit_client_email, R.string.enter_email);
            return;
        }
        ClientPayload body = new ClientPayload(id == 0 ? null : version, name,
                phone.isEmpty() ? null : phone, email.isEmpty() ? null : email);
        Call<ClientSummary> call = id == 0 ? api().createClient(body) : api().updateClient(id, body);
        hideKeyboard(view);
        enableSave(false);
        formMessage(getString(R.string.saving), false);
        exchange(call, result -> {
            setResult(RESULT_OK);
            finish();
        }, error -> {
            enableSave(true);
            formMessage(errorText(error), id != 0 && error.code() == 409);
        });
    }
}
