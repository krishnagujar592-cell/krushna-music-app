package com.krushna.music;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.media3.common.MediaItem;
import androidx.media3.session.MediaController;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SongsFragment extends Fragment implements PlayerHolder.Listener {

    private RecyclerView listView;
    private SongAdapter adapter;
    private EditText search;
    private ImageView clear;
    private Chip chipAll;
    private Chip chipFavorites;
    private Chip chipFree;
    private View emptyState;
    private TextView emptyTitle;
    private TextView emptyHint;
    private TextView countLabel;
    private ImageView shuffle;

    private static final int MODE_ALL = 0;
    private static final int MODE_FAVORITES = 1;
    private static final int MODE_FREE = 2;

    private final List<Song> visible = new ArrayList<>();
    private int mode = MODE_ALL;
    private boolean autoFree;
    private String query = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_songs, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        listView = view.findViewById(R.id.songsList);
        search = view.findViewById(R.id.searchInput);
        clear = view.findViewById(R.id.clearSearch);
        chipAll = view.findViewById(R.id.chipAll);
        chipFavorites = view.findViewById(R.id.chipFavorites);
        chipFree = view.findViewById(R.id.chipFree);
        emptyState = view.findViewById(R.id.emptyState);
        emptyTitle = view.findViewById(R.id.emptyTitle);
        emptyHint = view.findViewById(R.id.emptyHint);
        countLabel = view.findViewById(R.id.countLabel);
        shuffle = view.findViewById(R.id.shuffleButton);

        listView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new SongAdapter(new SongAdapter.Callback() {
            @Override
            public void onSongClick(int position) {
                if (position < 0 || position >= visible.size()) return;
                PlayerHolder.playSongs(requireContext(), visible, position);
            }

            @Override
            public void onMoreClicked(View anchor, int position) {
                if (position < 0 || position >= visible.size() || getActivity() == null) return;
                SongMenu.show(requireActivity(), anchor, visible.get(position), null,
                        SongsFragment.this::reload);
            }
        }, 52);
        listView.setAdapter(adapter);

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString();
                clear.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                applyFilter();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        search.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard();
                return true;
            }
            return false;
        });

        clear.setOnClickListener(v -> search.setText(""));

        chipAll.setOnClickListener(v -> {
            autoFree = false;
            setMode(MODE_ALL);
        });
        chipFavorites.setOnClickListener(v -> {
            autoFree = false;
            setMode(MODE_FAVORITES);
        });
        chipFree.setOnClickListener(v -> {
            autoFree = false;
            setMode(MODE_FREE);
        });
        chipFavorites.setOnLongClickListener(v -> {
            Dialogs.toast(requireContext(), "Your favourite songs");
            return true;
        });
        chipFree.setOnLongClickListener(v -> {
            Dialogs.freeMusicCredits(requireContext());
            return true;
        });

        shuffle.setOnClickListener(v -> {
            if (visible.isEmpty()) return;
            List<Song> shuffled = new ArrayList<>(visible);
            java.util.Collections.shuffle(shuffled);
            PlayerHolder.playSongs(requireContext(), shuffled, 0, true);
        });

        reload();
    }

    private void hideKeyboard() {
        if (getActivity() == null) return;
        android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager)
                requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
    }

    private void setMode(int value) {
        mode = value;
        chipAll.setChecked(value == MODE_ALL);
        chipFavorites.setChecked(value == MODE_FAVORITES);
        chipFree.setChecked(value == MODE_FREE);
        applyFilter();
    }

    public void reload() {
        if (getContext() == null || adapter == null) return;
        boolean phoneEmpty = MusicRepository.getSongs(requireContext()).isEmpty();
        if (phoneEmpty && mode == MODE_ALL) {
            // Nothing on the phone yet: show the songs that come with the app.
            setMode(MODE_FREE);
            autoFree = true;
            return;
        }
        if (!phoneEmpty && autoFree) {
            setMode(MODE_ALL);
            autoFree = false;
            return;
        }
        applyFilter();
    }

    private void applyFilter() {
        List<Song> base;
        if (mode == MODE_FAVORITES) {
            base = MusicRepository.favorites(requireContext());
        } else if (mode == MODE_FREE) {
            base = FreeMusicRepository.getSongs(requireContext());
        } else {
            base = MusicRepository.getSongs(requireContext());
        }

        String q = query.trim().toLowerCase(Locale.ROOT);
        visible.clear();
        for (Song s : base) {
            if (q.isEmpty()
                    || s.title.toLowerCase(Locale.ROOT).contains(q)
                    || s.artist.toLowerCase(Locale.ROOT).contains(q)
                    || s.album.toLowerCase(Locale.ROOT).contains(q)
                    || s.folderName.toLowerCase(Locale.ROOT).contains(q)) {
                visible.add(s);
            }
        }

        adapter.setSongs(visible);
        adapter.setCurrentMediaId(currentMediaId());

        countLabel.setText(mode == MODE_FREE
                ? getString(R.string.free_count, visible.size())
                : getString(R.string.songs_count, visible.size()));

        if (visible.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            if (!query.trim().isEmpty()) {
                emptyTitle.setText(R.string.empty_search);
                emptyHint.setText(R.string.search_hint);
            } else if (mode == MODE_FAVORITES) {
                emptyTitle.setText(R.string.empty_favorites);
                emptyHint.setText("Tap the \u2665 on a song to keep it here");
            } else if (mode == MODE_FREE) {
                emptyTitle.setText(R.string.empty_free);
                emptyHint.setText(R.string.empty_free_hint);
            } else {
                emptyTitle.setText(R.string.empty_songs);
                emptyHint.setText(R.string.empty_songs_hint);
            }
        } else {
            emptyState.setVisibility(View.GONE);
        }
    }

    @Nullable
    private String currentMediaId() {
        MediaController controller = PlayerHolder.get();
        if (controller == null) return null;
        MediaItem item = controller.getCurrentMediaItem();
        return item == null ? null : item.mediaId;
    }

    @Override
    public void onResume() {
        super.onResume();
        PlayerHolder.addListener(this);
    }

    @Override
    public void onPause() {
        super.onPause();
        PlayerHolder.removeListener(this);
    }

    @Override
    public void onDestroyView() {
        PlayerHolder.removeListener(this);
        super.onDestroyView();
    }

    @Override
    public void onPlaybackChanged(@Nullable MediaController controller) {
        if (adapter != null) adapter.setCurrentMediaId(currentMediaId());
    }
}
