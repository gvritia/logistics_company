package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public final class TransportationPage {
    @SerializedName("items") public List<TransportationRequest> items;
    @SerializedName("page") public int page;
    @SerializedName("totalPages") public int totalPages;
    @SerializedName("totalElements") public long totalElements;
}
