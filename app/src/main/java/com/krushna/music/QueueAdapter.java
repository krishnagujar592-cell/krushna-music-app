package com.krushna.music;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.media3.common.MediaItem;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** The up-next list shown in the now playing queue sheet. */
public class QueueAdapter extends RecyclerView.Adapter<QueueAdapter.VH> {

    public interface Callback {
        void onItemClick(int position);
    }

    private final List<MediaItem> items = new ArrayList<>();
    private final Callback callback;
    private int currentIndex = -1;

    public QueueAdapter(Callback callback) {
        this.callback = callback;
    }

    public void setQueue(List<MediaItem> queue, int current) {
        items.clear();
        if (queue != null) items.addAll(queue);
        currentIndex = current;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_song, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        MediaItem item = items.get(position);
        String title = item.mediaMetadata.title == null ? "" : item.mediaMetadata.title.toString();
        String artist = item.mediaMetadata.artist == null ? "" : item.mediaMetadata.artist.toString();

        holder.title.setText(title);
        holder.subtitle.setText(artist);
        holder.duration.setText(String.valueOf(position + 1));
        holder.more.setVisibility(View.GONE);
        holder.art.setImageResource(R.drawable.km_cover);
        holder.playingDot.setVisibility(position == currentIndex ? View.VISIBLE : View.GONE);
        holder.title.setTextColor(holder.itemView.getContext().getColor(
                position == currentIndex ? R.color.km_accent : R.color.km_text));

        holder.itemView.setOnClickListener(v -> callback.onItemClick(holder.getBindingAdapterPosition()));
    }

    @Override
    public int getItemCount() {
        return items.size();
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
