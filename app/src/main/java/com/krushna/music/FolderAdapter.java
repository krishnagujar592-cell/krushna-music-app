package com.krushna.music;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class FolderAdapter extends RecyclerView.Adapter<FolderAdapter.VH> {

    public interface Callback {
        void onFolderClick(Folder folder);
    }

    private final List<Folder> folders = new ArrayList<>();
    private final Callback callback;

    public FolderAdapter(Callback callback) {
        this.callback = callback;
    }

    public void setFolders(List<Folder> list) {
        folders.clear();
        if (list != null) folders.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_folder, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Folder folder = folders.get(position);
        holder.name.setText(folder.name);
        holder.count.setText(holder.itemView.getContext().getString(
                R.string.songs_count, folder.count()));
        holder.itemView.setOnClickListener(v -> callback.onFolderClick(folder));
    }

    @Override
    public int getItemCount() {
        return folders.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView count;

        VH(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.folderName);
            count = itemView.findViewById(R.id.folderCount);
        }
    }
}
