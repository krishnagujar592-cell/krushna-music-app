package com.krushna.music;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class FoldersFragment extends Fragment {

    private RecyclerView listView;
    private View emptyState;
    private FolderAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_folders, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        listView = view.findViewById(R.id.folderList);
        emptyState = view.findViewById(R.id.emptyState);

        listView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new FolderAdapter(folder -> {
            Intent intent = new Intent(requireContext(), FolderActivity.class);
            intent.putExtra(FolderActivity.EXTRA_PATH, folder.path);
            startActivity(intent);
        });
        listView.setAdapter(adapter);

        reload();
    }

    public void reload() {
        if (getContext() == null || adapter == null) return;
        java.util.List<Folder> folders = MusicRepository.folders(requireContext());
        adapter.setFolders(folders);
        emptyState.setVisibility(folders.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
