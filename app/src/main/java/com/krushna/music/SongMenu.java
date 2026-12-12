package com.krushna.music;

import android.app.Activity;
import android.view.View;
import android.widget.PopupMenu;

import androidx.annotation.Nullable;

/** The ⋮ menu for one song. */
public final class SongMenu {

    private SongMenu() {
    }

    public static void show(Activity activity, View anchor, Song song,
                            @Nullable String playlistName, Runnable onChange) {
        boolean favorite = Prefs.isFavorite(activity, song.id);

        PopupMenu menu = new PopupMenu(activity, anchor);
        menu.getMenu().add(0, 1, 0, R.string.play_next);
        menu.getMenu().add(0, 2, 0, R.string.add_to_queue);
        menu.getMenu().add(0, 3, 0, R.string.add_to_playlist);
        menu.getMenu().add(0, 4, 0, favorite ? R.string.unfavorite : R.string.favorite);
        if (playlistName != null) {
            menu.getMenu().add(0, 5, 0, R.string.remove);
        }
        menu.getMenu().add(0, 6, 0, R.string.song_info);

        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    PlayerHolder.playNext(song);
                    Dialogs.toast(activity, "Playing next: " + song.title);
                    return true;
                case 2:
                    PlayerHolder.enqueue(song);
                    Dialogs.toast(activity, "Added to queue");
                    return true;
                case 3:
                    Dialogs.addToPlaylist(activity, song, onChange);
                    return true;
                case 4:
                    boolean nowFavorite = Prefs.toggleFavorite(activity, song.id);
                    Dialogs.toast(activity, nowFavorite
                            ? "Added to favourites" : "Removed from favourites");
                    if (onChange != null) onChange.run();
                    return true;
                case 5:
                    if (playlistName != null) {
                        Prefs.removeFromPlaylist(activity, playlistName, song.id);
                        Dialogs.toast(activity, "Removed from playlist");
                        if (onChange != null) onChange.run();
                    }
                    return true;
                case 6:
                    Dialogs.songInfo(activity, song);
                    return true;
                default:
                    return false;
            }
        });
        menu.show();
    }
}
