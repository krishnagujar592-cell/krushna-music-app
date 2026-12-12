package com.krushna.music;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class SongAdapter extends RecyclerView.Adapter<SongAdapter.VH> {

    public interface Callback {
        void onSongClick(int position);

        void onMoreClicked(View anchor, int position);
    }

    private final List<Song> songs = new ArrayList<>();
    private final Callback callback;
    private final int artworkSizeDp;

    @Nullable
    private String currentMediaId;

    public SongAdapter(Callback callback, int artworkSizeDp) {
        this.callback = callback;
        this.artworkSizeDp = artworkSizeDp;
    }

    public void setSongs(List<Song> list) {
        songs.clear();
        if (list != null) songs.addAll(list);
        notifyDataSetChanged();
    }

    public void setCurrentMediaId(@Nullable String mediaId) {
        if (mediaId == null ? currentMediaId == null : mediaId.equals(currentMediaId)) return;
        String old = currentMediaId;
        currentMediaId = mediaId;
        int oldIndex = indexOf(old);
        int newIndex = indexOf(mediaId);
        if (oldIndex >= 0) notifyItemChanged(oldIndex);
        if (newIndex >= 0) notifyItemChanged(newIndex);
    }

    private int indexOf(@Nullable String mediaId) {
        if (mediaId == null) return -1;
        for (int i = 0; i < songs.size(); i++) {
            if (String.valueOf(songs.get(i).id).equals(mediaId)) return i;
        }
        return -1;
    }

    public Song get(int position) {
        return songs.get(position);
    }

    public List<Song> songs() {
        return songs;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_song, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Song song = songs.get(position);
        boolean playing = currentMediaId != null
                && String.valueOf(song.id).equals(currentMediaId);

        holder.title.setText(song.title);
        String sub = song.artist;
        if (sub == null || sub.trim().isEmpty()) sub = "Unknown artist";
        holder.subtitle.setText(sub);
        holder.duration.setText(Ui.time(song.duration));

        holder.title.setTextColor(holder.itemView.getContext().getColor(
                playing ? R.color.km_accent : R.color.km_text));
        holder.playingDot.setVisibility(playing ? View.VISIBLE : View.GONE);

        ArtworkLoader.load(holder.itemView.getContext(), song,
                Ui.dp(holder.itemView.getContext(), artworkSizeDp), holder.art);

        holder.itemView.setOnClickListener(v -> callback.onSongClick(holder.getBindingAdapterPosition()));
        holder.more.setOnClickListener(v -> callback.onMoreClicked(v, holder.getBindingAdapterPosition()));
    }

    @Override
    public int getItemCount() {
        return songs.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView art;
        final ImageView more;
        final TextView title;
        final TextView subtitle;
        final TextView duration;
        final View playingDot;

        VH(@NonNull View itemView) {
            super(itemView);
            art = itemView.findViewById(R.id.songArt);
            more = itemView.findViewById(R.id.songMore);
            title = itemView.findViewById(R.id.songTitle);
            subtitle = itemView.findViewById(R.id.songSubtitle);
            duration = itemView.findViewById(R.id.songDuration);
            playingDot = itemView.findViewById(R.id.playingDot);
        }
    }
}
