package com.krushna.music;

import android.content.Context;
import android.media.audiofx.Equalizer;
import android.util.Log;

/**
 * Wraps the system equalizer and keeps it attached to ExoPlayer's audio session.
 */
public final class EqController {

    private static final String TAG = "EqController";

    private static Equalizer equalizer;
    private static int sessionId = -1;

    private EqController() {
    }

    public static synchronized void ensure(Context context, int audioSessionId) {
        if (audioSessionId <= 0) return;
        if (equalizer != null) {
            if (sessionId == audioSessionId) {
                applySaved(context);
                return;
            }
            release();
        }
        try {
            equalizer = new Equalizer(0, audioSessionId);
            sessionId = audioSessionId;
            equalizer.setEnabled(Prefs.isEqEnabled(context));
            applySaved(context);
        } catch (Exception e) {
            Log.w(TAG, "Equalizer unavailable: " + e.getMessage());
            equalizer = null;
            sessionId = -1;
        }
    }

    public static synchronized boolean available() {
        return equalizer != null;
    }

    public static synchronized Equalizer get() {
        return equalizer;
    }

    private static void applySaved(Context context) {
        if (equalizer == null) return;

        int preset = Prefs.eqPreset(context);
        if (preset >= 0) {
            try {
                if (preset < equalizer.getNumberOfPresets()) {
                    equalizer.usePreset((short) preset);
                    return;
                }
            } catch (Exception ignored) {
            }
        }

        String saved = Prefs.eqLevels(context);
        if (saved == null || saved.isEmpty()) return;
        String[] parts = saved.split(",");
        short bands = equalizer.getNumberOfBands();
        short[] range = equalizer.getBandLevelRange();
        try {
            for (int i = 0; i < parts.length && i < bands; i++) {
                float db = Float.parseFloat(parts[i].trim());
                short level = (short) Math.max(range[0], Math.min(range[1], Math.round(db * 100f)));
                equalizer.setBandLevel((short) i, level);
            }
        } catch (Exception ignored) {
        }
    }

    public static synchronized void setEnabled(Context context, boolean enabled) {
        Prefs.setEqEnabled(context, enabled);
        if (equalizer != null) {
            try {
                equalizer.setEnabled(enabled);
            } catch (Exception ignored) {
            }
        }
    }

    public static synchronized void usePreset(Context context, int preset) {
        if (equalizer == null) return;
        try {
            equalizer.usePreset((short) preset);
            Prefs.setEqPreset(context, preset);
            saveCurrentLevels(context);
        } catch (Exception ignored) {
        }
    }

    public static synchronized void setBandLevel(Context context, int band, float db) {
        if (equalizer == null) return;
        try {
            short[] range = equalizer.getBandLevelRange();
            short level = (short) Math.max(range[0], Math.min(range[1], Math.round(db * 100f)));
            equalizer.setBandLevel((short) band, level);
            Prefs.setEqPreset(context, -1);
            saveCurrentLevels(context);
        } catch (Exception ignored) {
        }
    }

    public static synchronized void saveCurrentLevels(Context context) {
        if (equalizer == null) return;
        try {
            StringBuilder sb = new StringBuilder();
            short bands = equalizer.getNumberOfBands();
            for (short i = 0; i < bands; i++) {
                if (i > 0) sb.append(',');
                sb.append(equalizer.getBandLevel(i) / 100f);
            }
            Prefs.setEqLevels(context, sb.toString());
        } catch (Exception ignored) {
        }
    }

    public static synchronized void reset(Context context) {
        if (equalizer == null) return;
        try {
            for (short i = 0; i < equalizer.getNumberOfBands(); i++) {
                equalizer.setBandLevel(i, (short) 0);
            }
            Prefs.setEqPreset(context, -1);
            Prefs.setEqLevels(context, "");
        } catch (Exception ignored) {
        }
    }

    public static synchronized void release() {
        if (equalizer != null) {
            try {
                equalizer.setEnabled(false);
                equalizer.release();
            } catch (Exception ignored) {
            }
        }
        equalizer = null;
        sessionId = -1;
    }
}
