package com.krushna.music;

import android.content.Context;
import android.database.Cursor;
import android.provider.MediaStore;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reads the phone's audio library through MediaStore and keeps it in memory.
 */
public final class MusicRepository {

    private static List<Song> cache;

    private MusicRepository() {
    }

    public static synchronized void invalidate() {
        cache = null;
    }

    public static synchronized List<Song> getSongs(Context context) {
        if (cache != null) return cache;

        List<Song> songs = new ArrayList<>();
        String[] projection = {
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATA
        };
        String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0 AND "
                + MediaStore.Audio.Media.DURATION + " > 15000";
        String sort = MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC";

        try (Cursor c = context.getContentResolver().query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, projection, selection, null, sort)) {
            if (c != null) {
                int iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                int iAlbumId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID);
                int iTitle = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                int iArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
                int iAlbum = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM);
                int iDuration = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);
                int iData = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA);

                while (c.moveToNext()) {
                    long id = c.getLong(iId);
                    long albumId = c.getLong(iAlbumId);
                    String title = c.getString(iTitle);
                    String artist = c.getString(iArtist);
                    String album = c.getString(iAlbum);
                    long duration = c.getLong(iDuration);
                    String data = c.getString(iData);

                    String folderPath = "";
                    String folderName = "Unknown";
                    try {
                        if (data != null) {
                            File file = new File(data);
                            File parent = file.getParentFile();
                            if (parent != null) {
                                folderPath = parent.getAbsolutePath();
                                String n = parent.getName();
                                folderName = (n == null || n.isEmpty()) ? "Storage" : n;
                            }
                        }
                    } catch (Exception ignored) {
                    }

                    if (title == null || title.trim().isEmpty()) {
                        title = data != null ? new File(data).getName() : "Untitled";
                    }
                    if (artist == null || artist.trim().isEmpty()
                            || "<unknown>".equalsIgnoreCase(artist)) {
                        artist = "Unknown artist";
                    }
                    if (album == null || album.trim().isEmpty()
                            || "<unknown>".equalsIgnoreCase(album)) {
                        album = "Unknown album";
                    }

                    songs.add(new Song(id, albumId, duration, title, artist, album,
                            data == null ? "" : data, folderPath, folderName));
                }
            }
        } catch (Exception ignored) {
        }

        cache = songs;
        return cache;
    }

    public static List<Song> search(Context context, String query) {
        List<Song> all = getSongs(context);
        if (query == null) return all;
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return all;

        List<Song> out = new ArrayList<>();
        for (Song s : all) {
            if (s.title.toLowerCase(Locale.ROOT).contains(q)
                    || s.artist.toLowerCase(Locale.ROOT).contains(q)
                    || s.album.toLowerCase(Locale.ROOT).contains(q)
                    || s.folderName.toLowerCase(Locale.ROOT).contains(q)) {
                out.add(s);
            }
        }
        return out;
    }

    public static List<Song> byFolder(Context context, String folderPath) {
        List<Song> out = new ArrayList<>();
        for (Song s : getSongs(context)) {
            if (s.folderPath.equals(folderPath)) out.add(s);
        }
        return out;
    }

    public static List<Folder> folders(Context context) {
        Map<String, Folder> map = new LinkedHashMap<>();
        for (Song s : getSongs(context)) {
            Folder f = map.get(s.folderPath);
            if (f == null) {
                f = new Folder(s.folderName, s.folderPath);
                map.put(s.folderPath, f);
            }
            f.songs.add(s);
        }
        List<Folder> out = new ArrayList<>(map.values());
        Collections.sort(out, (a, b) -> a.name.compareToIgnoreCase(b.name));
        return out;
    }

    public static Song find(Context context, long id) {
        for (Song s : getSongs(context)) {
            if (s.id == id) return s;
        }
        return FreeMusicRepository.find(context, id);
    }

    /** Songs for a list of ids, keeping the order of the ids. */
    public static List<Song> byIds(Context context, List<Long> ids) {
        Map<Long, Song> map = new LinkedHashMap<>();
        for (Song s : getSongs(context)) map.put(s.id, s);
        for (Song s : FreeMusicRepository.getSongs(context)) map.put(s.id, s);
        List<Song> out = new ArrayList<>();
        for (Long id : ids) {
            if (id == null) continue;
            Song s = map.get(id);
            if (s != null) out.add(s);
        }
        return out;
    }

    public static List<Song> favorites(Context context) {
        Set<Long> ids = new HashSet<>(Prefs.favorites(context));
        List<Song> out = new ArrayList<>();
        for (Song s : getSongs(context)) {
            if (ids.contains(s.id)) out.add(s);
        }
        for (Song s : FreeMusicRepository.getSongs(context)) {
            if (ids.contains(s.id)) out.add(s);
        }
        return out;
    }
}
