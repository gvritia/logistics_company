package com.lcorp.android.ui;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.lcorp.android.R;

import java.util.function.Consumer;
import java.util.function.Supplier;

import retrofit2.Call;

abstract class ReportActivity extends ProtectedActivity {
    private LinearLayout content;
    private Runnable reload;

    protected <T> void showReport(int title, Supplier<Call<T>> loader, Consumer<T> render) {
        if (!showSection(R.layout.activity_report, title)) {
            return;
        }
        content = findViewById(R.id.report_content);
        TextView status = findViewById(R.id.report_status);
        View reload = findViewById(R.id.report_reload);
        this.reload = () -> {
            reload.setEnabled(false);
            status.setText(R.string.loading);
            status.setVisibility(View.VISIBLE);
            fetch(loader.get(), data -> {
                content.removeAllViews();
                render.accept(data);
                reload.setEnabled(true);
                status.setVisibility(View.GONE);
            }, code -> {
                status.setText(errorMessage(code));
                reload.setEnabled(true);
            });
        };
        reload.setOnClickListener(view -> reloadReport());
        reloadReport();
    }

    protected void reloadReport() {
        if (reload != null) {
            reload.run();
        }
    }

    protected View append(int layout) {
        View row = getLayoutInflater().inflate(layout, content, false);
        content.addView(row);
        return row;
    }

    protected void heading(int label) {
        TextView view = (TextView) getLayoutInflater().inflate(R.layout.report_heading, content, false);
        view.setText(label);
        content.addView(view);
    }

    protected void field(int label, CharSequence value) {
        field(getString(label), value);
    }

    protected void field(CharSequence label, CharSequence value) {
        View row = getLayoutInflater().inflate(R.layout.report_field, content, false);
        ((TextView) row.findViewById(R.id.field_label)).setText(label);
        ((TextView) row.findViewById(R.id.field_value)).setText(value);
        content.addView(row);
    }
}
