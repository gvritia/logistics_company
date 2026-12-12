package com.lcorp.android.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;
import android.widget.Spinner;
import android.widget.TextView;

import com.lcorp.android.R;
import com.lcorp.android.model.CatalogPerson;
import com.lcorp.android.model.ClientSummary;
import com.lcorp.android.model.RequestPayload;
import com.lcorp.android.model.TransportationRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import retrofit2.Call;

public final class RequestFormActivity extends EditFormActivity {
    private static final String REQUEST_ID = "requestId";
    private static final int[] TEXT_FIELDS = {R.id.edit_request_code, R.id.edit_cargo, R.id.edit_pickup,
            R.id.edit_delivery, R.id.edit_weight, R.id.edit_price, R.id.edit_tags};
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);

    private record Option(long id, String name) {
        @Override public String toString() { return name; }
    }

    private String id;
    private long version;
    private boolean loaded;
    private int loadId;
    private Bundle draft;
    private LocalDateTime planned;
    private List<ClientSummary> clients;
    private List<CatalogPerson> operators;
    private TransportationRequest request;

    static Intent intent(Context context, String requestId) {
        return new Intent(context, RequestFormActivity.class).putExtra(REQUEST_ID, requestId);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        id = getIntent().getStringExtra(REQUEST_ID);
        if (!showSection(R.layout.activity_request_form, id == null ? R.string.new_request : R.string.edit_request)) {
            return;
        }
        if (!canEditRequests()) {
            enableSave(false);
            formMessage(getString(R.string.access_denied), false);
            return;
        }
        draft = state == null ? null : state.getBundle("draft");
        findViewById(R.id.edit_date).setOnClickListener(view -> chooseDate());
        findViewById(R.id.edit_time).setOnClickListener(view -> chooseTime());
        findViewById(R.id.form_save).setOnClickListener(this::save);
        findViewById(R.id.form_reload).setOnClickListener(view -> confirmReload(loaded, () -> {
            draft = null;
            load();
        }));
        load();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        if (loaded) {
            Bundle snapshot = new Bundle();
            for (int field : TEXT_FIELDS) {
                snapshot.putString(Integer.toString(field), input(field));
            }
            snapshot.putLong("client", selected(R.id.edit_client));
            snapshot.putLong("operator", selected(R.id.edit_operator));
            snapshot.putBoolean("fragile", fragile().isChecked());
            snapshot.putLong("version", version);
            snapshot.putString("planned", planned.toString());
            state.putBundle("draft", snapshot);
        } else if (draft != null) {
            state.putBundle("draft", draft);
        }
        super.onSaveInstanceState(state);
    }

    private void load() {
        loaded = false;
        clients = null;
        operators = null;
        request = null;
        enableSave(false);
        setDateEnabled(false);
        formMessage(getString(R.string.loading), false);
        int currentLoad = ++loadId;
        fetch(api().clients(), data -> {
            if (currentLoad == loadId) {
                clients = data;
                bindIfReady();
            }
        }, code -> showLoadError(currentLoad, code));
        fetch(api().operators(), data -> {
            if (currentLoad == loadId) {
                operators = data;
                bindIfReady();
            }
        }, code -> showLoadError(currentLoad, code));
        if (id != null) {
            fetch(api().request(id), data -> {
                if (currentLoad == loadId) {
                    request = data;
                    bindIfReady();
                }
            }, code -> showLoadError(currentLoad, code));
        }
    }

    private void showLoadError(int currentLoad, int code) {
        if (currentLoad == loadId) {
            loadId++;
            formMessage(getString(errorMessage(code)), true);
        }
    }

    private void bindIfReady() {
        if (clients == null || operators == null || (id != null && request == null)) {
            return;
        }
        if (!canEditRequests() || (request != null && (request.archived || !"CREATED".equals(request.status)))) {
            formMessage(getString(R.string.request_cannot_edit), false);
            return;
        }

        long originalClient = request == null ? 0 : request.clientId;
        long clientId = draft == null ? originalClient : draft.getLong("client");
        long operatorId = draft != null ? draft.getLong("operator") : request == null ? 0 : request.operatorId;
        List<Option> clientOptions = new ArrayList<>();
        clientOptions.add(new Option(0, getString(R.string.choose_client)));
        for (ClientSummary client : clients) {
            if (client.active || client.id == originalClient) {
                clientOptions.add(new Option(client.id, client.active ? client.fullName
                        : getString(R.string.inactive_client_name, client.fullName)));
            }
        }
        List<Option> operatorOptions = new ArrayList<>();
        operatorOptions.add(new Option(0, getString(R.string.choose_operator)));
        for (CatalogPerson operator : operators) {
            operatorOptions.add(new Option(operator.id, operator.fullName));
        }
        bindOptions(R.id.edit_client, clientOptions, clientId);
        bindOptions(R.id.edit_operator, operatorOptions, operatorId);
        planned = LocalDateTime.now().plusDays(1).withSecond(0).withNano(0);
        if (draft != null) {
            for (int field : TEXT_FIELDS) {
                putInput(field, draft.getString(Integer.toString(field)));
            }
            fragile().setChecked(draft.getBoolean("fragile"));
            planned = LocalDateTime.parse(draft.getString("planned"));
            version = draft.getLong("version");
        } else if (request != null) {
            fillFromRequest();
        } else {
            for (int field : TEXT_FIELDS) {
                putInput(field, "");
            }
            fragile().setChecked(false);
        }
        draft = null;
        updateDates();
        loaded = true;
        setDateEnabled(true);
        boolean ready = clientOptions.size() > 1 && operatorOptions.size() > 1;
        enableSave(ready);
        formMessage(ready ? null : getString(R.string.request_missing_references), !ready);
    }

    private void fillFromRequest() {
        putInput(R.id.edit_request_code, request.requestCode);
        putInput(R.id.edit_cargo, request.cargoDescription);
        putInput(R.id.edit_pickup, request.pickupAddress);
        putInput(R.id.edit_delivery, request.deliveryAddress);
        putInput(R.id.edit_weight, request.weightKg.toPlainString());
        putInput(R.id.edit_price, request.price.toPlainString());
        putInput(R.id.edit_tags, request.tags == null ? "" : String.join("\n", request.tags));
        fragile().setChecked(request.fragile);
        planned = LocalDateTime.parse(request.plannedDeliveryAt);
        version = request.version;
    }

    private void bindOptions(int id, List<Option> choices, long selection) {
        Spinner spinner = findViewById(id);
        ArrayAdapter<Option> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, choices);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        for (int index = 0; index < choices.size(); index++) {
            if (choices.get(index).id() == selection) {
                spinner.setSelection(index);
                break;
            }
        }
    }

    private long selected(int id) {
        Spinner spinner = findViewById(id);
        return spinner.getSelectedItem() instanceof Option option ? option.id() : 0;
    }

    private CompoundButton fragile() {
        return findViewById(R.id.edit_fragile);
    }

    private void chooseDate() {
        new DatePickerDialog(this, (picker, year, month, day) -> {
            planned = LocalDateTime.of(LocalDate.of(year, month + 1, day), planned.toLocalTime());
            updateDates();
        }, planned.getYear(), planned.getMonthValue() - 1, planned.getDayOfMonth()).show();
    }

    private void chooseTime() {
        new TimePickerDialog(this, (picker, hour, minute) -> {
            planned = LocalDateTime.of(planned.toLocalDate(), LocalTime.of(hour, minute));
            updateDates();
        }, planned.getHour(), planned.getMinute(), DateFormat.is24HourFormat(this)).show();
    }

    private void setDateEnabled(boolean enabled) {
        findViewById(R.id.edit_date).setEnabled(enabled);
        findViewById(R.id.edit_time).setEnabled(enabled);
    }

    private void updateDates() {
        ((TextView) findViewById(R.id.edit_date)).setText(DATE.format(planned));
        ((TextView) findViewById(R.id.edit_time)).setText(TIME.format(planned));
    }

    private void save(View view) {
        if (!loaded || !canEditRequests()) {
            return;
        }
        String code = input(R.id.edit_request_code);
        if (!code.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,39}")) {
            fieldError(R.id.edit_request_code, R.string.invalid_request_code);
            return;
        }
        long clientId = selected(R.id.edit_client);
        long operatorId = selected(R.id.edit_operator);
        if (clientId == 0 || operatorId == 0) {
            formMessage(getString(R.string.choose_request_references), false);
            return;
        }
        String cargo = input(R.id.edit_cargo);
        String pickup = input(R.id.edit_pickup);
        String delivery = input(R.id.edit_delivery);
        if (cargo.isEmpty() || pickup.isEmpty() || delivery.isEmpty()) {
            int missing = cargo.isEmpty() ? R.id.edit_cargo : pickup.isEmpty() ? R.id.edit_pickup : R.id.edit_delivery;
            fieldError(missing, R.string.required_field);
            return;
        }
        if (pickup.equalsIgnoreCase(delivery)) {
            fieldError(R.id.edit_delivery, R.string.same_addresses);
            return;
        }
        BigDecimal weight = amount(R.id.edit_weight, 9, 3, R.string.invalid_request_weight);
        if (weight == null) {
            return;
        }
        BigDecimal price = amount(R.id.edit_price, 10, 2, R.string.invalid_request_price);
        if (price == null) {
            return;
        }
        Set<String> tags = tags();
        if (tags == null) {
            fieldError(R.id.edit_tags, R.string.invalid_request_tags);
            return;
        }
        if (request != null && !planned.isAfter(LocalDateTime.parse(request.createdAt))) {
            formMessage(getString(R.string.invalid_delivery_date), false);
            return;
        }
        RequestPayload body = new RequestPayload(id == null ? null : version, code, clientId, operatorId,
                cargo, weight, price, pickup, delivery, planned.toString(), fragile().isChecked(), tags);
        Call<TransportationRequest> call = id == null ? api().createRequest(body) : api().updateRequest(id, body);
        hideKeyboard(view);
        enableSave(false);
        formMessage(getString(R.string.saving), false);
        exchange(call, result -> {
            setResult(RESULT_OK);
            finish();
        }, error -> {
            enableSave(true);
            formMessage(errorText(error), id != null && error.code() == 409);
        });
    }

    private BigDecimal amount(int field, int digits, int fraction, int error) {
        String value = input(field).replace(',', '.');
        if (value.matches("[0-9]{1," + digits + "}(?:\\.[0-9]{1," + fraction + "})?")) {
            BigDecimal parsed = new BigDecimal(value);
            if (parsed.signum() > 0) {
                return parsed;
            }
        }
        fieldError(field, error);
        return null;
    }

    private Set<String> tags() {
        String text = input(R.id.edit_tags);
        if (request != null && request.tags != null && text.equals(String.join("\n", request.tags).trim())) {
            return new LinkedHashSet<>(request.tags);
        }
        Set<String> tags = new LinkedHashSet<>();
        for (String line : text.split("\\r?\\n")) {
            String tag = line.trim();
            if (tag.length() > 50) {
                return null;
            }
            if (!tag.isEmpty()) {
                tags.add(tag);
            }
        }
        return tags.size() > 20 ? null : tags;
    }
}
