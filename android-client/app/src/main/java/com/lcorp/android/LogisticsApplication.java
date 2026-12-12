package com.lcorp.android;

import android.app.Application;

import com.lcorp.android.security.SessionManager;

public final class LogisticsApplication extends Application {
    private SessionManager session;

    @Override
    public void onCreate() {
        super.onCreate();
        session = new SessionManager(this);
    }

    public SessionManager session() {
        return session;
    }
}
