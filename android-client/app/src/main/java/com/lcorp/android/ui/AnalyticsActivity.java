package com.lcorp.android.ui;

import android.os.Bundle;

import com.lcorp.android.R;
import com.lcorp.android.model.TransportationAnalytics;
import com.lcorp.android.util.RequestText;

public final class AnalyticsActivity extends ReportActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        showReport(R.string.analytics, () -> api().analytics(), this::render);
    }

    private void render(TransportationAnalytics summary) {
        heading(R.string.analytics_overview);
        field(R.string.total_requests, RequestText.count(summary.total));
        field(R.string.active_requests, RequestText.count(summary.active));
        field(R.string.archived_requests, RequestText.count(summary.archived));

        heading(R.string.analytics_active);
        field(R.string.only_fragile, RequestText.count(summary.fragile));
        field(R.string.only_non_fragile, RequestText.count(summary.nonFragile));
        field(R.string.average_weight, RequestText.weight(this, summary.averageWeightKg));

        heading(R.string.by_client);
        if (summary.byClient == null || summary.byClient.isEmpty()) {
            field(R.string.active_requests, getString(R.string.no_analytics_rows));
        } else {
            for (TransportationAnalytics.ClientCount client : summary.byClient) {
                field(client.clientName, RequestText.count(client.count));
            }
        }

        heading(R.string.by_status);
        if (summary.byStatus != null) {
            for (TransportationAnalytics.StatusCount status : summary.byStatus) {
                field(RequestText.statusLabel(status.status), RequestText.count(status.count));
            }
        }

        heading(R.string.by_weight_category);
        if (summary.byWeightCategory != null) {
            for (TransportationAnalytics.WeightCount weight : summary.byWeightCategory) {
                field(RequestText.weightCategoryLabel(weight.category), RequestText.count(weight.count));
            }
        }
    }
}
