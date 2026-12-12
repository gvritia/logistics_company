package com.lcorp.android.ui;

import android.content.Context;
import android.text.InputFilter;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lcorp.android.R;
import com.lcorp.android.util.RequestText;

import java.util.function.Consumer;

final class BulkRequestDialog {
    record Operation(String action, String status, String tag) {
    }

    private BulkRequestDialog() {
    }

    static void show(Context context, boolean archived, int count, Consumer<Operation> apply) {
        if (archived) {
            confirm(context, count, R.string.restore_request, new Operation("RESTORE", null, null), apply);
            return;
        }
        String[] labels = {context.getString(R.string.archive_request), context.getString(R.string.bulk_change_status),
                context.getString(R.string.bulk_add_tag), context.getString(R.string.bulk_remove_tag)};
        new MaterialAlertDialogBuilder(context).setTitle(R.string.bulk_actions)
                .setItems(labels, (dialog, which) -> {
                    switch (which) {
                        case 0 -> confirm(context, count, R.string.archive_request,
                                new Operation("ARCHIVE", null, null), apply);
                        case 1 -> chooseStatus(context, count, apply);
                        case 2 -> editTag(context, count, true, apply);
                        case 3 -> editTag(context, count, false, apply);
                        default -> { }
                    }
                }).setNegativeButton(R.string.cancel, null).show();
    }

    private static void chooseStatus(Context context, int count, Consumer<Operation> apply) {
        String[] codes = {"APPROVED", "IN_TRANSIT", "DELIVERED", "CANCELLED"};
        String[] labels = new String[codes.length];
        for (int i = 0; i < codes.length; i++) {
            labels[i] = context.getString(RequestText.statusLabel(codes[i]));
        }
        new MaterialAlertDialogBuilder(context).setTitle(R.string.bulk_change_status)
                .setItems(labels, (dialog, which) -> confirm(context, count, RequestText.statusLabel(codes[which]),
                        new Operation("CHANGE_STATUS", codes[which], null), apply))
                .setNegativeButton(R.string.cancel, null).show();
    }

    private static void editTag(Context context, int count, boolean add, Consumer<Operation> apply) {
        EditText field = new EditText(context);
        field.setSingleLine(true);
        field.setHint(R.string.tag_filter);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(50)});
        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(add ? R.string.bulk_add_tag : R.string.bulk_remove_tag)
                .setMessage(context.getString(R.string.bulk_confirm, count))
                .setView(field).setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm, null).create();
        dialog.setOnShowListener(value -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String tag = field.getText().toString().trim();
            if (tag.isEmpty()) {
                field.setError(context.getString(R.string.required_field));
                return;
            }
            dialog.dismiss();
            apply.accept(new Operation(add ? "ADD_TAG" : "REMOVE_TAG", null, tag));
        }));
        dialog.show();
    }

    private static void confirm(Context context, int count, int title, Operation operation,
                                Consumer<Operation> apply) {
        new MaterialAlertDialogBuilder(context).setTitle(title).setMessage(context.getString(R.string.bulk_confirm, count))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.confirm, (dialog, which) -> apply.accept(operation)).show();
    }
}
