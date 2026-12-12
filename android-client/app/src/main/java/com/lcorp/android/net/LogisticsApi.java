package com.lcorp.android.net;

import com.lcorp.android.model.AdminModels;
import com.lcorp.android.model.BulkRequests;
import com.lcorp.android.model.CatalogPerson;
import com.lcorp.android.model.ClientPayload;
import com.lcorp.android.model.ClientSummary;
import com.lcorp.android.model.CurrentUser;
import com.lcorp.android.model.RequestCsv;
import com.lcorp.android.model.RequestNote;
import com.lcorp.android.model.RequestPayload;
import com.lcorp.android.model.SystemInfo;
import com.lcorp.android.model.TransportationAnalytics;
import com.lcorp.android.model.TransportationPage;
import com.lcorp.android.model.TransportationRequest;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.Part;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;
import retrofit2.http.Streaming;

public interface LogisticsApi {
    @GET("system/info")
    Call<SystemInfo> systemInfo();

    @GET("auth/me")
    Call<CurrentUser> currentUser();

    @GET("requests")
    Call<TransportationPage> requests(@QueryMap Map<String, String> query);

    @GET("requests/{id}")
    Call<TransportationRequest> request(@Path("id") String id);

    @POST("requests")
    Call<TransportationRequest> createRequest(@Body RequestPayload body);

    @PUT("requests/{id}")
    Call<TransportationRequest> updateRequest(@Path("id") String id, @Body RequestPayload body);

    @DELETE("requests/{id}")
    Call<TransportationRequest> archiveRequest(@Path("id") String id, @Query("version") long version);

    @DELETE("requests/{id}/permanent")
    Call<Void> deleteArchivedRequest(@Path("id") String id, @Query("version") long version);

    @POST("requests/{id}/{action}")
    Call<TransportationRequest> changeRequest(@Path("id") String id, @Path("action") String action,
                                               @Query("version") long version);

    @POST("requests/{id}/assign")
    Call<TransportationRequest> assignDriver(@Path("id") String id, @Body RequestPayload.Assignment body);

    @GET("requests/{id}/notes")
    Call<List<RequestNote>> notes(@Path("id") String requestId);

    @POST("requests/{id}/notes")
    Call<RequestNote> createNote(@Path("id") String requestId, @Body RequestNote.Payload body);

    @PUT("requests/{id}/notes/{noteId}")
    Call<RequestNote> updateNote(@Path("id") String requestId, @Path("noteId") String noteId,
                                 @Body RequestNote.Payload body);

    @DELETE("requests/{id}/notes/{noteId}")
    Call<Void> deleteNote(@Path("id") String requestId, @Path("noteId") String noteId,
                          @Query("version") long version);

    @POST("requests/bulk")
    Call<BulkRequests.Result> bulk(@Body BulkRequests.Payload body);

    @Multipart
    @POST("requests/import/preview")
    Call<RequestCsv.Preview> previewCsv(@Part MultipartBody.Part file, @Query("mode") String mode);

    @Multipart
    @POST("requests/import/apply")
    Call<RequestCsv.Result> importCsv(@Part MultipartBody.Part file, @Query("mode") String mode,
                                      @Query("expectedSha256") String hash);

    @Streaming
    @GET("requests/export")
    Call<ResponseBody> exportCsv(@QueryMap Map<String, String> query);

    @GET("admin/users")
    Call<AdminModels.Page<AdminModels.User>> users(@Query("page") int page, @Query("size") int size);

    @POST("admin/users")
    Call<AdminModels.TemporaryPassword> createUser(@Body AdminModels.UserPayload body);

    @PUT("admin/users/{id}")
    Call<AdminModels.User> updateUser(@Path("id") String userId, @Body AdminModels.UserPayload body);

    @POST("admin/users/{id}/reset-password")
    Call<AdminModels.TemporaryPassword> resetUserPassword(@Path("id") String userId,
                                                          @Body AdminModels.ResetPassword body);

    @GET("admin/audit")
    Call<AdminModels.Page<AdminModels.AuditEvent>> audit(@Query("q") String search,
                                                       @Query("page") int page, @Query("size") int size);

    @GET("clients")
    Call<List<ClientSummary>> clients();

    @GET("clients/{id}")
    Call<ClientSummary> client(@Path("id") long id);

    @POST("clients")
    Call<ClientSummary> createClient(@Body ClientPayload body);

    @PUT("clients/{id}")
    Call<ClientSummary> updateClient(@Path("id") long id, @Body ClientPayload body);

    @POST("clients/{id}/{action}")
    Call<ClientSummary> changeClientActivity(@Path("id") long id, @Path("action") String action,
                                              @Query("version") long version);

    @GET("operators")
    Call<List<CatalogPerson>> operators();

    @GET("drivers")
    Call<List<CatalogPerson>> drivers();

    @GET("analytics/summary")
    Call<TransportationAnalytics> analytics();
}
