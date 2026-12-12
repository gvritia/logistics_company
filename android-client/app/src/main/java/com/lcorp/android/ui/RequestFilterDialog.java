package com.lcorp.android.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lcorp.android.R;
import com.lcorp.android.model.ClientSummary;
import com.lcorp.android.model.RequestFilters;
import com.lcorp.android.util.RequestText;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

final class RequestFilterDialog {
    private record Choice<T>(T value, String title) {
        @Override
        public String toString() {
            return title;
        }
    }

    private RequestFilterDialog() {
    }

    static void show(Context context, RequestFilters current, List<ClientSummary> clients,
                     Consumer<RequestFilters> onApply) {
        View form = LayoutInflater.from(context).inflate(R.layout.dialog_request_filters, null);
        Spinner client = form.findViewById(R.id.filter_client);
        Spinner status = form.findViewById(R.id.filter_status);
        Spinner fragile = form.findViewById(R.id.filter_fragile);
        Spinner category = form.findViewById(R.id.filter_category);
        Spinner archive = form.findViewById(R.id.filter_archive);
        Spinner weightOperator = form.findViewById(R.id.filter_weight_operator);
        Spinner sort = form.findViewById(R.id.filter_sort);
        EditText tag = form.findViewById(R.id.filter_tag);
        EditText weight = form.findViewById(R.id.filter_weight_value);

        List<Choice<Long>> clientOptions = new ArrayList<>();
        clientOptions.add(choice(context, null, R.string.all_clients));
        for (ClientSummary item : clients) {
            clientOptions.add(new Choice<>(item.id, item.fullName));
        }
        if (current.clientId() != null && clients.stream().noneMatch(item -> item.id == current.clientId())) {
            clientOptions.add(new Choice<>(current.clientId(), context.getString(R.string.client_unknown,
                    current.clientId())));
        }
        choices(client, clientOptions, current.clientId());

        List<Choice<String>> statuses = new ArrayList<>();
        statuses.add(choice(context, null, R.string.all_statuses));
        for (String value : Arrays.asList("CREATED", "APPROVED", "IN_TRANSIT", "DELIVERED", "CANCELLED")) {
            statuses.add(choice(context, value, RequestText.statusLabel(value)));
        }
        choices(status, statuses, current.status());
        choices(fragile, Arrays.asList(choice(context, null, R.string.all_cargo),
                choice(context, "true", R.string.only_fragile), choice(context, "false", R.string.only_non_fragile)),
                current.fragile());
        choices(category, Arrays.asList(choice(context, null, R.string.all_weights),
                choice(context, "LIGHT", R.string.weight_light), choice(context, "MEDIUM", R.string.weight_medium),
                choice(context, "HEAVY", R.string.weight_heavy)), current.weightCategory());
        choices(archive, Arrays.asList(choice(context, false, R.string.active_requests),
                choice(context, true, R.string.archived_requests)), current.archived());
        choices(weightOperator, Arrays.asList(choice(context, null, R.string.no_weight_comparison),
                choice(context, "eq", R.string.weight_equal), choice(context, "lt", R.string.weight_less),
                choice(context, "lte", R.string.weight_at_most), choice(context, "gt", R.string.weight_greater),
                choice(context, "gte", R.string.weight_at_least)), current.weightOp());
        choices(sort, Arrays.asList(choice(context, "createdAt,desc", R.string.sort_newest),
                choice(context, "createdAt,asc", R.string.sort_oldest),
                choice(context, "plannedDeliveryAt,asc", R.string.sort_delivery),
                choice(context, "requestCode,asc", R.string.sort_code),
                choice(context, "weightKg,asc", R.string.sort_weight_asc),
                choice(context, "weightKg,desc", R.string.sort_weight_desc),
                choice(context, "price,asc", R.string.sort_price_asc),
                choice(context, "price,desc", R.string.sort_price_desc)), current.sort());
        tag.setText(current.tag());
        weight.setText(current.weightValue());

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.filters)
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setNeutralButton(R.string.reset_filters, (item, which) -> onApply.accept(RequestFilters.DEFAULT))
                .setPositiveButton(R.string.apply_filters, null)
                .create();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.setOnShowListener(item -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String operator = selected(weightOperator);
            String weightInput = weight.getText().toString().trim();
            if (operator == null && !weightInput.isEmpty()) {
                weight.setError(context.getString(R.string.choose_weight_operator));
                return;
            }
            String parsedWeight = null;
            if (operator != null) {
                try {
                    parsedWeight = RequestFilters.parseWeight(weightInput);
                } catch (IllegalArgumentException error) {
                    weight.setError(context.getString(R.string.invalid_weight));
                    return;
                }
            }
            String enteredTag = tag.getText().toString().trim();
            onApply.accept(new RequestFilters(selected(client), selected(status), selected(fragile),
                    selected(category), enteredTag.isEmpty() ? null : enteredTag, selected(archive),
                    operator, parsedWeight, selected(sort)));
            dialog.dismiss();
        }));
        dialog.show();
    }

    private static <T> Choice<T> choice(Context context, T value, int label) {
        return new Choice<>(value, context.getString(label));
    }

    private static <T> void choices(Spinner spinner, List<Choice<T>> options, T value) {
        ArrayAdapter<Choice<T>> adapter = new ArrayAdapter<>(spinner.getContext(),
                android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        for (int index = 0; index < options.size(); index++) {
            if (Objects.equals(options.get(index).value(), value)) {
                spinner.setSelection(index);
                break;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T selected(Spinner spinner) {
        return ((Choice<T>) spinner.getSelectedItem()).value();
    }
}
