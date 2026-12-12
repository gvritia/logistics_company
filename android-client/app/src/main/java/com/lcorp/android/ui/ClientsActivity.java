package com.lcorp.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lcorp.android.R;
import com.lcorp.android.model.ClientSummary;
import com.lcorp.android.ui.adapter.ClientsAdapter;

import java.util.List;

import retrofit2.Call;

public final class ClientsActivity extends ProtectedActivity {
    private SwipeRefreshLayout refresher;
    private TextView status;
    private View retry;
    private View newClient;
    private ClientsAdapter adapter;
    private Call<List<ClientSummary>> listCall;
    private boolean changingClient;
    private final ActivityResultLauncher<Intent> editor = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && refresher != null) {
                    reload();
                }
            });

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!showSection(R.layout.activity_clients, R.string.clients)) {
            return;
        }
        RecyclerView list = findViewById(R.id.client_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ClientsAdapter(this::openClient);
        list.setAdapter(adapter);

        refresher = findViewById(R.id.client_refresh);
        status = findViewById(R.id.client_list_status);
        retry = findViewById(R.id.client_retry);
        newClient = findViewById(R.id.new_client);
        retry.setOnClickListener(view -> reload());
        refresher.setOnRefreshListener(this::reload);
        newClient.setVisibility(isAdmin() ? View.VISIBLE : View.GONE);
        newClient.setOnClickListener(view -> editor.launch(ClientFormActivity.intent(this, 0)));
        reload();
    }

    private void reload() {
        if (changingClient) {
            refresher.setRefreshing(false);
            return;
        }
        if (listCall != null) {
            listCall.cancel();
        }
        status.setVisibility(View.GONE);
        retry.setVisibility(View.GONE);
        refresher.setRefreshing(true);
        listCall = api().clients();
        fetch(listCall, data -> {
            refresher.setRefreshing(false);
            newClient.setVisibility(isAdmin() ? View.VISIBLE : View.GONE);
            adapter.submitList(data);
            if (data.isEmpty()) {
                status.setVisibility(View.VISIBLE);
                status.setText(R.string.clients_empty);
            }
        }, code -> {
            refresher.setRefreshing(false);
            status.setVisibility(View.VISIBLE);
            status.setText(errorMessage(code));
            retry.setVisibility(View.VISIBLE);
        });
    }

    private void openClient(ClientSummary client) {
        if (changingClient) {
            return;
        }
        StringBuilder info = new StringBuilder(getString(client.active ? R.string.client_active : R.string.client_inactive));
        if (client.phone != null) {
            info.append('\n').append(client.phone);
        }
        if (client.email != null) {
            info.append('\n').append(client.email);
        }
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this).setTitle(client.fullName)
                .setMessage(info).setNegativeButton(R.string.close, null);
        if (isAdmin()) {
            int toggle = client.active ? R.string.deactivate_client : R.string.activate_client;
            dialog.setPositiveButton(R.string.edit_client,
                            (item, which) -> editor.launch(ClientFormActivity.intent(this, client.id)))
                    .setNeutralButton(toggle, (item, which) -> confirmActivity(client, toggle));
        }
        dialog.show();
    }

    private void confirmActivity(ClientSummary client, int action) {
        new MaterialAlertDialogBuilder(this).setTitle(action).setMessage(client.fullName)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm, (dialog, which) -> changeActivity(client)).show();
    }

    private void changeActivity(ClientSummary client) {
        if (!isAdmin() || changingClient) {
            return;
        }
        changingClient = true;
        newClient.setEnabled(false);
        exchange(api().changeClientActivity(client.id, client.active ? "deactivate" : "activate", client.version),
                result -> {
                    changingClient = false;
                    newClient.setEnabled(true);
                    Toast.makeText(this, R.string.client_updated, Toast.LENGTH_SHORT).show();
                    reload();
                }, error -> {
                    changingClient = false;
                    newClient.setEnabled(true);
                    new MaterialAlertDialogBuilder(this).setMessage(errorText(error))
                            .setPositiveButton(android.R.string.ok, null).show();
                    if (error.code() == 409 || error.code() == 404) {
                        reload();
                    }
                });
    }
}
