package com.lcorp.android.security;

public final class SessionFailure extends Exception {
    public enum Reason {
        INVALID_CREDENTIALS, INVALID_CURRENT_PASSWORD, PASSWORD_REJECTED,
        NETWORK, SERVER, RATE_LIMIT, SESSION_EXPIRED, SECURE_STORAGE, PASSWORD_CHANGED, SIGNED_OUT_LOCALLY
    }

    private final Reason reason;

    SessionFailure(Reason reason) {
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
