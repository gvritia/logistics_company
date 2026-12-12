package com.lcorp.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Button;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lcorp.android.R;
import com.lcorp.android.model.BulkRequests;
import com.lcorp.android.model.RequestFilters;
import com.lcorp.android.model.TransportationPage;
import com.lcorp.android.model.TransportationRequest;
import com.lcorp.android.ui.adapter.RequestsAdapter;
import com.lcorp.android.util.RequestText;

import java.util.Collections;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import retrofit2.Call;

public final class RequestsActivity extends ProtectedActivity {
    private static final int PAGE_SIZE = 10;
    private static final int MAX_SELECTION = 100;
    private record Selection(BulkRequests.Target target, String code) {
    }

    private final Map<String, Selection> selected = new LinkedHashMap<>();
    private boolean selectMode;
    private boolean bulkBusy;
    private RequestsCsv csv;
    private RequestFilters filters = RequestFilters.DEFAULT;
    private String search = "";
    private int page;
    private Call<TransportationPage> pageCall;
    private EditText searchField;
    private RequestsAdapter adapter;
    private RecyclerView list;
    private SwipeRefreshLayout refresher;
    private TextView status;
    private TextView pageLabel;
    private TextView scopeLabel;
    private final ActivityResultLauncher<Intent> changes = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && refresher != null) {
                    loadPage(page);
                }
            });

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        csv = new RequestsCsv(this, state == null ? null : state.getBundle("csv"), () -> {
            clearSelection();
            loadPage(0);
        });
        if (!showSection(R.layout.activity_requests, R.string.requests)) {
            return;
        }
        if (state != null) {
            filters = RequestFilters.fromBundle(state.getBundle("filters"));
            search = state.getString("search", "");
            page = state.getInt("page");
            restoreSelection(state);
        }
        searchField = findViewById(R.id.request_search);
        searchField.setText(search);
        status = findViewById(R.id.request_list_status);
        pageLabel = findViewById(R.id.request_page_label);
        scopeLabel = findViewById(R.id.request_scope);
        list = findViewById(R.id.request_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RequestsAdapter(this::clickRequest);
        list.setAdapter(adapter);
        refresher = findViewById(R.id.request_refresh);
        refresher.setOnRefreshListener(() -> loadPage(page));
        View newRequest = findViewById(R.id.new_request);
        newRequest.setVisibility(canEditRequests() ? View.VISIBLE : View.GONE);
        newRequest.setOnClickListener(view -> changes.launch(RequestFormActivity.intent(this, null)));
        findViewById(R.id.apply_search).setOnClickListener(view -> runSearch());
        searchField.setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH) {
                runSearch();
                return true;
            }
            return false;
        });
        findViewById(R.id.open_filters).setOnClickListener(view -> openFilters());
        findViewById(R.id.request_retry).setOnClickListener(view -> loadPage(page));
        findViewById(R.id.previous_page).setOnClickListener(view -> loadPage(page - 1));
        findViewById(R.id.next_page).setOnClickListener(view -> loadPage(page + 1));
        findViewById(R.id.toggle_selection).setOnClickListener(view -> {
            if (selectMode) {
                clearSelection();
            } else {
                selectMode = true;
                updateSelection();
            }
        });
        findViewById(R.id.open_bulk_actions).setOnClickListener(view -> {
            if (selectMode && !bulkBusy && canEditRequests() && !selected.isEmpty()) {
                BulkRequestDialog.show(this, filters.archived(), selected.size(), this::applyBulk);
            }
        });
        updateSelection();
        loadPage(page);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putBundle("filters", filters.toBundle());
        state.putString("search", search);
        state.putInt("page", page);
        state.putBundle("csv", csv.saveState());
        state.putBoolean("selectMode", selectMode);
        Bundle selection = new Bundle();
        for (Selection item : selected.values()) {
            Bundle entry = new Bundle();
            entry.putLong("version", item.target().version);
            entry.putString("code", item.code());
            selection.putBundle(item.target().id, entry);
        }
        state.putBundle("selection", selection);
        super.onSaveInstanceState(state);
    }

    private void runSearch() {
        search = searchField.getText().toString().trim();
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(searchField.getWindowToken(), 0);
        searchField.clearFocus();
        clearSelection();
        loadPage(0);
    }

    private void openFilters() {
        View button = findViewById(R.id.open_filters);
        button.setEnabled(false);
        fetch(api().clients(), clients -> {
            button.setEnabled(true);
            RequestFilterDialog.show(this, filters, clients, updated -> {
                filters = updated;
                clearSelection();
                loadPage(0);
            });
        }, code -> {
            button.setEnabled(true);
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                    .setMessage(R.string.clients_load_error)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.requests, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        menu.findItem(R.id.csv_import).setVisible(canEditRequests()).setEnabled(!csv.isBusy());
        menu.findItem(R.id.csv_export).setEnabled(!csv.isBusy());
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.csv_import) {
            csv.chooseImport();
            return true;
        }
        if (item.getItemId() == R.id.csv_export) {
            Map<String, String> query = filters.query(search, 0, PAGE_SIZE);
            query.remove("page");
            query.remove("size");
            csv.chooseExport(query);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        csv.close();
        super.onDestroy();
    }

    private void restoreSelection(Bundle state) {
        selectMode = canEditRequests() && state.getBoolean("selectMode");
        Bundle saved = state.getBundle("selection");
        if (selectMode && saved != null) {
            for (String id : saved.keySet()) {
                Bundle entry = saved.getBundle(id);
                if (entry != null) {
                    selected.put(id, new Selection(new BulkRequests.Target(id, entry.getLong("version")),
                            entry.getString("code")));
                }
            }
        }
    }

    private void clickRequest(TransportationRequest request) {
        if (!selectMode) {
            changes.launch(RequestDetailsActivity.intent(this, request.id));
            return;
        }
        if (bulkBusy || !canEditRequests()) {
            updateSelection();
            return;
        }
        if (selected.containsKey(request.id)) {
            selected.remove(request.id);
        } else if (selected.size() < MAX_SELECTION) {
            selected.put(request.id, new Selection(new BulkRequests.Target(request.id, request.version),
                    request.requestCode));
        } else {
            new MaterialAlertDialogBuilder(this).setMessage(R.string.bulk_limit)
                    .setPositiveButton(android.R.string.ok, null).show();
        }
        updateSelection();
    }

    private void applyBulk(BulkRequestDialog.Operation operation) {
        if (selected.isEmpty() || bulkBusy || !canEditRequests()) {
            return;
        }
        Map<String, Selection> submitted = new LinkedHashMap<>(selected);
        ArrayList<BulkRequests.Target> targets = new ArrayList<>();
        for (Selection selection : submitted.values()) {
            targets.add(selection.target());
        }
        bulkBusy = true;
        updateSelection();
        exchange(api().bulk(new BulkRequests.Payload(targets, operation.action(), operation.status(), operation.tag())),
                result -> {
                    bulkBusy = false;
                    clearSelection();
                    loadPage(page);
                    StringBuilder summary = new StringBuilder(getString(R.string.bulk_result,
                            result.succeeded, result.failed));
                    if (result.failures != null) {
                        for (BulkRequests.Failure failure : result.failures) {
                            Selection selection = submitted.get(failure.id);
                            summary.append('\n').append(selection == null ? failure.id : selection.code())
                                    .append(" — ").append(failure.message);
                        }
                    }
                    new MaterialAlertDialogBuilder(this).setTitle(R.string.bulk_result_title).setMessage(summary)
                            .setPositiveButton(android.R.string.ok, null).show();
                }, error -> {
                    bulkBusy = false;
                    updateSelection();
                    new MaterialAlertDialogBuilder(this).setMessage(errorText(error))
                            .setPositiveButton(android.R.string.ok, null).show();
                });
    }

    private void clearSelection() {
        selected.clear();
        selectMode = false;
        updateSelection();
    }

    private void updateSelection() {
        boolean editable = canEditRequests();
        Button toggle = findViewById(R.id.toggle_selection);
        toggle.setVisibility(editable ? View.VISIBLE : View.GONE);
        toggle.setEnabled(!bulkBusy);
        toggle.setText(selectMode ? R.string.cancel_selection : R.string.start_selection);
        Button actions = findViewById(R.id.open_bulk_actions);
        actions.setVisibility(editable && selectMode ? View.VISIBLE : View.GONE);
        actions.setEnabled(!bulkBusy && !selected.isEmpty());
        actions.setText(getString(R.string.bulk_selected_count, selected.size()));
        adapter.showSelection(editable && selectMode, selected.keySet());
    }

    private void loadPage(int requested) {
        if (pageCall != null) {
            pageCall.cancel();
        }
        page = requested;
        adapter.submitList(Collections.emptyList());
        refresher.setRefreshing(true);
        setStatus(0, false);
        pageLabel.setText(R.string.loading);
        int scope = filters.archived() ? R.string.archived_requests : R.string.active_requests;
        scopeLabel.setText(filters.equals(RequestFilters.DEFAULT) ? getString(scope)
                : getString(R.string.filtered_scope, getString(scope)));
        setPagination(false, false);
        pageCall = api().requests(filters.query(search, requested, PAGE_SIZE));
        fetch(pageCall, result -> displayPage(result, requested), code -> {
            refresher.setRefreshing(false);
            pageLabel.setText(R.string.unknown_value);
            setStatus(errorMessage(code), true);
        });
    }

    private void displayPage(TransportationPage result, int requested) {
        int last = Math.max(result.totalPages - 1, 0);
        if (requested > last) {
            loadPage(last);
            return;
        }
        refresher.setRefreshing(false);
        page = result.page;
        if (result.items == null || result.items.isEmpty()) {
            pageLabel.setText(R.string.no_pages);
            setStatus(R.string.requests_empty, false);
        } else {
            adapter.submitList(result.items, () -> list.scrollToPosition(0));
            pageLabel.setText(getString(R.string.page_label, page + 1, result.totalPages,
                    RequestText.count(result.totalElements)));
        }
        setPagination(page > 0, page < last);
    }

    private void setPagination(boolean previous, boolean next) {
        findViewById(R.id.previous_page).setEnabled(previous);
        findViewById(R.id.next_page).setEnabled(next);
    }

    private void setStatus(int message, boolean retry) {
        status.setVisibility(message == 0 ? View.GONE : View.VISIBLE);
        if (message != 0) {
            status.setText(message);
        }
        findViewById(R.id.request_retry).setVisibility(retry ? View.VISIBLE : View.GONE);
    }
}
