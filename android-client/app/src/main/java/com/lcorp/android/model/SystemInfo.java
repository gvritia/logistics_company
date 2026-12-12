package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

public final class SystemInfo {
    @SerializedName("name")
    private String name;
    @SerializedName("phase")
    private String phase;

    public String getName() {
        return name;
    }

    public String getPhase() {
        return phase;
    }
}
