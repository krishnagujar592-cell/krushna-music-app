package com.krushna.music;

import android.app.PendingIntent;
import android.content.Intent;

import androidx.annotation.Nullable;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.DefaultMediaNotificationProvider;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;

/**
 * Plays music in the background and owns the lock screen / notification controls.
 */
public class PlayerService extends MediaSessionService {

    private ExoPlayer player;
    private MediaSession session;

    @Override
    public void onCreate() {
        super.onCreate();

        player = new ExoPlayer.Builder(this).build();
        player.setAudioAttributes(new AudioAttributes.Builder()
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .setUsage(C.USAGE_MEDIA)
                        .build(),
                true);
        player.setHandleAudioBecomingNoisy(true);
        player.setWakeMode(C.WAKE_MODE_NETWORK);
        player.setShuffleModeEnabled(Prefs.isShuffle(this));
        player.setRepeatMode(Prefs.repeatMode(this));

        PendingIntent sessionActivity = PendingIntent.getActivity(
                this,
                0,
                new Intent(this, NowPlayingActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        session = new MediaSession.Builder(this, player)
                .setSessionActivity(sessionActivity)
                .build();

        DefaultMediaNotificationProvider provider =
                new DefaultMediaNotificationProvider.Builder(this)
                        .setChannelId("km_playback")
                        .setChannelName(R.string.notification_channel)
                        .setNotificationId(1207)
                        .build();
        provider.setSmallIcon(R.drawable.ic_music);
        setMediaNotificationProvider(provider);

        player.addListener(new Player.Listener() {
            @Override
            public void onAudioSessionIdChanged(int audioSessionId) {
                if (audioSessionId > 0) EqController.ensure(PlayerService.this, audioSessionId);
            }

            @Override
            public void onPlaybackStateChanged(int state) {
                int id = player.getAudioSessionId();
                if (id > 0) EqController.ensure(PlayerService.this, id);
                // Equalizer needs a live audio session; re-check on every state change.
            }

            @Override
            public void onMediaItemTransition(@Nullable MediaItem mediaItem, int reason) {
                if (SleepTimer.consumeEndOfSong()) {
                    player.pause();
                }
            }

            @Override
            public void onShuffleModeEnabledChanged(boolean shuffleModeEnabled) {
                Prefs.setShuffle(PlayerService.this, shuffleModeEnabled);
            }

            @Override
            public void onRepeatModeChanged(int repeatMode) {
                Prefs.setRepeatMode(PlayerService.this, repeatMode);
            }
        });
    }

    @Nullable
    @Override
    public MediaSession onGetSession(MediaSession.ControllerInfo controllerInfo) {
        return session;
    }

    @Override
    public void onTaskRemoved(@Nullable Intent rootIntent) {
        if (player == null || !player.getPlayWhenReady() || player.getMediaItemCount() == 0) {
            stopSelf();
        }
    }

    @Override
    public void onDestroy() {
        if (session != null) {
            session.release();
            session = null;
        }
        EqController.release();
        if (player != null) {
            player.release();
            player = null;
        }
        super.onDestroy();
    }
}
