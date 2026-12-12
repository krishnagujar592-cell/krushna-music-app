package com.krushna.music;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The songs that are packed inside the APK (assets/free_music).
 * They are legal, free recordings: old 78 rpm records and Creative Commons music.
 * Nothing here needs the internet or the phone's music library.
 */
public final class FreeMusicRepository {

    /** Bundled ids start high so they can never clash with MediaStore ids. */
    public static final long ID_BASE = 900000L;

    private static final String DIR = "free_music/";

    private static List<Song> cache;
    private static boolean loaded;

    private FreeMusicRepository() {
    }

    public static synchronized void invalidate() {
        cache = null;
        loaded = false;
    }

    public static synchronized List<Song> getSongs(Context context) {
        if (loaded) return cache == null ? Collections.<Song>emptyList() : cache;
        loaded = true;

        List<Song> out = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(read(context, DIR + "index.json"));
            Map<String, Integer> albums = new HashMap<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.optJSONObject(i);
                if (o == null) continue;

                String file = o.optString("file", "");
                if (file.isEmpty()) continue;

                String album = o.optString("album", "Free songs");
                Integer albumIndex = albums.get(album);
                if (albumIndex == null) {
                    albumIndex = albums.size();
                    albums.put(album, albumIndex);
                }

                String cover = o.optString("cover", "");
                String language = o.optString("language", "Free");

                out.add(new Song(
                        ID_BASE + i,
                        -(100L + albumIndex),
                        o.optLong("duration", 0L),
                        o.optString("title", file),
                        o.optString("artist", "Unknown artist"),
                        album,
                        "",
                        "Free songs",
                        "Included \u00b7 " + language,
                        DIR + file,
                        cover.isEmpty() ? null : DIR + cover));
            }
        } catch (Exception ignored) {
            // A missing or broken index simply means no free songs.
        }

        cache = out;
        return cache;
    }

    public static Song find(Context context, long id) {
        for (Song s : getSongs(context)) {
            if (s.id == id) return s;
        }
        return null;
    }

    private static String read(Context context, String name) throws Exception {
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                context.getAssets().open(name), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) builder.append(line);
        }
        return builder.toString();
    }
}
