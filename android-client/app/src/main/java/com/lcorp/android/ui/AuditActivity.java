package com.lcorp.android.ui;

import android.os.Bundle;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lcorp.android.R;
import com.lcorp.android.model.AdminModels;
import com.lcorp.android.util.RequestText;

import retrofit2.Call;

public final class AuditActivity extends AdminPageActivity<AdminModels.AuditEvent> {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (setupPage(state, R.string.audit, true, null)) {
            reloadPage();
        }
    }

    @Override
    protected Call<AdminModels.Page<AdminModels.AuditEvent>> pageCall(int page, int size, String query) {
        return api().audit(query.isEmpty() ? null : query, page, size);
    }

    @Override
    protected void renderRow(AdminModels.AuditEvent event) {
        String actor = event.userEmail == null ? getString(R.string.unknown_value) : event.userEmail;
        String meta = getString(R.string.note_author_time, actor, RequestText.eventTime(this, event.occurredAt));
        row(event.eventType, meta, event.description, () -> {
            String description = getString(R.string.audit_event_details, meta, show(event.entityType),
                    show(event.entityId), show(event.description), show(event.correlationId));
            new MaterialAlertDialogBuilder(this).setTitle(event.eventType).setMessage(description)
                    .setPositiveButton(R.string.close, null).show();
        });
    }

    private String show(String value) {
        return value == null ? getString(R.string.unknown_value) : value;
    }
}
