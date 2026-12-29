package com.jhotadhari.reactnative.mapsforge.vtm.ext.grib.tiles;

import org.oscim.layers.tile.bitmap.BitmapTileLayer;
import org.oscim.map.Map;

/**
 * A bitmap tile layer that still knows the grid it draws, so that its values
 * can be read as long as the layer is on the map.
 */
public class WeatherTileLayer extends BitmapTileLayer {

    private final WeatherTileSource tileSource;

    public WeatherTileLayer(Map map, WeatherTileSource tileSource, float opacity) {
        super(map, tileSource, opacity);
        this.tileSource = tileSource;
    }

    public WeatherGridData getGridData() {
        return tileSource.getGridData();
    }
}
