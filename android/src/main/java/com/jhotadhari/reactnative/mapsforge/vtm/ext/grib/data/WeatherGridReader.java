package com.jhotadhari.reactnative.mapsforge.vtm.ext.grib.data;

import android.util.JsonReader;
import android.util.JsonToken;

import com.jhotadhari.reactnative.mapsforge.vtm.ext.grib.tiles.WeatherGridData;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Reads the JSON weather grid format as a stream, so that the text of a large
 * file is never in memory as a whole.
 *
 * <p>Expected JSON format:
 * <pre>
 * {
 *   "parameter": "WIND",
 *   "unit": "m/s",
 *   "timeSteps": [{
 *     "validTime": "2026-07-03T00:00:00Z",
 *     "minLat": 48.0, "maxLat": 52.0,
 *     "minLng": -2.0, "maxLng": 3.0,
 *     "ni": 20, "nj": 16,
 *     "values": [0.5, 1.2, null, ...]
 *   }]
 * }
 * </pre>
 */
final class WeatherGridReader {

    private WeatherGridReader() {}

    /** A time step before the parameter and the unit of the file are known. */
    private static class Step {
        double minLat = Double.NaN;
        double maxLat = Double.NaN;
        double minLng = Double.NaN;
        double maxLng = Double.NaN;
        int ni;
        int nj;
        float[] values;
        /** Why the step can't be used, null = it is valid. */
        String error;

        int valueCount() {
            return values == null ? 0 : values.length;
        }
    }

    /**
     * Reads a whole file, but keeps only as many time steps as fit into the
     * limit. The requested step is always kept, then the ones after it (an
     * animation needs them next), then the ones before it.
     *
     * @param in        The JSON. The caller closes it.
     * @param timeIndex The requested time step.
     * @param maxValues Limit for the grid values of all steps together.
     */
    static WeatherDataset read(
        InputStream in, int timeIndex, long maxValues
    ) throws IOException {
        JsonReader reader = new JsonReader(
            new InputStreamReader(in, StandardCharsets.UTF_8)
        );
        reader.setLenient(true);

        String parameter = "";
        String unit = "";
        List<Step> steps = null;

        reader.beginObject();
        while (reader.hasNext()) {
            String name = reader.nextName();
            if (reader.peek() == JsonToken.NULL) {
                reader.nextNull();
            } else if ("parameter".equals(name)) {
                parameter = reader.nextString();
            } else if ("unit".equals(name)) {
                unit = reader.nextString();
            } else if ("timeSteps".equals(name)) {
                steps = readSteps(reader, timeIndex, maxValues);
            } else {
                reader.skipValue();
            }
        }
        reader.endObject();

        if (steps == null || steps.isEmpty()) {
            throw new IOException("No timeSteps in the weather data");
        }

        WeatherGridData[] grids = new WeatherGridData[steps.size()];
        String[] errors = new String[steps.size()];
        for (int i = 0; i < grids.length; i++) {
            Step step = steps.get(i);
            errors[i] = step.error;
            grids[i] = step.values == null ? null : new WeatherGridData(
                step.minLat, step.maxLat, step.minLng, step.maxLng,
                step.ni, step.nj, step.values, parameter, unit
            );
        }
        return new WeatherDataset(grids, errors);
    }

    private static List<Step> readSteps(
        JsonReader reader, int timeIndex, long maxValues
    ) throws IOException {
        List<Step> steps = new ArrayList<>();
        long kept = 0;
        int oldest = 0;

        reader.beginArray();
        while (reader.hasNext()) {
            int index = steps.size();
            Step step = readStep(reader);
            kept += step.valueCount();
            steps.add(step);

            // Over the limit: drop the steps before the requested one first.
            while (kept > maxValues && oldest < Math.min(index, timeIndex)) {
                Step dropped = steps.get(oldest++);
                kept -= dropped.valueCount();
                dropped.values = null;
            }
            if (kept > maxValues && index != timeIndex) {
                kept -= step.valueCount();
                step.values = null;
            }
        }
        reader.endArray();
        return steps;
    }

    private static Step readStep(JsonReader reader) throws IOException {
        Step step = new Step();
        reader.beginObject();
        while (reader.hasNext()) {
            String name = reader.nextName();
            if (reader.peek() == JsonToken.NULL) {
                reader.nextNull();
                continue;
            }
            switch (name) {
                case "minLat": step.minLat = reader.nextDouble(); break;
                case "maxLat": step.maxLat = reader.nextDouble(); break;
                case "minLng": step.minLng = reader.nextDouble(); break;
                case "maxLng": step.maxLng = reader.nextDouble(); break;
                case "ni": step.ni = reader.nextInt(); break;
                case "nj": step.nj = reader.nextInt(); break;
                case "values": step.values = readValues(reader); break;
                default: reader.skipValue();
            }
        }
        reader.endObject();

        if (Double.isNaN(step.minLat) || Double.isNaN(step.maxLat)
            || Double.isNaN(step.minLng) || Double.isNaN(step.maxLng)) {
            step.error = "has no bounds";
        } else if (step.ni < 1 || step.nj < 1
            || step.valueCount() < (long) step.ni * step.nj) {
            step.error = "has " + step.valueCount()
                + " values, expected ni * nj = " + step.ni + " * " + step.nj;
        }
        if (step.error != null) {
            step.values = null;
        }
        return step;
    }

    private static float[] readValues(JsonReader reader) throws IOException {
        float[] values = new float[1024];
        int size = 0;
        reader.beginArray();
        while (reader.hasNext()) {
            if (size == values.length) {
                values = Arrays.copyOf(values, size * 2);
            }
            if (reader.peek() == JsonToken.NULL) {
                reader.nextNull();
                values[size++] = Float.NaN;
            } else {
                values[size++] = (float) reader.nextDouble();
            }
        }
        reader.endArray();
        return Arrays.copyOf(values, size);
    }
}
