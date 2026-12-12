package com.krushna.music;

import android.content.Context;

import java.util.Locale;

public final class Ui {

    private Ui() {
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static String time(long ms) {
        if (ms < 0) ms = 0;
        long totalSeconds = ms / 1000L;
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        if (hours > 0) {
            return String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format(Locale.US, "%d:%02d", minutes, seconds);
    }

    public static String totalTime(long ms) {
        long minutes = ms / 60000L;
        if (minutes < 60) return minutes + " min";
        return (minutes / 60) + " hr " + (minutes % 60) + " min";
    }

    public static String sleepRemaining(long ms) {
        long seconds = Math.max(1, ms / 1000L);
        long m = seconds / 60L;
        long s = seconds % 60L;
        if (m == 0) return s + "s";
        return m + ":" + String.format(Locale.US, "%02d", s);
    }
}
