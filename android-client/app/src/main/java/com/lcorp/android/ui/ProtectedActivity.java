package com.lcorp.android.ui;

import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.lcorp.android.LogisticsApplication;
import com.lcorp.android.R;
import com.lcorp.android.model.CurrentUser;
import com.lcorp.android.model.Role;
import com.lcorp.android.net.LogisticsApi;
import com.lcorp.android.security.SessionManager;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

abstract class ProtectedActivity extends AppCompatActivity {
    protected record ApiFailure(int code, String message) {
    }

    private final List<Call<?>> pending = new ArrayList<>();

    protected boolean showSection(int layout, int title) {
        if (needsAccountScreen()) {
            openAccountScreen();
            return false;
        }
        setContentView(layout);
        ScreenInsets.apply(findViewById(R.id.section_root));
        Toolbar toolbar = findViewById(R.id.section_toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        return true;
    }

    protected LogisticsApi api() {
        return session().api();
    }

    protected boolean isAdmin() {
        CurrentUser user = currentUser();
        return user != null && user.hasRole(Role.ADMIN);
    }

    protected boolean canEditRequests() {
        CurrentUser user = currentUser();
        return user != null && (user.hasRole(Role.ADMIN) || user.hasRole(Role.EDITOR));
    }

    protected CurrentUser currentUser() {
        return session().currentUser();
    }

    protected <T> void fetch(Call<T> call, Consumer<T> success, IntConsumer failure) {
        exchange(call, success, error -> failure.accept(error.code()));
    }

    protected <T> void exchange(Call<T> call, Consumer<T> success, Consumer<ApiFailure> failure) {
        pending.add(call);
        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
                pending.remove(call);
                if (!canRender(call)) {
                    closeResponse(response);
                    return;
                }
                // The authenticator can invalidate the session or receive a password-change requirement.
                if (needsAccountScreen()) {
                    closeResponse(response);
                    openAccountScreen();
                } else if (response.isSuccessful() && (response.body() != null || response.code() == 204)) {
                    success.accept(response.body());
                } else {
                    failure.accept(new ApiFailure(response.code(), readError(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<T> call, @NonNull Throwable error) {
                pending.remove(call);
                if (canRender(call)) {
                    failure.accept(new ApiFailure(0, null));
                }
            }
        });
    }

    private static void closeResponse(Response<?> response) {
        if (response.errorBody() != null) {
            response.errorBody().close();
        }
        if (response.body() instanceof ResponseBody body) {
            body.close();
        }
    }

    protected String errorText(ApiFailure error) {
        return error.message() != null ? error.message() : getString(errorMessage(error.code()));
    }

    private String readError(Response<?> response) {
        if (response.errorBody() == null) {
            return null;
        }
        try (var body = response.errorBody()) {
            if (response.code() != 400 && response.code() != 409) {
                return null;
            }
            var message = JsonParser.parseString(body.string()).getAsJsonObject().get("message");
            return message == null || message.isJsonNull() ? null : message.getAsString();
        } catch (RuntimeException | IOException ignored) {
            return null;
        }
    }

    protected int errorMessage(int code) {
        return switch (code) {
            case 0 -> R.string.network_error;
            case 403 -> R.string.access_denied;
            case 404 -> R.string.request_missing;
            case 409 -> R.string.data_conflict;
            case 429 -> R.string.rate_limited;
            default -> R.string.server_error;
        };
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onDestroy() {
        for (Call<?> call : pending) {
            call.cancel();
        }
        pending.clear();
        super.onDestroy();
    }

    private boolean canRender(Call<?> call) {
        return !call.isCanceled() && !isFinishing() && !isDestroyed();
    }

    private boolean needsAccountScreen() {
        CurrentUser user = session().currentUser();
        return user == null || user.isPasswordChangeRequired();
    }

    private SessionManager session() {
        return ((LogisticsApplication) getApplication()).session();
    }

    private void openAccountScreen() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
