package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

import java.math.BigDecimal;
import java.util.Set;

public final class RequestPayload {
    @SerializedName("version") private final Long version;
    @SerializedName("requestCode") private final String requestCode;
    @SerializedName("clientId") private final long clientId;
    @SerializedName("operatorId") private final long operatorId;
    @SerializedName("cargoDescription") private final String cargoDescription;
    @SerializedName("weightKg") private final BigDecimal weightKg;
    @SerializedName("price") private final BigDecimal price;
    @SerializedName("pickupAddress") private final String pickupAddress;
    @SerializedName("deliveryAddress") private final String deliveryAddress;
    @SerializedName("plannedDeliveryAt") private final String plannedDeliveryAt;
    @SerializedName("fragile") private final boolean fragile;
    @SerializedName("tags") private final Set<String> tags;

    public RequestPayload(Long version, String requestCode, long clientId, long operatorId,
                          String cargoDescription, BigDecimal weightKg, BigDecimal price,
                          String pickupAddress, String deliveryAddress, String plannedDeliveryAt,
                          boolean fragile, Set<String> tags) {
        this.version = version;
        this.requestCode = requestCode;
        this.clientId = clientId;
        this.operatorId = operatorId;
        this.cargoDescription = cargoDescription;
        this.weightKg = weightKg;
        this.price = price;
        this.pickupAddress = pickupAddress;
        this.deliveryAddress = deliveryAddress;
        this.plannedDeliveryAt = plannedDeliveryAt;
        this.fragile = fragile;
        this.tags = tags;
    }

    public static final class Assignment {
        @SerializedName("driverId") private final long driverId;
        @SerializedName("version") private final long version;

        public Assignment(long driverId, long version) {
            this.driverId = driverId;
            this.version = version;
        }
    }
}
