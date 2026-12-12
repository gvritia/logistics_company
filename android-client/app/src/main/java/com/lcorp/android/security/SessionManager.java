package com.lcorp.android.security;

import android.content.Context;

import com.google.gson.JsonParseException;
import com.lcorp.android.model.AuthPayloads;
import com.lcorp.android.model.CurrentUser;
import com.lcorp.android.net.AuthApi;
import com.lcorp.android.net.LogisticsApi;
import com.lcorp.android.net.LogisticsApiClient;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Call;
import retrofit2.Response;

import static com.lcorp.android.security.SessionFailure.Reason.*;

public final class SessionManager {
    private record AccessToken(Object sessionId, String value) {
        String bearer() {
            return "Bearer " + value;
        }

        @Override
        public String toString() {
            return "AccessToken";
        }
    }

    private record ActiveSession(AccessToken access, CurrentUser user) {
    }

    private final RefreshTokenStore refreshTokens;
    private final AuthApi authApi;
    private final LogisticsApi api;
    private volatile ActiveSession active;

    public SessionManager(Context context) {
        refreshTokens = new RefreshTokenStore(context.getApplicationContext());
        OkHttpClient anonymous = LogisticsApiClient.httpClient().build();
        authApi = LogisticsApiClient.retrofit(anonymous).create(AuthApi.class);
        OkHttpClient authorized = anonymous.newBuilder()
                .addInterceptor(this::authorize)
                .authenticator((route, response) -> retryUnauthorized(response))
                .build();
        api = LogisticsApiClient.retrofit(authorized).create(LogisticsApi.class);
    }

    public synchronized void signIn(String email, String password) throws SessionFailure {
        AuthPayloads.Login payload = new AuthPayloads.Login(email, password);
        Response<AuthPayloads.LoginResult> response = execute(authApi.login(payload));
        try {
            activate(requiredBody(response, INVALID_CREDENTIALS), new Object());
        } catch (SessionFailure failure) {
            clearLocal();
            throw failure;
        }
    }

    public synchronized void restore() throws SessionFailure {
        if (active != null) {
            return;
        }
        String token = refreshTokens.read();
        if (token != null) {
            refresh(token, new Object());
        }
    }

    public CurrentUser currentUser() {
        ActiveSession session = active;
        return session == null ? null : session.user();
    }

    public LogisticsApi api() {
        return api;
    }

    public synchronized void reloadUser() throws SessionFailure {
        requireActive();
        Response<CurrentUser> response = execute(api.currentUser());
        if (response.code() == 401) {
            clearLocal();
        }
        CurrentUser user = requiredBody(response, SESSION_EXPIRED);
        active = new ActiveSession(requireActive().access(), user);
    }

    public synchronized void changePassword(String currentPassword, String newPassword) throws SessionFailure {
        reloadUser();
        ActiveSession session = requireActive();
        AuthPayloads.ChangePassword payload = new AuthPayloads.ChangePassword(currentPassword, newPassword);
        Response<Void> response = execute(authApi.changePassword(session.access().bearer(), payload));
        if (response.code() == 400) {
            closeErrorBody(response);
            throw new SessionFailure(PASSWORD_REJECTED);
        }
        requireSuccess(response, INVALID_CURRENT_PASSWORD);
        // KR3 revokes all existing tokens when the password changes.
        clearLocal();
        try {
            signIn(session.user().getEmail(), newPassword);
        } catch (SessionFailure failure) {
            throw new SessionFailure(PASSWORD_CHANGED);
        }
    }

    public synchronized void signOut() throws SessionFailure {
        try {
            String token = refreshTokens.read();
            clearLocal();
            if (token != null) {
                requireSuccess(execute(authApi.logout(new AuthPayloads.Refresh(token))), SESSION_EXPIRED);
            }
        } catch (SessionFailure failure) {
            clearLocal();
            throw new SessionFailure(SIGNED_OUT_LOCALLY);
        }
    }

    private okhttp3.Response authorize(Interceptor.Chain chain) throws IOException {
        ActiveSession session = active;
        Request request = chain.request();
        if (session != null) {
            request = withAccess(request, session.access());
        }
        return chain.proceed(request);
    }

    private synchronized Request retryUnauthorized(okhttp3.Response response) {
        Request request = response.request();
        AccessToken sent = request.tag(AccessToken.class);
        ActiveSession session = active;
        if (response.priorResponse() != null || sent == null || session == null
                || sent.sessionId() != session.access().sessionId()) {
            return null;
        }

        // Another request may already have refreshed the token while this request waited.
        if (sent != session.access()) {
            return withAccess(request, session.access());
        }

        try {
            String token = refreshTokens.read();
            if (token == null) {
                clearLocal();
                return null;
            }
            refresh(token, sent.sessionId());
            return withAccess(request, requireActive().access());
        } catch (SessionFailure failure) {
            clearLocal();
            return null;
        }
    }

    private void refresh(String token, Object sessionId) throws SessionFailure {
        try {
            Response<AuthPayloads.LoginResult> response = execute(authApi.refresh(new AuthPayloads.Refresh(token)));
            activate(requiredBody(response, SESSION_EXPIRED), sessionId);
        } catch (SessionFailure failure) {
            clearLocal();
            throw failure;
        }
    }

    private void activate(AuthPayloads.LoginResult result, Object sessionId) throws SessionFailure {
        if (result.getAccessToken() == null || result.getRefreshToken() == null || result.getUser() == null) {
            throw new SessionFailure(SERVER);
        }
        refreshTokens.write(result.getRefreshToken());
        active = new ActiveSession(new AccessToken(sessionId, result.getAccessToken()), result.getUser());
    }

    private ActiveSession requireActive() throws SessionFailure {
        ActiveSession session = active;
        if (session == null) {
            throw new SessionFailure(SESSION_EXPIRED);
        }
        return session;
    }

    private void clearLocal() {
        active = null;
        refreshTokens.clear();
    }

    private static Request withAccess(Request request, AccessToken access) {
        return request.newBuilder().header("Authorization", access.bearer())
                .tag(AccessToken.class, access).build();
    }

    private static <T> Response<T> execute(Call<T> call) throws SessionFailure {
        try {
            return call.execute();
        } catch (JsonParseException exception) {
            throw new SessionFailure(SERVER);
        } catch (IOException exception) {
            throw new SessionFailure(NETWORK);
        }
    }

    private static <T> T requiredBody(Response<T> response, SessionFailure.Reason onUnauthorized)
            throws SessionFailure {
        requireSuccess(response, onUnauthorized);
        T body = response.body();
        if (body == null) {
            throw new SessionFailure(SERVER);
        }
        return body;
    }

    private static void requireSuccess(Response<?> response, SessionFailure.Reason onUnauthorized)
            throws SessionFailure {
        if (!response.isSuccessful()) {
            closeErrorBody(response);
            throw new SessionFailure(switch (response.code()) {
                case 401 -> onUnauthorized;
                case 429 -> RATE_LIMIT;
                default -> SERVER;
            });
        }
    }

    private static void closeErrorBody(Response<?> response) {
        okhttp3.ResponseBody error = response.errorBody();
        if (error != null) {
            error.close();
        }
    }
}
