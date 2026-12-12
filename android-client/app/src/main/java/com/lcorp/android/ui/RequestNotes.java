package com.lcorp.android.ui;

import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lcorp.android.R;
import com.lcorp.android.model.CurrentUser;
import com.lcorp.android.model.RequestNote;
import com.lcorp.android.model.TransportationRequest;
import com.lcorp.android.util.RequestText;

import java.util.List;
import java.util.Objects;

import retrofit2.Call;

final class RequestNotes {
    private final RequestDetailsActivity screen;
    private final TransportationRequest request;
    private final View section;
    private final TextView status;
    private final View add;
    private final View retry;
    private final LinearLayout list;
    private boolean busy;

    RequestNotes(RequestDetailsActivity screen, TransportationRequest request, View section) {
        this.screen = screen;
        this.request = request;
        this.section = section;
        status = section.findViewById(R.id.notes_status);
        add = section.findViewById(R.id.add_note);
        retry = section.findViewById(R.id.retry_notes);
        list = section.findViewById(R.id.notes_list);
        retry.setOnClickListener(view -> load());
        add.setVisibility(canAdd() ? View.VISIBLE : View.GONE);
        add.setOnClickListener(view -> edit(null));
    }

    void load() {
        setBusy(true);
        retry.setVisibility(View.GONE);
        status.setVisibility(View.VISIBLE);
        status.setText(R.string.loading);
        screen.exchange(screen.api().notes(request.id), notes -> {
            if (section.isAttachedToWindow()) {
                setBusy(false);
                render(notes);
            }
        }, error -> {
            if (section.isAttachedToWindow()) {
                setBusy(false);
                status.setText(screen.errorText(error));
                retry.setVisibility(View.VISIBLE);
            }
        });
    }

    private void render(List<RequestNote> notes) {
        list.removeAllViews();
        status.setVisibility(notes.isEmpty() ? View.VISIBLE : View.GONE);
        status.setText(R.string.notes_empty);
        for (RequestNote note : notes) {
            View row = screen.getLayoutInflater().inflate(R.layout.row_request_note, list, false);
            TextView meta = row.findViewById(R.id.note_meta);
            String author = note.authorName == null ? screen.getString(R.string.unknown_value) : note.authorName;
            meta.setText(screen.getString(R.string.note_author_time, author,
                    RequestText.eventTime(screen, note.createdAt)));
            TextView body = row.findViewById(R.id.note_body);
            body.setText(note.body);
            row.findViewById(R.id.note_pinned).setVisibility(note.pinned ? View.VISIBLE : View.GONE);
            View actions = row.findViewById(R.id.note_actions);
            actions.setVisibility(canChange(note) ? View.VISIBLE : View.GONE);
            actions.setOnClickListener(view -> {
                if (!busy && canChange(note)) {
                    actions(note);
                }
            });
            list.addView(row);
        }
    }

    private void actions(RequestNote note) {
        String[] labels = {screen.getString(R.string.edit_note), screen.getString(R.string.delete_note)};
        new MaterialAlertDialogBuilder(screen).setTitle(R.string.request_notes)
                .setItems(labels, (dialog, which) -> {
                    if (which == 0) {
                        edit(note);
                    } else {
                        new MaterialAlertDialogBuilder(screen).setTitle(R.string.delete_note)
                                .setMessage(R.string.confirm_note_delete)
                                .setNegativeButton(R.string.cancel, null)
                                .setPositiveButton(R.string.delete, (confirm, positive) -> {
                                    if (!busy && canChange(note)) {
                                        save(screen.api().deleteNote(request.id, note.id, note.version));
                                    }
                                }).show();
                    }
                }).show();
    }

    private void edit(RequestNote note) {
        if (busy || !(note == null ? canAdd() : canChange(note))) {
            return;
        }
        View form = screen.getLayoutInflater().inflate(R.layout.dialog_note, null);
        EditText body = form.findViewById(R.id.note_edit_body);
        CheckBox pinned = form.findViewById(R.id.note_edit_pinned);
        if (note != null) {
            body.setText(note.body);
            pinned.setChecked(note.pinned);
        }
        AlertDialog dialog = new MaterialAlertDialogBuilder(screen)
                .setTitle(note == null ? R.string.add_note : R.string.edit_note)
                .setView(form).setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save_form, null).create();
        dialog.setOnShowListener(item -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String text = body.getText().toString().trim();
            if (text.isEmpty()) {
                body.setError(screen.getString(R.string.required_field));
                return;
            }
            RequestNote.Payload payload = new RequestNote.Payload(text, pinned.isChecked(),
                    note == null ? null : note.version);
            save(note == null ? screen.api().createNote(request.id, payload)
                    : screen.api().updateNote(request.id, note.id, payload));
            dialog.dismiss();
        }));
        dialog.show();
    }

    private <T> void save(Call<T> call) {
        setBusy(true);
        screen.exchange(call, ignored -> {
            if (section.isAttachedToWindow()) {
                load();
            }
        }, error -> {
            if (!section.isAttachedToWindow()) {
                return;
            }
            setBusy(false);
            new MaterialAlertDialogBuilder(screen).setMessage(screen.errorText(error))
                    .setPositiveButton(android.R.string.ok, null).show();
            if (error.code() == 409 || error.code() == 404) {
                load();
            }
        });
    }

    private void setBusy(boolean active) {
        busy = active;
        add.setEnabled(!active);
    }

    private boolean canAdd() {
        return !request.archived && screen.canEditRequests();
    }

    private boolean canChange(RequestNote note) {
        CurrentUser user = screen.currentUser();
        return canAdd() && user != null && (screen.isAdmin()
                || (note.authorId != null && Objects.equals(note.authorId, user.getId())));
    }
}
