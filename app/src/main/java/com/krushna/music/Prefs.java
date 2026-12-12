package com.krushna.music;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Small saved state: favourites, playlists and player settings.
 */
public final class Prefs {

    private static final String FILE = "km_prefs";

    private static final String KEY_FAVS = "favorites";
    private static final String KEY_PLAYLISTS = "playlists";
    private static final String KEY_SHUFFLE = "shuffle";
    private static final String KEY_REPEAT = "repeat";
    private static final String KEY_EQ_ON = "eq_on";
    private static final String KEY_EQ_LEVELS = "eq_levels";
    private static final String KEY_EQ_PRESET = "eq_preset";

    private Prefs() {
    }

    private static SharedPreferences sp(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    // ---------------------------------------------------------------- favourites

    public static Set<Long> favorites(Context context) {
        Set<Long> out = new HashSet<>();
        for (String s : sp(context).getStringSet(KEY_FAVS, new HashSet<>())) {
            try {
                out.add(Long.parseLong(s));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }

    public static boolean isFavorite(Context context, long songId) {
        return favorites(context).contains(songId);
    }

    /** Returns the new favourite state. */
    public static boolean toggleFavorite(Context context, long songId) {
        Set<Long> set = favorites(context);
        boolean now;
        if (set.contains(songId)) {
            set.remove(songId);
            now = false;
        } else {
            set.add(songId);
            now = true;
        }
        Set<String> raw = new HashSet<>();
        for (Long id : set) raw.add(String.valueOf(id));
        sp(context).edit().putStringSet(KEY_FAVS, raw).apply();
        return now;
    }

    // ---------------------------------------------------------------- playlists

    public static class Playlist {
        public String name;
        public final List<Long> ids = new ArrayList<>();

        public Playlist(String name) {
            this.name = name;
        }
    }

    public static List<Playlist> playlists(Context context) {
        List<Playlist> out = new ArrayList<>();
        String raw = sp(context).getString(KEY_PLAYLISTS, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Playlist p = new Playlist(o.optString("name", "Playlist"));
                JSONArray ids = o.optJSONArray("ids");
                if (ids != null) {
                    for (int j = 0; j < ids.length(); j++) p.ids.add(ids.optLong(j));
                }
                out.add(p);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static void savePlaylists(Context context, List<Playlist> playlists) {
        JSONArray arr = new JSONArray();
        try {
            for (Playlist p : playlists) {
                JSONObject o = new JSONObject();
                o.put("name", p.name);
                JSONArray ids = new JSONArray();
                for (Long id : p.ids) ids.put(id);
                o.put("ids", ids);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        sp(context).edit().putString(KEY_PLAYLISTS, arr.toString()).apply();
    }

    public static Playlist playlist(Context context, String name) {
        for (Playlist p : playlists(context)) {
            if (p.name.equals(name)) return p;
        }
        return null;
    }

    public static boolean createPlaylist(Context context, String name) {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty()) return false;
        List<Playlist> list = playlists(context);
        for (Playlist p : list) {
            if (p.name.equalsIgnoreCase(clean)) return false;
        }
        list.add(new Playlist(clean));
        savePlaylists(context, list);
        return true;
    }

    public static boolean addToPlaylist(Context context, String name, long songId) {
        List<Playlist> list = playlists(context);
        for (Playlist p : list) {
            if (p.name.equals(name)) {
                if (p.ids.contains(songId)) return false;
                p.ids.add(songId);
                savePlaylists(context, list);
                return true;
            }
        }
        return false;
    }

    public static void removeFromPlaylist(Context context, String name, long songId) {
        List<Playlist> list = playlists(context);
        for (Playlist p : list) {
            if (p.name.equals(name)) {
                p.ids.remove(songId);
                savePlaylists(context, list);
                return;
            }
        }
    }

    public static boolean renamePlaylist(Context context, String oldName, String newName) {
        String clean = newName == null ? "" : newName.trim();
        if (clean.isEmpty()) return false;
        List<Playlist> list = playlists(context);
        for (Playlist p : list) {
            if (!p.name.equals(oldName) && p.name.equalsIgnoreCase(clean)) return false;
        }
        for (Playlist p : list) {
            if (p.name.equals(oldName)) {
                p.name = clean;
                savePlaylists(context, list);
                return true;
            }
        }
        return false;
    }

    public static void deletePlaylist(Context context, String name) {
        List<Playlist> list = playlists(context);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).name.equals(name)) {
                list.remove(i);
                savePlaylists(context, list);
                return;
            }
        }
    }

    // ---------------------------------------------------------------- playback

    public static boolean isShuffle(Context context) {
        return sp(context).getBoolean(KEY_SHUFFLE, false);
    }

    public static void setShuffle(Context context, boolean value) {
        sp(context).edit().putBoolean(KEY_SHUFFLE, value).apply();
    }

    public static int repeatMode(Context context) {
        return sp(context).getInt(KEY_REPEAT, 0);
    }

    public static void setRepeatMode(Context context, int mode) {
        sp(context).edit().putInt(KEY_REPEAT, mode).apply();
    }

    // ---------------------------------------------------------------- equalizer

    public static boolean isEqEnabled(Context context) {
        return sp(context).getBoolean(KEY_EQ_ON, false);
    }

    public static void setEqEnabled(Context context, boolean value) {
        sp(context).edit().putBoolean(KEY_EQ_ON, value).apply();
    }

    public static String eqLevels(Context context) {
        return sp(context).getString(KEY_EQ_LEVELS, "");
    }

    public static void setEqLevels(Context context, String levels) {
        sp(context).edit().putString(KEY_EQ_LEVELS, levels).apply();
    }

    public static int eqPreset(Context context) {
        return sp(context).getInt(KEY_EQ_PRESET, -1);
    }

    public static void setEqPreset(Context context, int preset) {
        sp(context).edit().putInt(KEY_EQ_PRESET, preset).apply();
    }
}
