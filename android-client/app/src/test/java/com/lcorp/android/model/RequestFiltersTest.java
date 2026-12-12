package com.lcorp.android.model;

import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.*;

public class RequestFiltersTest {
    @Test
    public void sendsOnlySelectedFiltersAndUsesZeroBasedPages() {
        RequestFilters filters = new RequestFilters(7L, "CREATED", "true", null, "glass",
                true, "gte", "1200.5", "weightKg,asc");
        assertEquals(Map.ofEntries(
                Map.entry("q", "ваза"), Map.entry("page", "1"), Map.entry("size", "10"),
                Map.entry("clientId", "7"), Map.entry("status", "CREATED"), Map.entry("fragile", "true"),
                Map.entry("tag", "glass"), Map.entry("archived", "true"), Map.entry("weightOp", "gte"),
                Map.entry("weightValue", "1200.5"), Map.entry("sort", "weightKg,asc")),
                filters.query("ваза", 1, 10));
        assertEquals(Map.of("archived", "false", "page", "0", "size", "10", "sort", "createdAt,desc"),
                RequestFilters.DEFAULT.query("", 0, 10));
    }

    @Test
    public void acceptsDecimalCommaAndRejectsValuesOutsideTheContract() {
        assertEquals("1200.50", RequestFilters.parseWeight("1200,50"));
        assertEquals("0.001", RequestFilters.parseWeight("0.001"));
        assertThrows(IllegalArgumentException.class, () -> RequestFilters.parseWeight("0"));
        assertThrows(IllegalArgumentException.class, () -> RequestFilters.parseWeight("1.2345"));
        assertThrows(IllegalArgumentException.class, () -> RequestFilters.parseWeight("1e4"));
    }
}
