package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

import java.math.BigDecimal;
import java.util.List;

public final class TransportationRequest {
    @SerializedName("id") public String id;
    @SerializedName("requestCode") public String requestCode;
    @SerializedName("cargoDescription") public String cargoDescription;
    @SerializedName("clientName") public String clientName;
    @SerializedName("clientId") public long clientId;
    @SerializedName("operatorName") public String operatorName;
    @SerializedName("operatorId") public long operatorId;
    @SerializedName("driverName") public String driverName;
    @SerializedName("driverId") public Long driverId;
    @SerializedName("pickupAddress") public String pickupAddress;
    @SerializedName("deliveryAddress") public String deliveryAddress;
    @SerializedName("weightKg") public BigDecimal weightKg;
    @SerializedName("price") public BigDecimal price;
    @SerializedName("status") public String status;
    @SerializedName("weightCategory") public String weightCategory;
    @SerializedName("fragile") public boolean fragile;
    @SerializedName("archived") public boolean archived;
    @SerializedName("tags") public List<String> tags;
    @SerializedName("plannedDeliveryAt") public String plannedDeliveryAt;
    @SerializedName("createdAt") public String createdAt;
    @SerializedName("updatedAt") public String updatedAt;
    @SerializedName("version") public long version;
    @SerializedName("permanentDeleteEnabled") public boolean permanentDeleteEnabled;
}
