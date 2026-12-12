package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

public final class ClientSummary {
    @SerializedName("id") public long id;
    @SerializedName("fullName") public String fullName;
    @SerializedName("phone") public String phone;
    @SerializedName("email") public String email;
    @SerializedName("active") public boolean active;
    @SerializedName("version") public long version;
}
