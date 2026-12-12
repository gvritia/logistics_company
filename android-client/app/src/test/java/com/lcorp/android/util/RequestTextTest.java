package com.lcorp.android.util;

import com.lcorp.android.R;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class RequestTextTest {
    @Test
    public void mapsServerStatusAndCategoryWithoutShowingWireNames() {
        assertEquals(R.string.status_in_transit, RequestText.statusLabel("IN_TRANSIT"));
        assertEquals(R.string.status_cancelled, RequestText.statusLabel("CANCELLED"));
        assertEquals(R.string.weight_medium, RequestText.weightCategoryLabel("MEDIUM"));
        assertEquals(R.string.unknown_value, RequestText.statusLabel("FUTURE_STATUS"));
        assertEquals(R.string.unknown_value, RequestText.weightCategoryLabel(null));
    }
}
