package com.krushna.music;

import android.os.Handler;
import android.os.Looper;

/**
 * Stops playback after a set time, or when the current song ends.
 */
public final class SleepTimer {

    private static final Handler HANDLER = new Handler(Looper.getMainLooper());

    private static long endAt;
    private static boolean endOfSong;

    private static final Runnable TICK = new Runnable() {
        @Override
        public void run() {
            if (endAt > 0 && System.currentTimeMillis() >= endAt) {
                endAt = 0;
                PlayerHolder.pause();
            } else if (endAt > 0) {
                HANDLER.postDelayed(this, 1000);
            }
        }
    };

    private SleepTimer() {
    }

    public static boolean active() {
        return endAt > 0 || endOfSong;
    }

    public static boolean isEndOfSong() {
        return endOfSong;
    }

    public static long remainingMs() {
        return Math.max(0, endAt - System.currentTimeMillis());
    }

    public static void startMinutes(int minutes) {
        cancel();
        endAt = System.currentTimeMillis() + minutes * 60_000L;
        HANDLER.postDelayed(TICK, 1000);
    }

    public static void startEndOfSong() {
        cancel();
        endOfSong = true;
    }

    /** Called by the player when the track changes. Returns true when playback should pause. */
    public static boolean consumeEndOfSong() {
        if (endOfSong) {
            endOfSong = false;
            return true;
        }
        return false;
    }

    public static void cancel() {
        HANDLER.removeCallbacks(TICK);
        endAt = 0;
        endOfSong = false;
    }
}
