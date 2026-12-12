package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

import java.math.BigDecimal;
import java.util.List;

public final class TransportationAnalytics {
    @SerializedName("total") public long total;
    @SerializedName("active") public long active;
    @SerializedName("archived") public long archived;
    @SerializedName("fragile") public long fragile;
    @SerializedName("nonFragile") public long nonFragile;
    @SerializedName("averageWeightKg") public BigDecimal averageWeightKg;
    @SerializedName("byClient") public List<ClientCount> byClient;
    @SerializedName("byStatus") public List<StatusCount> byStatus;
    @SerializedName("byWeightCategory") public List<WeightCount> byWeightCategory;

    public static final class ClientCount {
        @SerializedName("clientName") public String clientName;
        @SerializedName("count") public long count;
    }

    public static final class StatusCount {
        @SerializedName("status") public String status;
        @SerializedName("count") public long count;
    }

    public static final class WeightCount {
        @SerializedName("category") public String category;
        @SerializedName("count") public long count;
    }
}
