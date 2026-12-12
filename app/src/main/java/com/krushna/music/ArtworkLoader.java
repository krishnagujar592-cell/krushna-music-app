package com.krushna.music;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Loads cover art for songs: MediaStore album art first, then the embedded picture.
 */
public final class ArtworkLoader {

    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(72) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return 1;
        }
    };

    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private ArtworkLoader() {
    }

    public static void clearCache() {
        CACHE.evictAll();
    }

    public static void load(final Context context, final Song song, final int reqSize,
                            final ImageView view) {
        if (song == null || view == null) return;
        final String key = song.albumId + "@" + reqSize;
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            view.setTag(key);
            view.setImageBitmap(cached);
            return;
        }
        view.setTag(key);
        view.setImageResource(R.drawable.km_cover);

        final Context app = context.getApplicationContext();
        POOL.execute(() -> {
            Bitmap bitmap = read(app, song, reqSize);
            if (bitmap != null) CACHE.put(key, bitmap);
            final Bitmap result = bitmap;
            MAIN.post(() -> {
                if (key.equals(view.getTag()) && result != null) {
                    view.setImageBitmap(result);
                }
            });
        });
    }

    public static Bitmap read(Context context, Song song, int reqSize) {
        if (song.isBundled()) {
            return readBundled(context, song, reqSize);
        }
        Bitmap bitmap = null;
        try {
            Uri art = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"), song.albumId);
            bitmap = decodeStream(context.getContentResolver(), art, reqSize);
        } catch (Exception ignored) {
        }
        if (bitmap == null && song.path != null && !song.path.isEmpty()) {
            MediaMetadataRetriever retriever = new MediaMetadataRetriever();
            try {
                retriever.setDataSource(song.path);
                byte[] data = retriever.getEmbeddedPicture();
                if (data != null) bitmap = decodeBytes(data, reqSize);
            } catch (Exception ignored) {
            } finally {
                try {
                    retriever.release();
                } catch (Exception ignored) {
                }
            }
        }
        return bitmap;
    }

    private static Bitmap readBundled(Context context, Song song, int reqSize) {
        if (song.coverAsset != null && !song.coverAsset.isEmpty()) {
            try {
                java.io.InputStream in = context.getAssets().open(song.coverAsset);
                java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
                byte[] chunk = new byte[8192];
                int read;
                while ((read = in.read(chunk)) > 0) buffer.write(chunk, 0, read);
                in.close();
                return decodeBytes(buffer.toByteArray(), reqSize);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static Bitmap decodeStream(ContentResolver resolver, Uri uri, int reqSize) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = resolver.openInputStream(uri)) {
                if (in == null) return null;
                BitmapFactory.decodeStream(in, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, reqSize);
            try (InputStream in = resolver.openInputStream(uri)) {
                if (in == null) return null;
                return BitmapFactory.decodeStream(in, null, opts);
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static Bitmap decodeBytes(byte[] data, int reqSize) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, reqSize);
            return BitmapFactory.decodeByteArray(data, 0, data.length, opts);
        } catch (Exception e) {
            return null;
        }
    }

    private static int sampleSize(int width, int height, int reqSize) {
        int size = Math.min(width, height);
        int sample = 1;
        int target = reqSize <= 0 ? 256 : reqSize;
        while (size / (sample * 2) >= target) sample *= 2;
        return sample;
    }
}
