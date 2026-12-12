package com.lcorp.android.net;

import com.lcorp.android.BuildConfig;

import java.util.UUID;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class LogisticsApiClient {
    private LogisticsApiClient() {
    }

    public static OkHttpClient.Builder httpClient() {
        return new OkHttpClient.Builder()
                .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                        .header("X-Correlation-ID", UUID.randomUUID().toString())
                        .build()));
    }

    public static Retrofit retrofit(OkHttpClient httpClient) {
        return new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(httpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
    }
}
