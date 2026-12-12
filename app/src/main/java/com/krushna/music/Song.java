package com.krushna.music;

import android.content.ContentUris;
import android.net.Uri;
import android.provider.MediaStore;

/**
 * One audio track from the phone's media library.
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

    public Song(long id, long albumId, long duration, String title, String artist,
                String album, String path, String folderPath, String folderName) {
        this.id = id;
        this.albumId = albumId;
        this.duration = duration;
        this.title = title;
        this.artist = artist;
        this.album = album;
        this.path = path;
        this.folderPath = folderPath;
        this.folderName = folderName;
    }

    public Uri uri() {
        return ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
    }

    public Uri artworkUri() {
        return ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId);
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
