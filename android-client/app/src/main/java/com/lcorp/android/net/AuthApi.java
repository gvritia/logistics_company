package com.lcorp.android.net;

import com.lcorp.android.model.AuthPayloads;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

public interface AuthApi {
    @POST("auth/login")
    Call<AuthPayloads.LoginResult> login(@Body AuthPayloads.Login body);

    @POST("auth/refresh")
    Call<AuthPayloads.LoginResult> refresh(@Body AuthPayloads.Refresh body);

    @POST("auth/logout")
    Call<Void> logout(@Body AuthPayloads.Refresh body);

    @POST("auth/change-password")
    Call<Void> changePassword(@Header("Authorization") String authorization,
                              @Body AuthPayloads.ChangePassword body);
}
