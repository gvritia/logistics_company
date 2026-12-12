package com.lcorp.android.ui;

import com.lcorp.android.R;
import com.lcorp.android.model.TransportationRequest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

enum RequestAction {
    EDIT(null, R.string.edit_request),
    APPROVE("approve", R.string.approve_request),
    CANCEL("cancel", R.string.cancel_request),
    ASSIGN("assign", R.string.assign_driver),
    UNASSIGN("unassign", R.string.unassign_driver),
    START("start", R.string.start_request),
    DELIVER("deliver", R.string.deliver_request),
    ARCHIVE(null, R.string.archive_request),
    RESTORE("restore", R.string.restore_request),
    DELETE(null, R.string.delete_request_permanently);

    final String endpoint;
    final int label;

    RequestAction(String endpoint, int label) {
        this.endpoint = endpoint;
        this.label = label;
    }

    static List<RequestAction> available(TransportationRequest request, boolean admin) {
        if (request.archived) {
            if (admin && request.permanentDeleteEnabled) {
                return java.util.Arrays.asList(RESTORE, DELETE);
            }
            return Collections.singletonList(RESTORE);
        }
        List<RequestAction> actions = new ArrayList<>();
        String status = request.status == null ? "" : request.status;
        switch (status) {
            case "CREATED" -> Collections.addAll(actions, EDIT, APPROVE, CANCEL);
            case "APPROVED" -> {
                if (request.driverId == null) {
                    actions.add(ASSIGN);
                } else {
                    Collections.addAll(actions, UNASSIGN, START);
                }
                actions.add(CANCEL);
            }
            case "IN_TRANSIT" -> {
                if (request.driverId != null) {
                    actions.add(DELIVER);
                }
            }
            default -> { }
        }
        actions.add(ARCHIVE);
        return actions;
    }
}
