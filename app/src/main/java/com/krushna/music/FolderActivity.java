package com.krushna.music;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.session.MediaController;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class FolderActivity extends AppCompatActivity implements PlayerHolder.Listener {

    public static final String EXTRA_PATH = "folder_path";

    private SongAdapter adapter;
    private final List<Song> songs = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_folder);

        String path = getIntent().getStringExtra(EXTRA_PATH);
        if (path == null) path = "";

        songs.addAll(MusicRepository.byFolder(this, path));
        String name = songs.isEmpty() ? new java.io.File(path).getName() : songs.get(0).folderName;

        TextView title = findViewById(R.id.title);
        TextView subtitle = findViewById(R.id.subtitle);
        title.setText(name);

        long totalMs = 0;
        for (Song s : songs) totalMs += s.duration;
        subtitle.setText(getString(R.string.songs_count, songs.size())
                + " · " + Ui.totalTime(totalMs));

        RecyclerView list = findViewById(R.id.songList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SongAdapter(new SongAdapter.Callback() {
            @Override
            public void onSongClick(int position) {
                if (position < 0 || position >= songs.size()) return;
                PlayerHolder.playSongs(FolderActivity.this, songs, position);
            }

            @Override
            public void onMoreClicked(View anchor, int position) {
                if (position < 0 || position >= songs.size()) return;
                SongMenu.show(FolderActivity.this, anchor, songs.get(position), null,
                        FolderActivity.this::refresh);
            }
        }, 52);
        list.setAdapter(adapter);
        adapter.setSongs(songs);

        findViewById(R.id.backButton).setOnClickListener(v -> finish());

        findViewById(R.id.playAll).setOnClickListener(v -> {
            if (songs.isEmpty()) return;
            PlayerHolder.playSongs(this, songs, 0);
        });

        findViewById(R.id.shuffleAll).setOnClickListener(v -> {
            if (songs.isEmpty()) return;
            List<Song> shuffled = new ArrayList<>(songs);
            Collections.shuffle(shuffled);
            PlayerHolder.playSongs(this, shuffled, 0, true);
        });
    }

    private void refresh() {
        adapter.setSongs(songs);
        adapter.setCurrentMediaId(currentMediaId());
    }

    @Nullable
    private String currentMediaId() {
        MediaController controller = PlayerHolder.get();
        if (controller == null) return null;
        MediaItem item = controller.getCurrentMediaItem();
        return item == null ? null : item.mediaId;
    }

    @Override
    protected void onStart() {
        super.onStart();
        PlayerHolder.addListener(this);
    }

    @Override
    protected void onStop() {
        super.onStop();
        PlayerHolder.removeListener(this);
    }

    @Override
    public void onPlaybackChanged(@Nullable MediaController controller) {
        if (adapter != null) adapter.setCurrentMediaId(currentMediaId());
    }
}
