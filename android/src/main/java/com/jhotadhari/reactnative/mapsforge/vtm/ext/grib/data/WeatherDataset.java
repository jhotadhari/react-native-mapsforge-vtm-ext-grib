package com.jhotadhari.reactnative.mapsforge.vtm.ext.grib.data;

import com.jhotadhari.reactnative.mapsforge.vtm.ext.grib.tiles.WeatherGridData;

/**
 * The parsed time steps of one weather file. Steps that didn't fit into the
 * memory limit are missing, see {@link WeatherGridReader#read}.
 */
class WeatherDataset {

    /** One entry per time step of the file, null = invalid or not kept in memory. */
    private final WeatherGridData[] steps;

    /** One entry per time step: why it can't be used, null = it is valid. */
    private final String[] errors;

    /** Number of grid values in memory, over all steps. */
    final long valueCount;

    WeatherDataset(WeatherGridData[] steps, String[] errors) {
        this.steps = steps;
        this.errors = errors;
        long count = 0;
        for (WeatherGridData step : steps) {
            count += step == null ? 0 : step.values.length;
        }
        this.valueCount = count;
    }

    /**
     * @return The grid of a time step, or null if it has to be read again.
     * @throws IllegalArgumentException If the file has no such time step, or an invalid one.
     */
    WeatherGridData getStep(int timeIndex) {
        if (timeIndex < 0 || timeIndex >= steps.length) {
            throw new IllegalArgumentException(
                "timeIndex " + timeIndex + " out of range [0, " + (steps.length - 1) + "]"
            );
        }
        if (errors[timeIndex] != null) {
            throw new IllegalArgumentException(
                "Time step " + timeIndex + " " + errors[timeIndex]
            );
        }
        return steps[timeIndex];
    }
}
