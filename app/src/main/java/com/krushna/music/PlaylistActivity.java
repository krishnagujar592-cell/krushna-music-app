package com.krushna.music;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.session.MediaController;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PlaylistActivity extends AppCompatActivity implements PlayerHolder.Listener {

    public static final String EXTRA_NAME = "playlist_name";
    public static final String EXTRA_FAVORITES = "playlist_favorites";

    private SongAdapter adapter;
    private final List<Song> songs = new ArrayList<>();
    private boolean favoritesMode;
    private String playlistName;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_playlist);

        favoritesMode = getIntent().getBooleanExtra(EXTRA_FAVORITES, false);
        playlistName = getIntent().getStringExtra(EXTRA_NAME);

        findViewById(R.id.backButton).setOnClickListener(v -> finish());

        RecyclerView list = findViewById(R.id.songList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SongAdapter(new SongAdapter.Callback() {
            @Override
            public void onSongClick(int position) {
                if (position < 0 || position >= songs.size()) return;
                PlayerHolder.playSongs(PlaylistActivity.this, songs, position);
            }

            @Override
            public void onMoreClicked(View anchor, int position) {
                if (position < 0 || position >= songs.size()) return;
                SongMenu.show(PlaylistActivity.this, anchor, songs.get(position),
                        favoritesMode ? null : playlistName, PlaylistActivity.this::load);
            }
        }, 52);
        list.setAdapter(adapter);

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

        View menuButton = findViewById(R.id.menuButton);
        if (favoritesMode) {
            menuButton.setVisibility(View.GONE);
            findViewById(R.id.hint).setVisibility(View.GONE);
        } else {
            menuButton.setVisibility(View.VISIBLE);
            menuButton.setOnClickListener(this::showPlaylistMenu);
        }

        load();
    }

    private void load() {
        songs.clear();
        if (favoritesMode) {
            songs.addAll(MusicRepository.favorites(this));
        } else if (playlistName != null) {
            Prefs.Playlist playlist = Prefs.playlist(this, playlistName);
            if (playlist != null) {
                songs.addAll(MusicRepository.byIds(this, playlist.ids));
            }
        }

        String title = favoritesMode ? getString(R.string.favorites) : playlistName;
        ((TextView) findViewById(R.id.title)).setText(title == null ? "" : title);

        long totalMs = 0;
        for (Song s : songs) totalMs += s.duration;
        ((TextView) findViewById(R.id.subtitle)).setText(
                getString(R.string.songs_count, songs.size())
                        + " · " + Ui.totalTime(totalMs));

        adapter.setSongs(songs);
        adapter.setCurrentMediaId(currentMediaId());
        findViewById(R.id.emptyState).setVisibility(songs.isEmpty() ? View.VISIBLE : View.GONE);
        findViewById(R.id.playAll).setEnabled(!songs.isEmpty());
    }

    private void showPlaylistMenu(View anchor) {
        if (playlistName == null) return;
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, "Rename playlist");
        menu.getMenu().add(0, 2, 0, "Delete playlist");
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                renamePlaylist();
                return true;
            } else if (item.getItemId() == 2) {
                deletePlaylist();
                return true;
            }
            return false;
        });
        menu.show();
    }

    private void renamePlaylist() {
        EditText input = new EditText(this);
        input.setText(playlistName);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setTextColor(getColor(R.color.km_text));

        FrameLayout wrap = new FrameLayout(this);
        int pad = Ui.dp(this, 20);
        wrap.setPadding(pad, Ui.dp(this, 8), pad, 0);
        wrap.addView(input, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Rename playlist")
                .setView(wrap)
                .setPositiveButton("Save", null)
                .setNegativeButton(R.string.cancel, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String newName = input.getText().toString().trim();
                    if (newName.isEmpty()) return;
                    if (Prefs.renamePlaylist(this, playlistName, newName)) {
                        playlistName = newName;
                        ((TextView) findViewById(R.id.title)).setText(newName);
                        dialog.dismiss();
                    } else {
                        Dialogs.toast(this, "A playlist with that name already exists");
                    }
                }));
        dialog.show();
    }

    private void deletePlaylist() {
        new AlertDialog.Builder(this)
                .setTitle("Delete playlist?")
                .setMessage(playlistName + " will be removed. The songs stay on your phone.")
                .setPositiveButton("Delete", (d, w) -> {
                    Prefs.deletePlaylist(this, playlistName);
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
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
    protected void onResume() {
        super.onResume();
        load();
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
