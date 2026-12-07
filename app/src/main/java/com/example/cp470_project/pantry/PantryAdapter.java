package com.example.cp470_project.pantry;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.example.cp470_project.R;
import com.example.cp470_project.logic.Ingredients;
import com.example.cp470_project.model.PantryItem;

import java.util.ArrayList;
import java.util.List;

/** Fills the pantry ListView: one row per ingredient, each with a Remove button. */
class PantryAdapter extends BaseAdapter {

    interface Listener {
        void onRemove(PantryItem item);
    }

    private final List<PantryItem> items = new ArrayList<>();
    private final Listener listener;

    PantryAdapter(Listener listener) {
        this.listener = listener;
    }

    void submit(List<PantryItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public PantryItem getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).getId();
    }

    @Override
    public boolean hasStableIds() {
        return true;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_pantry, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }
        PantryItem item = getItem(position);
        holder.name.setText(Ingredients.display(item.getName()));
        holder.remove.setOnClickListener(v -> listener.onRemove(item));
        return convertView;
    }

    /** Remembers a row's views so ListView can reuse rows without calling findViewById again. */
    private static class ViewHolder {
        final TextView name;
        final View remove;

        ViewHolder(View itemView) {
            name = itemView.findViewById(R.id.pantry_item_name);
            remove = itemView.findViewById(R.id.pantry_item_remove);
        }
    }
}
