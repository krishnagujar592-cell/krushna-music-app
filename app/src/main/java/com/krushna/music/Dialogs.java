package com.krushna.music;

import android.app.Activity;
import android.content.Context;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class Dialogs {

    private Dialogs() {
    }

    public static void addToPlaylist(Activity activity, Song song, Runnable onDone) {
        List<Prefs.Playlist> playlists = Prefs.playlists(activity);
        List<String> names = new ArrayList<>();
        for (Prefs.Playlist p : playlists) names.add(p.name);
        names.add("＋ New playlist…");

        new AlertDialog.Builder(activity)
                .setTitle(R.string.add_to_playlist)
                .setItems(names.toArray(new String[0]), (dialog, which) -> {
                    if (which == names.size() - 1) {
                        promptNewPlaylist(activity, created -> {
                            if (created != null) {
                                Prefs.addToPlaylist(activity, created, song.id);
                                toast(activity, "Added to " + created);
                                if (onDone != null) onDone.run();
                            }
                        });
                    } else {
                        String name = names.get(which);
                        boolean added = Prefs.addToPlaylist(activity, name, song.id);
                        toast(activity, added ? "Added to " + name : "Already in " + name);
                        if (onDone != null) onDone.run();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    public static void promptNewPlaylist(Activity activity, Consumer<String> onCreated) {
        EditText input = new EditText(activity);
        input.setHint(R.string.playlist_name_hint);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setTextColor(activity.getColor(R.color.km_text));
        input.setHintTextColor(activity.getColor(R.color.km_text2));

        FrameLayout wrap = new FrameLayout(activity);
        int pad = Ui.dp(activity, 20);
        wrap.setPadding(pad, Ui.dp(activity, 8), pad, 0);
        wrap.addView(input, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.new_playlist)
                .setView(wrap)
                .setPositiveButton(R.string.create, null)
                .setNegativeButton(R.string.cancel, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        input.setError(activity.getString(R.string.playlist_name_hint));
                        return;
                    }
                    if (!Prefs.createPlaylist(activity, name)) {
                        toast(activity, "A playlist with that name already exists");
                        return;
                    }
                    dialog.dismiss();
                    if (onCreated != null) onCreated.accept(name);
                }));
        dialog.show();
    }

    public static void songInfo(Context context, Song song) {
        String text = "Title: " + song.title + "\n\n"
                + "Artist: " + song.artist + "\n\n"
                + "Album: " + song.album + "\n\n"
                + "Folder: " + song.folderName + "\n\n"
                + "Length: " + Ui.time(song.duration) + "\n\n"
                + "File: " + (song.isBundled()
                        ? "Included with the app"
                        : (song.path.isEmpty() ? "\u2014" : new File(song.path).getName()));
        new AlertDialog.Builder(context)
                .setTitle(R.string.song_info)
                .setMessage(text)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    public static void confirm(Activity activity, int title, int message,
                               Runnable onConfirm) {
        new AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(R.string.remove, (d, w) -> {
                    if (onConfirm != null) onConfirm.run();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    public static void freeMusicCredits(Context context) {
        String text = "These songs are packed inside the app, so they play without internet.\n\n"
                + "\u2022 Marathi abhangs \u2014 Pasayadaan (SUVRATSUT, CC BY-ND 3.0)\n"
                + "\u2022 Gunj Pritiche \u2014 Nitinkumar Kawale (public domain)\n"
                + "\u2022 Natya Sangeet \u2014 Ram Chitalkar, Rainbow Record (public domain, Suresh Chandvankar)\n"
                + "\u2022 Hindi film songs 1948\u201349 \u2014 VintageSense Indian Music Collection (CC BY-NC-ND 3.0)\n"
                + "\u2022 Tamil \u2014 K. B. Sundarambal, M. S. Subbulakshmi (78 rpm, public domain)\n"
                + "\u2022 English \u2014 Scott Joplin, Original Dixieland Jass Band, Harry Raderman (public domain)\n\n"
                + "All recordings come from archive.org. Your own songs are never uploaded anywhere.";
        new AlertDialog.Builder(context)
                .setTitle("Free songs")
                .setMessage(text)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    public static void toast(Context context, String message) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }
}
