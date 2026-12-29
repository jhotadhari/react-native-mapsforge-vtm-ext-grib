package com.jhotadhari.reactnative.mapsforge.vtm.ext.grib.data;

import android.content.ContentResolver;
import android.net.Uri;

import com.jhotadhari.reactnative.mapsforge.vtm.ext.grib.tiles.WeatherGridData;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Loads weather grids from a URL or from a file on the device, and keeps the
 * parsed time steps in memory. Thread-safe. Two threads that need the same
 * source at the same time both read it.
 */
public class WeatherGridLoader {

    /** Limit for the grids in memory: 8 million values are 32 MB. */
    private static final long MAX_CACHED_VALUES = 8_000_000L;

    private static final int HTTP_TIMEOUT_MS = 10000;

    private final ContentResolver contentResolver;

    // Access order, so that the first entry is the one not used for longest.
    private final LinkedHashMap<String, WeatherDataset> cache =
        new LinkedHashMap<>(16, 0.75f, true);

    public WeatherGridLoader(ContentResolver contentResolver) {
        this.contentResolver = contentResolver;
    }

    /**
     * @param source    http(s) URL, absolute path, file:// or content:// URI.
     * @param timeIndex The time step to return.
     */
    public WeatherGridData load(String source, int timeIndex) throws IOException {
        String key = cacheKey(source);
        WeatherDataset dataset;
        synchronized (cache) {
            dataset = cache.get(key);
        }
        WeatherGridData grid = dataset == null ? null : dataset.getStep(timeIndex);
        if (grid == null) {
            dataset = read(source, timeIndex);
            synchronized (cache) {
                cache.put(key, dataset);
                trimCache(key);
            }
            grid = dataset.getStep(timeIndex);
        }
        return grid;
    }

    /** Whether loading the source depends on a server, which may be slow. */
    public static boolean isRemote(String source) {
        return source.startsWith("http://") || source.startsWith("https://");
    }

    /** A file that was replaced is read again, so its age and size are part of the key. */
    private static String cacheKey(String source) {
        File file = toFile(source);
        return file == null
            ? source
            : file.getPath() + "|" + file.lastModified() + "|" + file.length();
    }

    private void trimCache(String keepKey) {
        long total = 0;
        for (WeatherDataset dataset : cache.values()) {
            total += dataset.valueCount;
        }
        Iterator<Map.Entry<String, WeatherDataset>> entries = cache.entrySet().iterator();
        while (total > MAX_CACHED_VALUES && entries.hasNext()) {
            Map.Entry<String, WeatherDataset> entry = entries.next();
            if (!entry.getKey().equals(keepKey)) {
                total -= entry.getValue().valueCount;
                entries.remove();
            }
        }
    }

    private WeatherDataset read(String source, int timeIndex) throws IOException {
        if (isRemote(source)) {
            HttpURLConnection connection =
                (HttpURLConnection) new URL(source).openConnection();
            connection.setConnectTimeout(HTTP_TIMEOUT_MS);
            connection.setReadTimeout(HTTP_TIMEOUT_MS);
            try (InputStream in = connection.getInputStream()) {
                return WeatherGridReader.read(in, timeIndex, MAX_CACHED_VALUES);
            } finally {
                connection.disconnect();
            }
        }
        try (InputStream in = openLocal(source)) {
            return WeatherGridReader.read(in, timeIndex, MAX_CACHED_VALUES);
        }
    }

    private InputStream openLocal(String source) throws IOException {
        File file = toFile(source);
        if (file != null) {
            return new FileInputStream(file);
        }
        if (source.startsWith("content://")) {
            InputStream in = contentResolver.openInputStream(Uri.parse(source));
            if (in == null) {
                throw new FileNotFoundException("Unable to open " + source);
            }
            return in;
        }
        throw new IllegalArgumentException(
            "dataUrl must start with 'http://', 'https://', '/', 'file://' or 'content://'"
        );
    }

    /** @return The file of an absolute path or file:// URI, null for anything else. */
    private static File toFile(String source) {
        if (source.startsWith("/")) {
            return new File(source);
        }
        String path = source.startsWith("file://") ? Uri.parse(source).getPath() : null;
        return path == null ? null : new File(path);
    }
}
