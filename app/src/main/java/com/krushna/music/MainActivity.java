package com.krushna.music;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.media3.common.MediaItem;
import androidx.media3.session.MediaController;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;

public class MainActivity extends AppCompatActivity implements PlayerHolder.Listener {

    private static final int REQUEST_PERMISSIONS = 41;

    private ViewPager2 pager;
    private LinearLayout miniPlayer;
    private ImageView miniArt;
    private ImageView miniPlay;
    private TextView miniTitle;
    private TextView miniArtist;
    private LinearLayout navSongs;
    private LinearLayout navFolders;
    private LinearLayout navPlaylists;
    private ImageView navIconSongs;
    private ImageView navIconFolders;
    private ImageView navIconPlaylists;
    private TextView navLabelSongs;
    private TextView navLabelFolders;
    private TextView navLabelPlaylists;
    private View permissionOverlay;
    private MaterialButton permissionButton;
    private TextView permissionTitle;
    private TextView permissionText;
    private TextView permissionSkip;

    private boolean askedOnce;
    private long lastLibraryLoad;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        pager = findViewById(R.id.pager);
        miniPlayer = findViewById(R.id.miniPlayer);
        miniArt = findViewById(R.id.miniArt);
        miniPlay = findViewById(R.id.miniPlay);
        miniTitle = findViewById(R.id.miniTitle);
        miniArtist = findViewById(R.id.miniArtist);

        navSongs = findViewById(R.id.navSongs);
        navFolders = findViewById(R.id.navFolders);
        navPlaylists = findViewById(R.id.navPlaylists);
        navIconSongs = findViewById(R.id.navIconSongs);
        navIconFolders = findViewById(R.id.navIconFolders);
        navIconPlaylists = findViewById(R.id.navIconPlaylists);
        navLabelSongs = findViewById(R.id.navLabelSongs);
        navLabelFolders = findViewById(R.id.navLabelFolders);
        navLabelPlaylists = findViewById(R.id.navLabelPlaylists);

        permissionOverlay = findViewById(R.id.permissionOverlay);
        permissionButton = findViewById(R.id.permissionButton);
        permissionSkip = findViewById(R.id.permissionSkip);
        permissionTitle = permissionOverlay.findViewById(R.id.permissionTitle);
        permissionText = permissionOverlay.findViewById(R.id.permissionText);

        pager.setAdapter(new PagerAdapter());
        pager.setOffscreenPageLimit(2);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateNav(position);
            }
        });

        navSongs.setOnClickListener(v -> pager.setCurrentItem(0, true));
        navFolders.setOnClickListener(v -> pager.setCurrentItem(1, true));
        navPlaylists.setOnClickListener(v -> pager.setCurrentItem(2, true));

        miniPlayer.setOnClickListener(v ->
                startActivity(new Intent(this, NowPlayingActivity.class)));
        miniPlay.setOnClickListener(v -> PlayerHolder.toggle());
        findViewById(R.id.miniNext).setOnClickListener(v -> PlayerHolder.next());

        permissionButton.setOnClickListener(v -> {
            if (hasAudioPermission()) {
                permissionOverlay.setVisibility(View.GONE);
                refreshAll();
            } else if (askedOnce) {
                openAppSettings();
            } else {
                requestPermissions();
            }
        });

        permissionSkip.setOnClickListener(v -> {
            permissionOverlay.setVisibility(View.GONE);
            refreshAll();
        });

        if (hasAudioPermission()) {
            permissionOverlay.setVisibility(View.GONE);
        } else {
            permissionOverlay.setVisibility(View.VISIBLE);
            requestPermissions();
        }

        updateNav(0);
    }

    private String audioPermission() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    private boolean hasAudioPermission() {
        return ContextCompat.checkSelfPermission(this, audioPermission())
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestPermissions() {
        askedOnce = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(new String[]{
                    Manifest.permission.READ_MEDIA_AUDIO,
                    Manifest.permission.POST_NOTIFICATIONS
            }, REQUEST_PERMISSIONS);
        } else {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                    REQUEST_PERMISSIONS);
        }
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", getPackageName(), null));
        startActivity(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                          @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_PERMISSIONS) return;

        if (hasAudioPermission()) {
            permissionOverlay.setVisibility(View.GONE);
            refreshAll();
        } else {
            permissionOverlay.setVisibility(View.VISIBLE);
            permissionTitle.setText(R.string.permission_denied);
            permissionText.setText(R.string.permission_text);
            permissionButton.setText(R.string.open_settings);
        }
    }

    private void refreshAll() {
        MusicRepository.invalidate();
        lastLibraryLoad = System.currentTimeMillis();
        reloadTagged("f0");
        reloadTagged("f1");
        reloadTagged("f2");
    }

    private void reloadTagged(String tag) {
        Fragment fragment = getSupportFragmentManager().findFragmentByTag(tag);
        if (fragment instanceof SongsFragment) ((SongsFragment) fragment).reload();
        else if (fragment instanceof FoldersFragment) ((FoldersFragment) fragment).reload();
        else if (fragment instanceof PlaylistsFragment) ((PlaylistsFragment) fragment).reload();
    }

    private void updateNav(int position) {
        int active = getColor(R.color.km_accent);
        int idle = getColor(R.color.km_text2);

        navIconSongs.setImageTintList(android.content.res.ColorStateList.valueOf(
                position == 0 ? active : idle));
        navIconFolders.setImageTintList(android.content.res.ColorStateList.valueOf(
                position == 1 ? active : idle));
        navIconPlaylists.setImageTintList(android.content.res.ColorStateList.valueOf(
                position == 2 ? active : idle));

        navLabelSongs.setTextColor(position == 0 ? active : idle);
        navLabelFolders.setTextColor(position == 1 ? active : idle);
        navLabelPlaylists.setTextColor(position == 2 ? active : idle);
    }

    @Override
    protected void onStart() {
        super.onStart();
        PlayerHolder.addListener(this);
        if (hasAudioPermission()) {
            permissionOverlay.setVisibility(View.GONE);
            if (System.currentTimeMillis() - lastLibraryLoad > 60_000) {
                refreshAll();
            }
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        PlayerHolder.removeListener(this);
    }

    @Override
    public void onPlaybackChanged(@Nullable MediaController controller) {
        MediaItem item = controller == null ? null : controller.getCurrentMediaItem();
        if (item == null) {
            miniPlayer.setVisibility(View.GONE);
            return;
        }

        miniPlayer.setVisibility(View.VISIBLE);
        CharSequence title = item.mediaMetadata.title;
        CharSequence artist = item.mediaMetadata.artist;
        miniTitle.setText(title == null ? "" : title);
        miniArtist.setText(artist == null ? "" : artist);

        boolean playing = controller.isPlaying();
        miniPlay.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);

        try {
            Song song = MusicRepository.find(this, Long.parseLong(item.mediaId));
            if (song != null) {
                ArtworkLoader.load(this, song, Ui.dp(this, 50), miniArt);
            }
        } catch (NumberFormatException ignored) {
        }
    }

    private class PagerAdapter extends FragmentStateAdapter {

        PagerAdapter() {
            super(MainActivity.this);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 1:
                    return new FoldersFragment();
                case 2:
                    return new PlaylistsFragment();
                default:
                    return new SongsFragment();
            }
        }

        @Override
        public int getItemCount() {
            return 3;
        }
    }
}
