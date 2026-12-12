package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

public final class ClientPayload {
    @SerializedName("version") private final Long version;
    @SerializedName("fullName") private final String fullName;
    @SerializedName("phone") private final String phone;
    @SerializedName("email") private final String email;

    public ClientPayload(Long version, String fullName, String phone, String email) {
        this.version = version;
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
    }
}
