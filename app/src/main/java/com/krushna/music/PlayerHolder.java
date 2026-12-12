package com.krushna.music;

import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;

/**
 * One shared connection to the playback service, used by all screens.
 */
public final class PlayerHolder {

    public interface Listener {
        void onPlaybackChanged(@Nullable MediaController controller);
    }

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    private static final List<Runnable> PENDING = new ArrayList<>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    @Nullable
    private static MediaController controller;
    private static boolean initialised;
    private static boolean connecting;
    private static Context appContext;

    private PlayerHolder() {
    }

    public static void init(Context context) {
        appContext = context.getApplicationContext();
        if (initialised) return;
        initialised = true;
        connect();
    }

    public static boolean isConnected() {
        return controller != null;
    }

    @Nullable
    public static MediaController get() {
        return controller;
    }

    public static void addListener(Listener listener) {
        if (!LISTENERS.contains(listener)) LISTENERS.add(listener);
        listener.onPlaybackChanged(controller);
    }

    public static void removeListener(Listener listener) {
        LISTENERS.remove(listener);
    }

    private static void notifyListeners() {
        MAIN.post(() -> {
            for (Listener l : LISTENERS) l.onPlaybackChanged(controller);
        });
    }

    private static void connect() {
        if (connecting || appContext == null) return;
        connecting = true;

        SessionToken token = new SessionToken(appContext,
                new ComponentName(appContext, PlayerService.class));

        MediaController.Builder builder = new MediaController.Builder(appContext, token);
        builder.setListener(new MediaController.Listener() {
            @Override
            public void onDisconnected(MediaController c) {
                controller = null;
                connecting = false;
                notifyListeners();
                MAIN.postDelayed(PlayerHolder::connect, 500);
            }
        });

        final com.google.common.util.concurrent.ListenableFuture<MediaController> future =
                builder.buildAsync();
        future.addListener(() -> {
            connecting = false;
            try {
                controller = future.get();
            } catch (ExecutionException | InterruptedException ignored) {
                controller = null;
            }
            if (controller != null) {
                controller.addListener(new Player.Listener() {
                    @Override
                    public void onEvents(Player player, Player.Events events) {
                        notifyListeners();
                    }
                });
                applySavedModes();
                runPending();
            }
            notifyListeners();
        }, ContextCompat.getMainExecutor(appContext));
    }

    private static void applySavedModes() {
        if (controller == null || appContext == null) return;
        controller.setShuffleModeEnabled(Prefs.isShuffle(appContext));
        controller.setRepeatMode(Prefs.repeatMode(appContext));
    }

    public static void rememberModes() {
        if (controller == null || appContext == null) return;
        Prefs.setShuffle(appContext, controller.getShuffleModeEnabled());
        Prefs.setRepeatMode(appContext, controller.getRepeatMode());
    }

    private static void runPending() {
        List<Runnable> copy = new ArrayList<>(PENDING);
        PENDING.clear();
        for (Runnable r : copy) {
            try {
                r.run();
            } catch (Exception ignored) {
            }
        }
    }

    private static void whenReady(Runnable action) {
        if (controller != null) {
            action.run();
        } else {
            MAIN.postDelayed(() -> {
                if (controller != null) {
                    action.run();
                } else {
                    PENDING.add(action);
                }
            }, 250);
        }
    }

    // ------------------------------------------------------------------ playing

    public static void playSongs(Context context, List<Song> songs, int startIndex) {
        playSongs(context, songs, startIndex, false);
    }

    public static void playSongs(final Context context, final List<Song> songs,
                                 final int startIndex, final boolean shuffle) {
        if (songs == null || songs.isEmpty()) return;
        final List<MediaItem> items = new ArrayList<>(songs.size());
        for (Song s : songs) items.add(toMediaItem(s));

        whenReady(() -> {
            controller.setShuffleModeEnabled(shuffle);
            controller.setRepeatMode(Prefs.repeatMode(context));
            controller.setMediaItems(items, Math.max(0, Math.min(startIndex, items.size() - 1)), 0L);
            controller.prepare();
            controller.play();
        });
    }

    public static void playNext(final Song song) {
        whenReady(() -> {
            int index = controller.getCurrentMediaItemIndex() + 1;
            if (index < 0) index = 0;
            controller.addMediaItem(index, toMediaItem(song));
        });
    }

    public static void enqueue(final Song song) {
        whenReady(() -> controller.addMediaItem(toMediaItem(song)));
    }

    public static void enqueueAll(final List<Song> songs) {
        whenReady(() -> {
            List<MediaItem> items = new ArrayList<>();
            for (Song s : songs) items.add(toMediaItem(s));
            controller.addMediaItems(items);
        });
    }

    public static void startService(Context context) {
        // Connecting the controller is enough: Media3 binds / starts the service.
        init(context);
    }

    public static void toggle() {
        if (controller == null) return;
        if (controller.isPlaying()) controller.pause();
        else controller.play();
    }

    public static void pause() {
        if (controller != null) controller.pause();
    }

    public static void play() {
        whenReady(() -> controller.play());
    }

    public static void next() {
        if (controller != null) controller.seekToNextMediaItem();
    }

    public static void previous() {
        if (controller == null) return;
        if (controller.getCurrentPosition() > 4000) {
            controller.seekTo(0);
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem();
        } else {
            controller.seekTo(0);
        }
    }

    public static void seekTo(long positionMs) {
        if (controller != null) controller.seekTo(positionMs);
    }

    public static void setShuffle(boolean on) {
        if (controller != null) controller.setShuffleModeEnabled(on);
        if (appContext != null) Prefs.setShuffle(appContext, on);
    }

    public static void cycleRepeat() {
        if (controller == null) return;
        int next;
        switch (controller.getRepeatMode()) {
            case Player.REPEAT_MODE_OFF:
                next = Player.REPEAT_MODE_ALL;
                break;
            case Player.REPEAT_MODE_ALL:
                next = Player.REPEAT_MODE_ONE;
                break;
            default:
                next = Player.REPEAT_MODE_OFF;
                break;
        }
        controller.setRepeatMode(next);
        if (appContext != null) Prefs.setRepeatMode(appContext, next);
    }

    @Nullable
    public static Song currentSong(Context context) {
        if (controller == null) return null;
        MediaItem item = controller.getCurrentMediaItem();
        if (item == null) return null;
        try {
            return MusicRepository.find(context, Long.parseLong(item.mediaId));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static MediaItem toMediaItem(Song song) {
        MediaMetadata metadata = new MediaMetadata.Builder()
                .setTitle(song.title)
                .setArtist(song.artist)
                .setAlbumTitle(song.album)
                .setArtworkUri(song.artworkUri())
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .build();

        return new MediaItem.Builder()
                .setMediaId(String.valueOf(song.id))
                .setUri(song.uri())
                .setMediaMetadata(metadata)
                .build();
    }
}
