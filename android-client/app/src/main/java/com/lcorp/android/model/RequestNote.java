package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

public final class RequestNote {
    @SerializedName("id") public String id;
    @SerializedName("authorId") public String authorId;
    @SerializedName("authorName") public String authorName;
    @SerializedName("body") public String body;
    @SerializedName("pinned") public boolean pinned;
    @SerializedName("createdAt") public String createdAt;
    @SerializedName("updatedAt") public String updatedAt;
    @SerializedName("version") public long version;

    public static final class Payload {
        @SerializedName("body") private final String body;
        @SerializedName("pinned") private final boolean pinned;
        @SerializedName("version") private final Long version;

        public Payload(String body, boolean pinned, Long version) {
            this.body = body;
            this.pinned = pinned;
            this.version = version;
        }
    }
}
