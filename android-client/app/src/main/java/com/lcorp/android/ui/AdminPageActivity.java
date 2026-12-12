package com.lcorp.android.ui;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.lcorp.android.R;
import com.lcorp.android.model.AdminModels;
import com.lcorp.android.util.RequestText;

import retrofit2.Call;

abstract class AdminPageActivity<T> extends ProtectedActivity {
    private static final int PAGE_SIZE = 20;
    private LinearLayout rows;
    private TextView status;
    private TextView pageLabel;
    private View retry;
    private EditText search;
    private ScrollView scroll;
    private Call<AdminModels.Page<T>> inFlight;
    private int page;
    private String query = "";

    protected boolean setupPage(Bundle state, int title, boolean searchable, Runnable addAction) {
        if (!showSection(R.layout.activity_admin_page, title)) {
            return false;
        }
        if (!isAdmin()) {
            Toast.makeText(this, R.string.access_denied, Toast.LENGTH_SHORT).show();
            finish();
            return false;
        }
        if (state != null) {
            page = state.getInt("page");
            query = state.getString("query", "");
        }
        rows = findViewById(R.id.admin_rows);
        status = findViewById(R.id.admin_status);
        pageLabel = findViewById(R.id.admin_page_label);
        retry = findViewById(R.id.admin_retry);
        scroll = findViewById(R.id.admin_scroll);
        search = findViewById(R.id.admin_search);
        search.setText(query);
        findViewById(R.id.admin_search_bar).setVisibility(searchable ? View.VISIBLE : View.GONE);
        findViewById(R.id.admin_apply_search).setOnClickListener(view -> search());
        search.setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH) {
                search();
                return true;
            }
            return false;
        });
        View add = findViewById(R.id.admin_add);
        add.setVisibility(addAction == null ? View.GONE : View.VISIBLE);
        if (addAction != null) {
            add.setOnClickListener(view -> {
                if (isAdmin()) {
                    addAction.run();
                }
            });
        }
        retry.setOnClickListener(view -> reloadPage());
        findViewById(R.id.admin_previous).setOnClickListener(view -> loadPage(page - 1));
        findViewById(R.id.admin_next).setOnClickListener(view -> loadPage(page + 1));
        return true;
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putInt("page", page);
        state.putString("query", query);
        super.onSaveInstanceState(state);
    }

    protected void reloadPage() {
        loadPage(page);
    }

    protected abstract Call<AdminModels.Page<T>> pageCall(int page, int size, String query);

    protected abstract void renderRow(T item);

    protected void row(CharSequence title, CharSequence subtitle, CharSequence body, Runnable action) {
        View card = getLayoutInflater().inflate(R.layout.row_admin_item, rows, false);
        ((TextView) card.findViewById(R.id.admin_item_title)).setText(title);
        ((TextView) card.findViewById(R.id.admin_item_subtitle)).setText(subtitle);
        TextView details = card.findViewById(R.id.admin_item_body);
        details.setVisibility(body == null || body.length() == 0 ? View.GONE : View.VISIBLE);
        details.setText(body);
        card.setOnClickListener(view -> {
            if (isAdmin()) {
                action.run();
            }
        });
        rows.addView(card);
    }

    private void search() {
        query = search.getText().toString().trim();
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(search.getWindowToken(), 0);
        search.clearFocus();
        loadPage(0);
    }

    private void loadPage(int requested) {
        if (!isAdmin()) {
            finish();
            return;
        }
        if (inFlight != null) {
            inFlight.cancel();
        }
        page = requested;
        rows.removeAllViews();
        status.setText(R.string.loading);
        status.setVisibility(View.VISIBLE);
        pageLabel.setText(R.string.unknown_value);
        retry.setVisibility(View.GONE);
        setPaging(false, false);
        inFlight = pageCall(requested, PAGE_SIZE, query);
        exchange(inFlight, result -> {
            int last = Math.max(0, result.totalPages - 1);
            if (requested > last) {
                loadPage(last);
                return;
            }
            page = result.page;
            if (result.items == null || result.items.isEmpty()) {
                status.setText(R.string.admin_no_items);
                pageLabel.setText(R.string.no_pages);
            } else {
                for (T item : result.items) {
                    renderRow(item);
                }
                status.setVisibility(View.GONE);
                pageLabel.setText(getString(R.string.page_label, page + 1, result.totalPages,
                        RequestText.count(result.totalElements)));
                scroll.scrollTo(0, 0);
            }
            setPaging(page > 0, page < last);
        }, error -> {
            status.setText(errorText(error));
            retry.setVisibility(View.VISIBLE);
        });
    }

    private void setPaging(boolean previous, boolean next) {
        findViewById(R.id.admin_previous).setEnabled(previous);
        findViewById(R.id.admin_next).setEnabled(next);
    }
}
