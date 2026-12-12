package com.lcorp.android.ui;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.lcorp.android.LogisticsApplication;
import com.lcorp.android.R;
import com.lcorp.android.model.CurrentUser;
import com.lcorp.android.security.SessionFailure;
import com.lcorp.android.security.SessionManager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AccountViewModel extends AndroidViewModel {
    enum Screen { LOGIN, PASSWORD, MENU }

    record State(Screen screen, CurrentUser user, boolean busy, int message) {
    }

    @FunctionalInterface
    private interface SessionAction {
        void run() throws SessionFailure;
    }

    private final SessionManager session;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final MutableLiveData<State> state = new MutableLiveData<>(new State(Screen.LOGIN, null, false, 0));

    public AccountViewModel(Application application) {
        super(application);
        session = ((LogisticsApplication) application).session();
        submit(session::restore, R.string.restoring_session, 0);
    }

    LiveData<State> state() {
        return state;
    }

    void signIn(String email, String password) {
        submit(() -> session.signIn(email, password), R.string.signing_in, 0);
    }

    void reloadProfile() {
        submit(session::reloadUser, R.string.updating_profile, R.string.profile_updated);
    }

    void changePassword(String currentPassword, String newPassword) {
        submit(() -> session.changePassword(currentPassword, newPassword),
                R.string.changing_password, R.string.password_changed);
    }

    void signOut() {
        submit(session::signOut, R.string.signing_out, R.string.signed_out);
    }

    void openPasswordForm() {
        State current = state.getValue();
        if (current != null && !current.busy() && current.user() != null) {
            state.setValue(new State(Screen.PASSWORD, current.user(), false, 0));
        }
    }

    void closePasswordForm() {
        State current = state.getValue();
        if (current != null && !current.busy() && current.user() != null
                && !current.user().isPasswordChangeRequired()) {
            state.setValue(new State(Screen.MENU, current.user(), false, 0));
        }
    }

    private void submit(SessionAction action, int busyMessage, int successMessage) {
        State previous = state.getValue();
        if (previous == null || previous.busy()) {
            return;
        }
        state.setValue(new State(previous.screen(), previous.user(), true, busyMessage));
        worker.execute(() -> {
            try {
                action.run();
                publishSession(successMessage, false);
            } catch (SessionFailure failure) {
                publishSession(messageFor(failure), previous.screen() == Screen.PASSWORD);
            }
        });
    }

    private void publishSession(int message, boolean keepPasswordForm) {
        CurrentUser user = session.currentUser();
        Screen screen;
        if (user == null) {
            screen = Screen.LOGIN;
        } else if (user.isPasswordChangeRequired() || keepPasswordForm) {
            screen = Screen.PASSWORD;
        } else {
            screen = Screen.MENU;
        }
        state.postValue(new State(screen, user, false, message));
    }

    private int messageFor(SessionFailure failure) {
        return switch (failure.getReason()) {
            case INVALID_CREDENTIALS -> R.string.wrong_credentials;
            case INVALID_CURRENT_PASSWORD -> R.string.wrong_current_password;
            case PASSWORD_REJECTED -> R.string.invalid_new_password;
            case NETWORK -> R.string.network_error;
            case SERVER -> R.string.server_error;
            case RATE_LIMIT -> R.string.rate_limited;
            case SESSION_EXPIRED -> R.string.session_expired;
            case SECURE_STORAGE -> R.string.session_storage_error;
            case PASSWORD_CHANGED -> R.string.sign_in_after_password_change;
            case SIGNED_OUT_LOCALLY -> R.string.signed_out_locally;
        };
    }

    @Override
    protected void onCleared() {
        worker.shutdown();
    }
}
