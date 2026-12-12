package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

public enum Role {
    @SerializedName("VIEWER") VIEWER,
    @SerializedName("EDITOR") EDITOR,
    @SerializedName("ADMIN") ADMIN
}
