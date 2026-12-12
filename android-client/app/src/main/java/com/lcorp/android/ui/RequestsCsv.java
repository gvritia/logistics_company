package com.lcorp.android.ui;

import android.net.Uri;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lcorp.android.R;
import com.lcorp.android.model.RequestCsv;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;

final class RequestsCsv {
    private static final int MAX_BYTES = 2_000_000;
    private static final MediaType CSV = MediaType.get("text/csv");

    private final RequestsActivity screen;
    private final Runnable onImport;
    private final ExecutorService files = Executors.newSingleThreadExecutor();
    private final ActivityResultLauncher<String[]> open;
    private final ActivityResultLauncher<String> create;
    private boolean busy;
    private String pendingMode;
    private Map<String, String> pendingExport;

    RequestsCsv(RequestsActivity screen, Bundle state, Runnable onImport) {
        this.screen = screen;
        this.onImport = onImport;
        if (state != null) {
            pendingMode = state.getString("mode");
            Bundle query = state.getBundle("export");
            if (query != null) {
                pendingExport = new LinkedHashMap<>();
                for (String key : query.keySet()) {
                    pendingExport.put(key, query.getString(key));
                }
            }
            busy = pendingMode != null || pendingExport != null;
        }
        open = screen.registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::read);
        create = screen.registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), this::write);
    }

    boolean isBusy() {
        return busy;
    }

    Bundle saveState() {
        Bundle state = new Bundle();
        state.putString("mode", pendingMode);
        if (pendingExport != null) {
            Bundle query = new Bundle();
            for (Map.Entry<String, String> entry : pendingExport.entrySet()) {
                query.putString(entry.getKey(), entry.getValue());
            }
            state.putBundle("export", query);
        }
        return state;
    }

    void chooseImport() {
        if (busy || !screen.canEditRequests()) {
            return;
        }
        String[] modes = {screen.getString(R.string.csv_create_only), screen.getString(R.string.csv_upsert)};
        new MaterialAlertDialogBuilder(screen).setTitle(R.string.csv_import)
                .setItems(modes, (dialog, chosen) -> {
                    pendingMode = chosen == 0 ? "CREATE_ONLY" : "UPSERT_BY_CODE";
                    setBusy(true);
                    open.launch(new String[]{"*/*"});
                }).setNegativeButton(R.string.cancel, null).show();
    }

    void chooseExport(Map<String, String> query) {
        if (!busy) {
            pendingExport = new LinkedHashMap<>(query);
            setBusy(true);
            create.launch("transportation-requests.csv");
        }
    }

    void close() {
        files.shutdown();
    }

    private void read(Uri uri) {
        String mode = pendingMode;
        pendingMode = null;
        if (uri == null || mode == null || !screen.canEditRequests()) {
            setBusy(false);
            return;
        }
        files.execute(() -> {
            try (InputStream input = screen.getContentResolver().openInputStream(uri);
                 ByteArrayOutputStream data = new ByteArrayOutputStream()) {
                if (input == null) {
                    throw new IOException();
                }
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    if (data.size() + count > MAX_BYTES) {
                        notifyFailure(R.string.csv_file_limit);
                        return;
                    }
                    data.write(buffer, 0, count);
                }
                if (data.size() == 0) {
                    notifyFailure(R.string.csv_file_limit);
                    return;
                }
                byte[] bytes = data.toByteArray();
                onScreen(() -> preview(bytes, mode));
            } catch (IOException | SecurityException exception) {
                notifyFailure(R.string.document_read_error);
            }
        });
    }

    private void preview(byte[] bytes, String mode) {
        screen.exchange(screen.api().previewCsv(part(bytes), mode), preview -> {
            StringBuilder summary = new StringBuilder(screen.getString(R.string.csv_preview_counts,
                    preview.totalRows, preview.validRows, preview.invalidRows));
            appendIssues(summary, preview.issues);
            MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(screen)
                    .setTitle(R.string.csv_preview).setMessage(summary)
                    .setOnCancelListener(value -> setBusy(false));
            if (preview.invalidRows == 0 && preview.validRows > 0 && preview.sha256 != null) {
                dialog.setNegativeButton(R.string.cancel, (value, which) -> setBusy(false))
                        .setPositiveButton(R.string.csv_apply, (value, which) -> importFile(bytes, mode, preview.sha256));
            } else {
                dialog.setPositiveButton(android.R.string.ok, (value, which) -> setBusy(false));
            }
            dialog.show();
        }, error -> fail(screen.errorText(error)));
    }

    private void importFile(byte[] bytes, String mode, String hash) {
        if (!screen.canEditRequests()) {
            fail(screen.getString(R.string.access_denied));
            return;
        }
        screen.exchange(screen.api().importCsv(part(bytes), mode, hash), result -> {
            setBusy(false);
            onImport.run();
            StringBuilder summary = new StringBuilder(screen.getString(R.string.csv_result_counts,
                    result.created, result.updated, result.skipped));
            appendIssues(summary, result.issues);
            show(R.string.csv_import, summary);
        }, error -> fail(screen.errorText(error)));
    }

    private void write(Uri uri) {
        Map<String, String> query = pendingExport;
        pendingExport = null;
        if (uri == null || query == null) {
            setBusy(false);
            return;
        }
        screen.exchange(screen.api().exportCsv(query), body -> files.execute(() -> copyExport(uri, body)),
                error -> fail(screen.errorText(error)));
    }

    private void copyExport(Uri uri, ResponseBody response) {
        try (ResponseBody body = response;
             InputStream input = body.byteStream();
             OutputStream output = screen.getContentResolver().openOutputStream(uri, "wt")) {
            if (output == null) {
                throw new IOException();
            }
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
        } catch (IOException | SecurityException exception) {
            notifyFailure(R.string.document_write_error);
            return;
        }
        onScreen(() -> {
            setBusy(false);
            show(R.string.csv_export, screen.getString(R.string.csv_saved));
        });
    }

    private void appendIssues(StringBuilder text, List<RequestCsv.Issue> issues) {
        if (issues != null) {
            for (RequestCsv.Issue issue : issues) {
                text.append('\n').append(screen.getString(R.string.csv_issue, issue.row, issue.field, issue.message));
            }
        }
    }

    private MultipartBody.Part part(byte[] bytes) {
        return MultipartBody.Part.createFormData("file", "requests.csv", RequestBody.create(bytes, CSV));
    }

    private void notifyFailure(int label) {
        onScreen(() -> fail(screen.getString(label)));
    }

    private void fail(String message) {
        setBusy(false);
        show(R.string.csv_error, message);
    }

    private void show(int title, CharSequence message) {
        new MaterialAlertDialogBuilder(screen).setTitle(title).setMessage(message)
                .setPositiveButton(android.R.string.ok, null).show();
    }

    private void setBusy(boolean active) {
        busy = active;
        screen.invalidateOptionsMenu();
    }

    private void onScreen(Runnable action) {
        screen.runOnUiThread(() -> {
            if (!screen.isFinishing() && !screen.isDestroyed()) {
                action.run();
            }
        });
    }
}
