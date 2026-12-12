package com.krushna.music;

import java.util.ArrayList;
import java.util.List;

/**
 * A folder on the phone that contains music.
 */
public class Folder {

    public final String name;
    public final String path;
    public final List<Song> songs = new ArrayList<>();

    public Folder(String name, String path) {
        this.name = name;
        this.path = path;
    }

    public int count() {
        return songs.size();
    }

    public long totalDuration() {
        long total = 0;
        for (Song s : songs) total += s.duration;
        return total;
    }
}
