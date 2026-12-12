package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public final class BulkRequests {
    private BulkRequests() {
    }

    public static final class Target {
        @SerializedName("id") public final String id;
        @SerializedName("version") public final long version;

        public Target(String id, long version) {
            this.id = id;
            this.version = version;
        }
    }

    public static final class Payload {
        @SerializedName("items") private final List<Target> items;
        @SerializedName("action") private final String action;
        @SerializedName("status") private final String status;
        @SerializedName("tag") private final String tag;

        public Payload(List<Target> items, String action, String status, String tag) {
            this.items = items;
            this.action = action;
            this.status = status;
            this.tag = tag;
        }
    }

    public static final class Result {
        @SerializedName("succeeded") public int succeeded;
        @SerializedName("failed") public int failed;
        @SerializedName("failures") public List<Failure> failures;
    }

    public static final class Failure {
        @SerializedName("id") public String id;
        @SerializedName("message") public String message;
    }
}
