package com.krushna.music;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class PlaylistsAdapter extends RecyclerView.Adapter<PlaylistsAdapter.VH> {

    public static class Row {
        public final String name;
        public final int songCount;
        public final boolean favorites;

        public Row(String name, int songCount, boolean favorites) {
            this.name = name;
            this.songCount = songCount;
            this.favorites = favorites;
        }
    }

    public interface Callback {
        void onRowClick(Row row);
    }

    private final List<Row> rows = new ArrayList<>();
    private final Callback callback;

    public PlaylistsAdapter(Callback callback) {
        this.callback = callback;
    }

    public void setRows(List<Row> list) {
        rows.clear();
        if (list != null) rows.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_playlist, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Row row = rows.get(position);
        holder.name.setText(row.favorites
                ? holder.itemView.getContext().getString(R.string.favorites)
                : row.name);
        holder.sub.setText(holder.itemView.getContext().getString(
                R.string.songs_count, row.songCount));

        if (row.favorites) {
            holder.icon.setImageResource(R.drawable.ic_heart);
            holder.icon.setBackgroundResource(R.drawable.km_playlist_icon);
            holder.icon.setImageTintList(ContextCompat.getColorStateList(
                    holder.itemView.getContext(), R.color.km_accent2));
        } else {
            holder.icon.setImageResource(R.drawable.ic_playlist);
            holder.icon.setBackgroundResource(R.drawable.km_playlist_icon);
            holder.icon.setImageTintList(ContextCompat.getColorStateList(
                    holder.itemView.getContext(), R.color.km_accent));
        }

        holder.itemView.setOnClickListener(v -> callback.onRowClick(row));
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView name;
        final TextView sub;

        VH(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.playlistIcon);
            name = itemView.findViewById(R.id.playlistName);
            sub = itemView.findViewById(R.id.playlistSub);
        }
    }
}
