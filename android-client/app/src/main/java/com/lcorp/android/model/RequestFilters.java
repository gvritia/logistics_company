package com.lcorp.android.model;

import android.os.Bundle;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public record RequestFilters(Long clientId, String status, String fragile, String weightCategory,
                             String tag, boolean archived, String weightOp, String weightValue,
                             String sort) {
    public static final RequestFilters DEFAULT = new RequestFilters(null, null, null, null, null,
            false, null, null, "createdAt,desc");

    public Map<String, String> query(String search, int page, int size) {
        Map<String, String> query = new LinkedHashMap<>();
        add(query, "q", search);
        add(query, "clientId", clientId);
        add(query, "status", status);
        add(query, "fragile", fragile);
        add(query, "weightCategory", weightCategory);
        add(query, "tag", tag);
        add(query, "weightOp", weightOp);
        add(query, "weightValue", weightValue);
        query.put("archived", Boolean.toString(archived));
        query.put("sort", sort);
        query.put("page", Integer.toString(page));
        query.put("size", Integer.toString(size));
        return query;
    }

    public Bundle toBundle() {
        Bundle bundle = new Bundle();
        if (clientId != null) {
            bundle.putLong("client", clientId);
        }
        bundle.putString("status", status);
        bundle.putString("fragile", fragile);
        bundle.putString("category", weightCategory);
        bundle.putString("tag", tag);
        bundle.putBoolean("archived", archived);
        bundle.putString("weightOp", weightOp);
        bundle.putString("weightValue", weightValue);
        bundle.putString("sort", sort);
        return bundle;
    }

    public static RequestFilters fromBundle(Bundle bundle) {
        if (bundle == null) {
            return DEFAULT;
        }
        Long client = bundle.containsKey("client") ? bundle.getLong("client") : null;
        return new RequestFilters(client, bundle.getString("status"), bundle.getString("fragile"),
                bundle.getString("category"), bundle.getString("tag"), bundle.getBoolean("archived"),
                bundle.getString("weightOp"), bundle.getString("weightValue"),
                bundle.getString("sort", DEFAULT.sort()));
    }

    public static String parseWeight(String input) {
        String cleaned = input.trim().replace(',', '.');
        if (!cleaned.matches("[0-9]+(?:\\.[0-9]{1,3})?")) {
            throw new IllegalArgumentException("Invalid weight");
        }
        BigDecimal number = new BigDecimal(cleaned);
        if (number.signum() <= 0 || number.precision() > 12) {
            throw new IllegalArgumentException("Invalid weight");
        }
        return number.toPlainString();
    }

    private static void add(Map<String, String> query, String key, Object value) {
        if (value != null && !value.toString().trim().isEmpty()) {
            query.put(key, value.toString());
        }
    }
}
