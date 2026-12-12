package com.krushna.music;

import android.content.ContentUris;
import android.net.Uri;
import android.provider.MediaStore;

/**
 * One audio track: either a file from the phone's media library, or a song that
 * ships inside the app (recorded in assets/free_music).
 */
public class Song {

    public final long id;
    public final long albumId;
    public final long duration;
    public final String title;
    public final String artist;
    public final String album;
    public final String path;
    public final String folderPath;
    public final String folderName;

    /** Path inside the APK assets, or null for a song on the phone. */
    public final String assetPath;
    /** Cover image inside the APK assets, or null. */
    public final String coverAsset;

    public Song(long id, long albumId, long duration, String title, String artist,
                String album, String path, String folderPath, String folderName) {
        this(id, albumId, duration, title, artist, album, path, folderPath, folderName,
                null, null);
    }

    public Song(long id, long albumId, long duration, String title, String artist,
                String album, String path, String folderPath, String folderName,
                String assetPath, String coverAsset) {
        this.id = id;
        this.albumId = albumId;
        this.duration = duration;
        this.title = title;
        this.artist = artist;
        this.album = album;
        this.path = path;
        this.folderPath = folderPath;
        this.folderName = folderName;
        this.assetPath = assetPath;
        this.coverAsset = coverAsset;
    }

    /** True when the audio file is bundled with the app instead of on the phone. */
    public boolean isBundled() {
        return assetPath != null && !assetPath.isEmpty();
    }

    public Uri uri() {
        if (isBundled()) return Uri.parse("asset:///" + assetPath);
        return ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
    }

    public Uri artworkUri() {
        if (isBundled()) {
            return coverAsset == null || coverAsset.isEmpty()
                    ? null : Uri.parse("asset:///" + coverAsset);
        }
        return ContentUris.withAppendedId(
                Uri.parse("content://media/external/audio/albumart"), albumId);
    }

    public String subtitle() {
        String a = artist == null || artist.trim().isEmpty() ? "Unknown artist" : artist;
        return a;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Song && ((Song) o).id == id;
    }

    @Override
    public int hashCode() {
        return (int) (id ^ (id >>> 32));
    }
}
