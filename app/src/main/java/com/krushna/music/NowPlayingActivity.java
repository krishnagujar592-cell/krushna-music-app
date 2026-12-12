package com.krushna.music;

import android.content.Context;
import android.content.res.ColorStateList;
import android.media.audiofx.Equalizer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;

import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;

public class NowPlayingActivity extends AppCompatActivity implements PlayerHolder.Listener {

    private ImageView art;
    private ImageView play;
    private ImageView favoriteIcon;
    private ImageView shuffle;
    private ImageView repeat;
    private TextView title;
    private TextView artist;
    private TextView elapsed;
    private TextView total;
    private TextView sleepStatus;
    private SeekBar seekBar;

    private boolean userSeeking;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updateProgress();
            updateSleepStatus();
            sleepStatus.setVisibility(
                    SleepTimer.active() ? View.VISIBLE : View.GONE);
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_now_playing);

        art = findViewById(R.id.npArt);
        play = findViewById(R.id.npPlay);
        favoriteIcon = findViewById(R.id.npFavoriteIcon);
        shuffle = findViewById(R.id.npShuffle);
        repeat = findViewById(R.id.npRepeat);
        title = findViewById(R.id.npTitle);
        artist = findViewById(R.id.npArtist);
        elapsed = findViewById(R.id.npElapsed);
        total = findViewById(R.id.npTotal);
        sleepStatus = findViewById(R.id.npSleepStatus);
        seekBar = findViewById(R.id.npSeek);

        findViewById(R.id.npBack).setOnClickListener(v -> finish());
        findViewById(R.id.npPrev).setOnClickListener(v -> PlayerHolder.previous());
        findViewById(R.id.npNext).setOnClickListener(v -> PlayerHolder.next());
        play.setOnClickListener(v -> PlayerHolder.toggle());
        shuffle.setOnClickListener(v -> {
            MediaController controller = PlayerHolder.get();
            boolean next = controller == null || !controller.getShuffleModeEnabled();
            PlayerHolder.setShuffle(next);
            updateModes();
        });
        repeat.setOnClickListener(v -> {
            PlayerHolder.cycleRepeat();
            updateModes();
        });
        findViewById(R.id.npFavorite).setOnClickListener(v -> toggleFavorite());
        findViewById(R.id.npEqualizer).setOnClickListener(v -> showEqualizer());
        findViewById(R.id.npSleep).setOnClickListener(v -> showSleepTimer());
        findViewById(R.id.npQueue).setOnClickListener(v -> showQueue());

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser) {
                    elapsed.setText(Ui.time(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
                userSeeking = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                userSeeking = false;
                PlayerHolder.seekTo(bar.getProgress());
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        PlayerHolder.addListener(this);
        handler.post(ticker);
    }

    @Override
    protected void onStop() {
        super.onStop();
        PlayerHolder.removeListener(this);
        handler.removeCallbacks(ticker);
    }

    @Override
    public void onPlaybackChanged(@Nullable MediaController controller) {
        MediaItem item = controller == null ? null : controller.getCurrentMediaItem();
        if (item == null) {
            title.setText(R.string.no_queue);
            artist.setText("");
            play.setImageResource(R.drawable.ic_play);
            seekBar.setMax(1);
            seekBar.setProgress(0);
            elapsed.setText("0:00");
            total.setText("0:00");
            art.setImageResource(R.drawable.km_cover);
            return;
        }

        title.setText(item.mediaMetadata.title);
        artist.setText(item.mediaMetadata.artist);
        play.setImageResource(controller.isPlaying() ? R.drawable.ic_pause : R.drawable.ic_play);

        Song song = null;
        try {
            song = MusicRepository.find(this, Long.parseLong(item.mediaId));
        } catch (NumberFormatException ignored) {
        }
        if (song != null) {
            ArtworkLoader.load(this, song, Ui.dp(this, 320), art);
        }

        updateFavorite(song, item);
        updateModes();
        updateProgress();
        updateTotal(controller);
    }

    private void updateFavorite(@Nullable Song song, @NonNull MediaItem item) {
        boolean favorite;
        if (song != null) {
            favorite = Prefs.isFavorite(this, song.id);
        } else {
            try {
                favorite = Prefs.isFavorite(this, Long.parseLong(item.mediaId));
            } catch (NumberFormatException e) {
                favorite = false;
            }
        }
        favoriteIcon.setImageResource(
                favorite ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
        favoriteIcon.setImageTintList(ColorStateList.valueOf(getColor(
                favorite ? R.color.km_accent2 : R.color.km_text2)));
    }

    private void toggleFavorite() {
        MediaController controller = PlayerHolder.get();
        MediaItem item = controller == null ? null : controller.getCurrentMediaItem();
        if (item == null) return;
        try {
            boolean now = Prefs.toggleFavorite(this, Long.parseLong(item.mediaId));
            Dialogs.toast(this, now ? "Added to favourites" : "Removed from favourites");
            onPlaybackChanged(controller);
        } catch (NumberFormatException ignored) {
        }
    }

    private void updateModes() {
        MediaController controller = PlayerHolder.get();
        boolean shuffleOn = controller != null && controller.getShuffleModeEnabled();
        shuffle.setImageTintList(ColorStateList.valueOf(getColor(
                shuffleOn ? R.color.km_accent : R.color.km_text2)));

        int mode = controller == null ? Player.REPEAT_MODE_OFF : controller.getRepeatMode();
        repeat.setImageResource(mode == Player.REPEAT_MODE_ONE
                ? R.drawable.ic_repeat_one : R.drawable.ic_repeat);
        repeat.setImageTintList(ColorStateList.valueOf(getColor(
                mode == Player.REPEAT_MODE_OFF ? R.color.km_text2 : R.color.km_accent)));
    }

    private void updateTotal(@Nullable MediaController controller) {
        long duration = controller == null ? 0 : controller.getDuration();
        if (duration == C.TIME_UNSET || duration < 0) duration = 0;
        total.setText(Ui.time(duration));
    }

    private void updateProgress() {
        MediaController controller = PlayerHolder.get();
        if (controller == null) return;
        long duration = controller.getDuration();
        if (duration == C.TIME_UNSET || duration <= 0) {
            total.setText("0:00");
            if (!userSeeking) {
                seekBar.setMax(1);
                seekBar.setProgress(0);
                elapsed.setText("0:00");
            }
            return;
        }
        int max = (int) Math.min(duration, Integer.MAX_VALUE);
        if (seekBar.getMax() != max) seekBar.setMax(max);
        if (!userSeeking) {
            int position = (int) Math.min(controller.getCurrentPosition(), max);
            seekBar.setProgress(position);
            elapsed.setText(Ui.time(position));
            total.setText(Ui.time(duration));
        }
    }

    private void updateSleepStatus() {
        if (!SleepTimer.active()) {
            sleepStatus.setVisibility(View.GONE);
            findViewById(R.id.npSleepLabel).setVisibility(View.VISIBLE);
            return;
        }
        if (SleepTimer.isEndOfSong()) {
            sleepStatus.setText("Sleep timer: " + getString(R.string.sleep_timer_end));
        } else {
            sleepStatus.setText(getString(R.string.sleep_timer_running,
                    Ui.sleepRemaining(SleepTimer.remainingMs())));
        }
    }

    // ------------------------------------------------------------- equalizer

    private void showEqualizer() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.sheet_equalizer, null);
        dialog.setContentView(view);

        MaterialSwitch eqSwitch = view.findViewById(R.id.eqSwitch);
        TextView state = view.findViewById(R.id.eqState);
        ChipGroup presets = view.findViewById(R.id.presetChips);
        LinearLayout bands = view.findViewById(R.id.bandContainer);
        View reset = view.findViewById(R.id.eqReset);

        boolean available = EqController.available();
        eqSwitch.setChecked(Prefs.isEqEnabled(this));
        eqSwitch.setEnabled(available);
        if (!available) {
            state.setText(R.string.eq_bands_wait);
        } else {
            state.setText(Prefs.isEqEnabled(this) ? R.string.eq_on : R.string.eq_off);
        }

        eqSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            EqController.setEnabled(this, isChecked);
            state.setText(isChecked ? R.string.eq_on : R.string.eq_off);
        });

        if (available && EqController.get() != null) {
            Equalizer eq = EqController.get();
            short bandCount = eq.getNumberOfBands();
            short[] range = eq.getBandLevelRange();

            for (short i = 0; i < bandCount; i++) {
                View row = LayoutInflater.from(this).inflate(R.layout.row_eq_band, bands, false);
                TextView freq = row.findViewById(R.id.bandFreq);
                TextView value = row.findViewById(R.id.bandValue);
                SeekBar seek = row.findViewById(R.id.bandSeek);

                int centerHz = eq.getCenterFreq(i) / 1000;
                freq.setText(centerHz >= 1000
                        ? (centerHz / 1000) + "k"
                        : String.valueOf(centerHz));

                float currentDb = eq.getBandLevel(i) / 100f;
                int progress = Math.round(currentDb) + 12;
                progress = Math.max(0, Math.min(24, progress));
                seek.setProgress(progress);
                value.setText(formatDb(currentDb));

                final short band = i;
                seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar bar, int p, boolean fromUser) {
                        float db = p - 12f;
                        value.setText(formatDb(db));
                        if (fromUser) {
                            EqController.setBandLevel(NowPlayingActivity.this, band, db);
                        }
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar bar) {
                    }

                    @Override
                    public void onStopTrackingTouch(SeekBar bar) {
                    }
                });

                bands.addView(row);
            }

            for (short p = 0; p < eq.getNumberOfPresets(); p++) {
                Chip chip = makeChip(eq.getPresetName(p));
                final short preset = p;
                chip.setOnClickListener(v -> {
                    EqController.usePreset(this, preset);
                    buildBandValues(bands);
                });
                presets.addView(chip);
            }
            if (eq.getNumberOfPresets() == 0) {
                presets.setVisibility(View.GONE);
            }
        } else {
            presets.setVisibility(View.GONE);
        }

        reset.setOnClickListener(v -> {
            EqController.reset(this);
            buildBandValues(bands);
        });

        dialog.show();
    }

    private void buildBandValues(LinearLayout bands) {
        Equalizer eq = EqController.get();
        if (eq == null) return;
        for (int i = 0; i < bands.getChildCount(); i++) {
            View row = bands.getChildAt(i);
            SeekBar seek = row.findViewById(R.id.bandSeek);
            TextView value = row.findViewById(R.id.bandValue);
            float db = eq.getBandLevel((short) i) / 100f;
            seek.setProgress(Math.max(0, Math.min(24, Math.round(db) + 12)));
            value.setText(formatDb(db));
        }
    }

    private String formatDb(float db) {
        int rounded = Math.round(db);
        return (rounded > 0 ? "+" : "") + rounded + " dB";
    }

    private Chip makeChip(String text) {
        Chip chip = new Chip(this);
        chip.setText(text);
        chip.setCheckable(true);
        chip.setCheckedIconVisible(false);
        chip.setChipBackgroundColorResource(R.color.km_chip_bg);
        chip.setTextColor(androidx.core.content.ContextCompat.getColorStateList(this, R.color.km_chip_text));
        chip.setChipStrokeWidth(Ui.dp(this, 1));
        chip.setChipStrokeColorResource(R.color.km_stroke);
        chip.setChipCornerRadius(Ui.dp(this, 18));
        chip.setEnsureMinTouchTargetSize(false);
        return chip;
    }

    // ------------------------------------------------------------- sleep timer

    private void showSleepTimer() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.sheet_sleep_timer, null);
        dialog.setContentView(view);

        ChipGroup chips = view.findViewById(R.id.sleepChips);
        TextView state = view.findViewById(R.id.sleepState);
        View cancel = view.findViewById(R.id.sleepCancel);

        int[] minutes = {5, 10, 15, 30, 45, 60};
        for (int m : minutes) {
            Chip chip = makeChip(m + " min");
            final int value = m;
            chip.setOnClickListener(v -> {
                SleepTimer.startMinutes(value);
                dialog.dismiss();
                updateSleepStatus();
                Dialogs.toast(this, "Sleep timer set for " + value + " minutes");
            });
            chips.addView(chip);
        }

        Chip endChip = makeChip(getString(R.string.sleep_timer_end));
        endChip.setOnClickListener(v -> {
            SleepTimer.startEndOfSong();
            dialog.dismiss();
            updateSleepStatus();
            Dialogs.toast(this, "Music will stop after this song");
        });
        chips.addView(endChip);

        if (SleepTimer.active()) {
            state.setVisibility(View.VISIBLE);
            state.setText(SleepTimer.isEndOfSong()
                    ? "Timer: end of song"
                    : "Timer running: " + Ui.sleepRemaining(SleepTimer.remainingMs()) + " left");
        }

        cancel.setOnClickListener(v -> {
            SleepTimer.cancel();
            dialog.dismiss();
            updateSleepStatus();
            Dialogs.toast(this, "Sleep timer cancelled");
        });

        dialog.show();
    }

    // ------------------------------------------------------------- queue

    private void showQueue() {
        MediaController controller = PlayerHolder.get();
        if (controller == null) return;

        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.sheet_queue, null);
        dialog.setContentView(view);

        RecyclerView list = view.findViewById(R.id.queueList);
        View empty = view.findViewById(R.id.queueEmpty);
        list.setLayoutManager(new LinearLayoutManager(this));

        QueueAdapter adapter = new QueueAdapter(position -> {
            MediaController c = PlayerHolder.get();
            if (c == null) return;
            if (position == c.getCurrentMediaItemIndex()) c.play();
            else c.seekToDefaultPosition(position);
            dialog.dismiss();
        });

        java.util.List<MediaItem> items = new java.util.ArrayList<>();
        for (int i = 0; i < controller.getMediaItemCount(); i++) {
            items.add(controller.getMediaItemAt(i));
        }
        adapter.setQueue(items, controller.getCurrentMediaItemIndex());
        list.setAdapter(adapter);
        empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);

        dialog.show();
    }
}
