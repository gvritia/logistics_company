package com.lcorp.android.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public final class RequestCsv {
    private RequestCsv() {
    }

    public static final class Issue {
        @SerializedName("row") public long row;
        @SerializedName("field") public String field;
        @SerializedName("message") public String message;
    }

    public static final class Preview {
        @SerializedName("totalRows") public int totalRows;
        @SerializedName("validRows") public int validRows;
        @SerializedName("invalidRows") public int invalidRows;
        @SerializedName("sha256") public String sha256;
        @SerializedName("issues") public List<Issue> issues;
    }

    public static final class Result {
        @SerializedName("created") public int created;
        @SerializedName("updated") public int updated;
        @SerializedName("skipped") public int skipped;
        @SerializedName("issues") public List<Issue> issues;
    }
}
