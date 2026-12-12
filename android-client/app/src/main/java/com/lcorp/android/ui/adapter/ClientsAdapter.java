package com.lcorp.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.lcorp.android.R;
import com.lcorp.android.model.ClientSummary;

import java.util.Objects;
import java.util.function.Consumer;

public final class ClientsAdapter extends ListAdapter<ClientSummary, ClientsAdapter.Row> {
    private final Consumer<ClientSummary> select;

    public ClientsAdapter(Consumer<ClientSummary> select) {
        super(new DiffUtil.ItemCallback<>() {
            @Override public boolean areItemsTheSame(@NonNull ClientSummary oldItem, @NonNull ClientSummary newItem) {
                return oldItem.id == newItem.id;
            }

            @Override public boolean areContentsTheSame(@NonNull ClientSummary oldItem, @NonNull ClientSummary newItem) {
                return oldItem.version == newItem.version && oldItem.active == newItem.active
                        && Objects.equals(oldItem.fullName, newItem.fullName)
                        && Objects.equals(oldItem.phone, newItem.phone) && Objects.equals(oldItem.email, newItem.email);
            }
        });
        this.select = select;
    }

    @NonNull
    @Override
    public Row onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Row(LayoutInflater.from(parent.getContext()).inflate(R.layout.row_client, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Row row, int position) {
        ClientSummary client = getItem(position);
        row.name.setText(client.fullName);
        row.phone.setText(client.phone);
        row.phone.setVisibility(client.phone == null ? View.GONE : View.VISIBLE);
        row.email.setText(client.email);
        row.email.setVisibility(client.email == null ? View.GONE : View.VISIBLE);
        row.state.setText(client.active ? R.string.client_active : R.string.client_inactive);
        row.itemView.setOnClickListener(view -> select.accept(client));
    }

    static final class Row extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView phone;
        final TextView email;
        final TextView state;

        Row(View view) {
            super(view);
            name = view.findViewById(R.id.client_name);
            phone = view.findViewById(R.id.client_phone);
            email = view.findViewById(R.id.client_email);
            state = view.findViewById(R.id.client_state);
        }
    }
}
