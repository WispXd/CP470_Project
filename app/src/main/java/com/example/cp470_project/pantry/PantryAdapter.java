package com.example.cp470_project.pantry;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cp470_project.R;
import com.example.cp470_project.logic.Ingredients;
import com.example.cp470_project.model.PantryItem;

import java.util.ArrayList;
import java.util.List;

class PantryAdapter extends RecyclerView.Adapter<PantryAdapter.ViewHolder> {

    interface Listener {
        void onRemove(PantryItem item);
    }

    private final List<PantryItem> items = new ArrayList<>();
    private final Listener listener;

    PantryAdapter(Listener listener) {
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    void submit(List<PantryItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_pantry, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PantryItem item = items.get(position);
        holder.name.setText(Ingredients.display(item.getName()));
        holder.remove.setOnClickListener(v -> listener.onRemove(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final View remove;

        ViewHolder(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.pantry_item_name);
            remove = itemView.findViewById(R.id.pantry_item_remove);
        }
    }
}
