package com.lcorp.android.ui;

import com.lcorp.android.model.TransportationRequest;

import org.junit.Test;

import java.util.List;

import static com.lcorp.android.ui.RequestAction.*;
import static org.junit.Assert.assertEquals;

public class RequestActionTest {
    @Test
    public void followsServerTransitionsAndKeepsArchivedRequestsReadOnly() {
        TransportationRequest request = new TransportationRequest();
        request.status = "CREATED";
        assertEquals(List.of(EDIT, APPROVE, CANCEL, ARCHIVE), available(request, false));
        request.status = "APPROVED";
        assertEquals(List.of(ASSIGN, CANCEL, ARCHIVE), available(request, false));
        request.driverId = 2L;
        assertEquals(List.of(UNASSIGN, START, CANCEL, ARCHIVE), available(request, false));
        request.status = "IN_TRANSIT";
        assertEquals(List.of(DELIVER, ARCHIVE), available(request, false));
        request.status = "DELIVERED";
        assertEquals(List.of(ARCHIVE), available(request, false));
        request.archived = true;
        assertEquals(List.of(RESTORE), available(request, true));
        request.permanentDeleteEnabled = true;
        assertEquals(List.of(RESTORE), available(request, false));
        assertEquals(List.of(RESTORE, DELETE), available(request, true));
    }
}
