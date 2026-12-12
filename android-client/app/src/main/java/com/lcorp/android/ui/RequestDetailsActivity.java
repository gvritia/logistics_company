package com.lcorp.android.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.StringRes;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lcorp.android.R;
import com.lcorp.android.model.CatalogPerson;
import com.lcorp.android.model.RequestPayload;
import com.lcorp.android.model.TransportationRequest;
import com.lcorp.android.util.RequestText;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

public final class RequestDetailsActivity extends ReportActivity {
    private static final String REQUEST_ID = "requestId";
    private boolean changed;
    private final ActivityResultLauncher<Intent> editor = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    markChanged();
                    reloadReport();
                }
            });

    static Intent intent(Context context, String id) {
        return new Intent(context, RequestDetailsActivity.class).putExtra(REQUEST_ID, id);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null && state.getBoolean("changed")) {
            markChanged();
        }
        String id = getIntent().getStringExtra(REQUEST_ID);
        if (id == null || id.isEmpty()) {
            finish();
            return;
        }
        showReport(R.string.request_details, () -> api().request(id), this::render);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("changed", changed);
        super.onSaveInstanceState(state);
    }

    private void markChanged() {
        changed = true;
        setResult(RESULT_OK);
    }

    private void render(TransportationRequest request) {
        field(R.string.request_number, value(request.requestCode));
        field(R.string.cargo_description, value(request.cargoDescription));
        field(R.string.status, getString(RequestText.statusLabel(request.status)));
        field(R.string.list_scope, getString(request.archived ? R.string.archived_request : R.string.active_request));
        if (canEditRequests()) {
            View button = append(R.layout.request_actions_button);
            button.setOnClickListener(view -> showActions(request, view));
        }

        heading(R.string.route_heading);
        field(R.string.pickup_address, value(request.pickupAddress));
        field(R.string.delivery_address, value(request.deliveryAddress));
        field(R.string.planned_delivery, RequestText.date(this, request.plannedDeliveryAt));

        heading(R.string.cargo_heading);
        field(R.string.weight, RequestText.weight(this, request.weightKg));
        field(R.string.weight_category, getString(RequestText.weightCategoryLabel(request.weightCategory)));
        field(R.string.price, RequestText.price(this, request.price));
        field(R.string.fragile, getString(request.fragile ? R.string.answer_yes : R.string.answer_no));
        field(R.string.tags, request.tags == null || request.tags.isEmpty() ? getString(R.string.no_tags)
                : String.join(", ", request.tags));

        heading(R.string.participants);
        field(R.string.client, value(request.clientName));
        field(R.string.operator, value(request.operatorName));
        field(R.string.driver, value(request.driverName, R.string.driver_unassigned));
        field(R.string.created_at, RequestText.date(this, request.createdAt));
        field(R.string.updated_at, RequestText.date(this, request.updatedAt));

        heading(R.string.request_notes);
        new RequestNotes(this, request, append(R.layout.notes_section)).load();
    }

    private void showActions(TransportationRequest request, View button) {
        if (!findViewById(R.id.report_reload).isEnabled()) {
            return;
        }
        if (!canEditRequests()) {
            reloadReport();
            return;
        }
        List<RequestAction> actions = RequestAction.available(request, isAdmin());
        String[] labels = new String[actions.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = getString(actions.get(i).label);
        }
        new MaterialAlertDialogBuilder(this).setTitle(R.string.request_actions)
                .setItems(labels, (dialog, chosen) -> {
                    RequestAction action = actions.get(chosen);
                    switch (action) {
                        case EDIT -> editor.launch(RequestFormActivity.intent(this, request.id));
                        case ASSIGN -> selectDriver(request, button);
                        case DELETE -> confirmDelete(request, button);
                        default -> new MaterialAlertDialogBuilder(this).setTitle(action.label)
                                .setMessage(getString(R.string.confirm_request_action, request.requestCode))
                                .setNegativeButton(R.string.cancel, null)
                                .setPositiveButton(R.string.confirm, (confirm, which) -> {
                                    Call<TransportationRequest> call = action == RequestAction.ARCHIVE
                                            ? api().archiveRequest(request.id, request.version)
                                            : api().changeRequest(request.id, action.endpoint, request.version);
                                    applyAction(button, call);
                                }).show();
                    }
                }).show();
    }

    private void confirmDelete(TransportationRequest request, View button) {
        if (!isAdmin() || !request.archived || !request.permanentDeleteEnabled) {
            return;
        }
        new MaterialAlertDialogBuilder(this).setTitle(R.string.delete_request_permanently)
                .setMessage(getString(R.string.confirm_permanent_delete, request.requestCode))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    if (!isAdmin()) {
                        return;
                    }
                    button.setEnabled(false);
                    findViewById(R.id.report_reload).setEnabled(false);
                    exchange(api().deleteArchivedRequest(request.id, request.version), result -> {
                        markChanged();
                        finish();
                    }, error -> {
                        button.setEnabled(true);
                        findViewById(R.id.report_reload).setEnabled(true);
                        showActionMessage(errorText(error));
                        if (error.code() == 409) {
                            markChanged();
                            reloadReport();
                        }
                    });
                }).show();
    }

    private void selectDriver(TransportationRequest request, View button) {
        button.setEnabled(false);
        exchange(api().drivers(), drivers -> {
            button.setEnabled(true);
            List<CatalogPerson> active = new ArrayList<>();
            for (CatalogPerson driver : drivers) {
                if (driver.active) {
                    active.add(driver);
                }
            }
            if (active.isEmpty()) {
                showActionMessage(getString(R.string.no_active_drivers));
                return;
            }
            String[] names = new String[active.size()];
            for (int i = 0; i < names.length; i++) {
                names[i] = active.get(i).fullName;
            }
            new MaterialAlertDialogBuilder(this).setTitle(R.string.assign_driver)
                    .setItems(names, (dialog, chosen) -> applyAction(button, api().assignDriver(request.id,
                            new RequestPayload.Assignment(active.get(chosen).id, request.version))))
                    .setNegativeButton(R.string.cancel, null).show();
        }, error -> {
            button.setEnabled(true);
            showActionMessage(errorText(error));
        });
    }

    private void applyAction(View button, Call<TransportationRequest> call) {
        View reload = findViewById(R.id.report_reload);
        if (!reload.isEnabled() || !canEditRequests()) {
            return;
        }
        button.setEnabled(false);
        reload.setEnabled(false);
        exchange(call, updated -> {
            markChanged();
            Toast.makeText(this, R.string.request_updated, Toast.LENGTH_SHORT).show();
            reloadReport();
        }, error -> {
            button.setEnabled(true);
            reload.setEnabled(true);
            showActionMessage(errorText(error));
            if (error.code() == 409) {
                markChanged();
                reloadReport();
            }
        });
    }

    private void showActionMessage(String message) {
        new MaterialAlertDialogBuilder(this).setMessage(message).setPositiveButton(android.R.string.ok, null).show();
    }

    private String value(String text) {
        return value(text, R.string.unknown_value);
    }

    private String value(String text, @StringRes int missing) {
        return text == null || text.trim().isEmpty() ? getString(missing) : text;
    }
}
