package com.lcorp.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.lcorp.android.R;
import com.lcorp.android.model.TransportationRequest;
import com.lcorp.android.util.RequestText;

import java.util.Objects;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

public final class RequestsAdapter extends ListAdapter<TransportationRequest, RequestsAdapter.Row> {
    private final Consumer<TransportationRequest> openRequest;
    private boolean selecting;
    private Set<String> selectedIds = Collections.emptySet();

    public RequestsAdapter(Consumer<TransportationRequest> openRequest) {
        super(new DiffUtil.ItemCallback<>() {
            @Override
            public boolean areItemsTheSame(@NonNull TransportationRequest oldItem,
                                           @NonNull TransportationRequest newItem) {
                return Objects.equals(oldItem.id, newItem.id);
            }

            @Override
            public boolean areContentsTheSame(@NonNull TransportationRequest oldItem,
                                              @NonNull TransportationRequest newItem) {
                return Objects.equals(oldItem.requestCode, newItem.requestCode)
                        && Objects.equals(oldItem.cargoDescription, newItem.cargoDescription)
                        && Objects.equals(oldItem.clientName, newItem.clientName)
                        && Objects.equals(oldItem.status, newItem.status)
                        && Objects.equals(oldItem.weightKg, newItem.weightKg)
                        && oldItem.archived == newItem.archived;
            }
        });
        this.openRequest = openRequest;
    }

    @NonNull
    @Override
    public Row onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.row_request, parent, false);
        return new Row(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Row row, int position) {
        TransportationRequest item = getItem(position);
        var context = row.itemView.getContext();
        row.code.setText(item.requestCode);
        row.description.setText(item.cargoDescription);
        row.client.setText(item.clientName);
        row.summary.setText(context.getString(R.string.request_row_summary,
                context.getString(RequestText.statusLabel(item.status)), RequestText.weight(context, item.weightKg)));
        row.archived.setVisibility(item.archived ? View.VISIBLE : View.GONE);
        row.selected.setVisibility(selecting ? View.VISIBLE : View.GONE);
        row.selected.setChecked(selectedIds.contains(item.id));
        row.selected.setOnClickListener(view -> openRequest.accept(item));
        row.itemView.setOnClickListener(view -> openRequest.accept(item));
    }

    public void showSelection(boolean active, Set<String> ids) {
        selecting = active;
        selectedIds = new HashSet<>(ids);
        notifyItemRangeChanged(0, getItemCount());
    }

    static final class Row extends RecyclerView.ViewHolder {
        final TextView code;
        final TextView description;
        final TextView client;
        final TextView summary;
        final TextView archived;
        final CheckBox selected;

        Row(View view) {
            super(view);
            code = view.findViewById(R.id.request_code);
            description = view.findViewById(R.id.request_description);
            client = view.findViewById(R.id.request_client);
            summary = view.findViewById(R.id.request_summary);
            archived = view.findViewById(R.id.request_archived);
            selected = view.findViewById(R.id.request_selected);
        }
    }
}
