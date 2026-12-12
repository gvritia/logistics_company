package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

public final class CatalogPerson {
    @SerializedName("id") public long id;
    @SerializedName("fullName") public String fullName;
    @SerializedName("active") public boolean active;
}
