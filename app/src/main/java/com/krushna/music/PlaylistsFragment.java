package com.krushna.music;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class PlaylistsFragment extends Fragment {

    private RecyclerView listView;
    private View emptyState;
    private TextView countLabel;
    private PlaylistsAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_playlists, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        listView = view.findViewById(R.id.playlistList);
        emptyState = view.findViewById(R.id.emptyState);
        countLabel = view.findViewById(R.id.playlistCountLabel);

        listView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new PlaylistsAdapter(row -> {
            Intent intent = new Intent(requireContext(), PlaylistActivity.class);
            if (row.favorites) {
                intent.putExtra(PlaylistActivity.EXTRA_FAVORITES, true);
            } else {
                intent.putExtra(PlaylistActivity.EXTRA_NAME, row.name);
            }
            startActivity(intent);
        });
        listView.setAdapter(adapter);

        view.findViewById(R.id.newPlaylistButton).setOnClickListener(v ->
                Dialogs.promptNewPlaylist(requireActivity(), name -> reload()));

        reload();
    }

    public void reload() {
        if (getContext() == null || adapter == null) return;

        List<PlaylistsAdapter.Row> rows = new ArrayList<>();
        List<Song> favorites = MusicRepository.favorites(requireContext());
        rows.add(new PlaylistsAdapter.Row("favorites", favorites.size(), true));
        for (Prefs.Playlist p : Prefs.playlists(requireContext())) {
            rows.add(new PlaylistsAdapter.Row(p.name, p.ids.size(), false));
        }
        adapter.setRows(rows);

        int playlists = rows.size() - 1;
        countLabel.setText(playlists == 1 ? "1 playlist" : playlists + " playlists");
        emptyState.setVisibility(playlists == 0 ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onResume() {
        super.onResume();
        reload();
    }
}
