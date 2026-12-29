package com.jhotadhari.reactnative.mapsforge.vtm.ext.grib.modules;

import androidx.annotation.NonNull;

import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactMethod;
import com.facebook.react.bridge.ReadableMap;
import com.facebook.react.bridge.WritableMap;

import com.jhotadhari.reactnative.mapsforge.vtm.ext.grib.NativeWeatherOverlaySpec;

import org.oscim.android.MapView;
import org.oscim.layers.Layer;
import org.oscim.layers.tile.bitmap.BitmapTileLayer;

import com.jhotadhari.reactnative.mapsforge.vtm.ext.grib.data.WeatherGridLoader;
import com.jhotadhari.reactnative.mapsforge.vtm.ext.grib.tiles.WeatherGridData;
import com.jhotadhari.reactnative.mapsforge.vtm.ext.grib.tiles.WeatherTileLayer;
import com.jhotadhari.reactnative.mapsforge.vtm.ext.grib.tiles.WeatherTileSource;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// These are public classes in the parent library react-native-mapsforge-vtm
import com.jhotadhari.reactnative.mapsforge.vtm.Utils;
import com.jhotadhari.reactnative.mapsforge.vtm.LayerHelper;
import com.jhotadhari.reactnative.mapsforge.vtm.LayerZoomBoundsHelper;

public class WeatherOverlay extends NativeWeatherOverlaySpec {

    private final LayerHelper layerHelper;
    private final LayerZoomBoundsHelper zoomBoundsHelper;

    // Read and parse weather data. One thread each, so that layers with the same
    // source read it only once, and a slow server doesn't hold up local files.
    private final ExecutorService remoteExecutor = Executors.newSingleThreadExecutor();
    private final ExecutorService localExecutor = Executors.newSingleThreadExecutor();
    private final WeatherGridLoader gridLoader;

    public WeatherOverlay(ReactApplicationContext reactContext) {
        super(reactContext);
        layerHelper = new LayerHelper(this, reactContext);
        zoomBoundsHelper = new LayerZoomBoundsHelper(this, reactContext);
        gridLoader = new WeatherGridLoader(reactContext.getContentResolver());
    }

    @Override
    public void invalidate() {
        remoteExecutor.shutdownNow();
        localExecutor.shutdownNow();
        super.invalidate();
    }

    @NonNull
    @Override
    public Map<String, Object> getTypedExportedConstants() {
        final Map<String, Object> constants = new HashMap<>();
        constants.put("dataUrl", "");
        constants.put("parameter", "WIND");
        constants.put("timeIndex", 0);
        constants.put("colorMap", "wind");
        constants.put("opacity", 0.7);
        constants.put("zoomMin", 1);
        constants.put("zoomMax", 18);
        constants.put("enabledZoomMin", 1);
        constants.put("enabledZoomMax", 18);
        return constants;
    }

    // ------------------------------------------------------------------
    // JS-facing methods (must match the TurboModule spec in JS)
    // ------------------------------------------------------------------

    @ReactMethod
    public void createLayer(ReadableMap params, Promise promise) {
        android.util.Log.d("WeatherOverlay", "createLayer called with params: " + params.toString());
        try {
            if (!Utils.rMapHasKey(params, "nativeNodeHandle")) {
                Utils.promiseReject(promise, "Undefined nativeNodeHandle");
                return;
            }

            MapView mapView = Utils.getMapView(
                getReactApplicationContext(),
                params.getInt("nativeNodeHandle")
            );
            if (null == mapView) {
                Utils.promiseReject(promise, "Unable to find mapView");
                return;
            }

            // Get params, assign defaults.
            Map<String, Object> defaults = getTypedExportedConstants();
            String dataUrl = Utils.rMapHasKey(params, "dataUrl")
                ? params.getString("dataUrl") : (String) defaults.get("dataUrl");
            String parameter = Utils.rMapHasKey(params, "parameter")
                ? params.getString("parameter") : (String) defaults.get("parameter");
            int timeIndex = Utils.rMapHasKey(params, "timeIndex")
                ? params.getInt("timeIndex") : (int) defaults.get("timeIndex");
            String colorMap = Utils.rMapHasKey(params, "colorMap")
                ? params.getString("colorMap") : (String) defaults.get("colorMap");
            double opacity = Utils.rMapHasKey(params, "opacity")
                ? params.getDouble("opacity") : (double) defaults.get("opacity");
            int zoomMin = Utils.rMapHasKey(params, "zoomMin")
                ? params.getInt("zoomMin") : (int) defaults.get("zoomMin");
            int zoomMax = Utils.rMapHasKey(params, "zoomMax")
                ? params.getInt("zoomMax") : (int) defaults.get("zoomMax");

            // Load in the background, then continue on this thread.
            ExecutorService executor = WeatherGridLoader.isRemote(dataUrl)
                ? remoteExecutor : localExecutor;
            executor.execute(() -> {
                try {
                    WeatherGridData gridData = gridLoader.load(dataUrl, timeIndex);
                    WeatherTileSource tileSource = new WeatherTileSource(
                        zoomMin, zoomMax, gridData, parameter, timeIndex, colorMap
                    );
                    getReactApplicationContext().runOnNativeModulesQueueThread(
                        () -> addLayer(tileSource, (float) opacity, params, promise)
                    );
                } catch (Exception | OutOfMemoryError e) {
                    e.printStackTrace();
                    Utils.promiseReject(promise,
                        "Failed to load weather data from " + dataUrl + ": " + e);
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
            Utils.promiseReject(promise, e.getMessage());
        }
    }

    private void addLayer(
        WeatherTileSource tileSource, float opacity, ReadableMap params, Promise promise
    ) {
        try {
            // The map may be gone since the loading started.
            MapView mapView = Utils.getMapView(
                getReactApplicationContext(),
                params.getInt("nativeNodeHandle")
            );
            if (null == mapView) {
                Utils.promiseReject(promise, "Unable to find mapView");
                return;
            }

            // Create the bitmap tile layer.
            WeatherTileLayer layer = new WeatherTileLayer(
                mapView.map(), tileSource, opacity
            );

            // Add to map via the async helper.
            layerHelper.addLayerAsync(layer, params)
                .thenAccept(uid -> {
                    // Clear the map to trigger tile loading for the new layer.
                    mapView.map().clearMap();
                    promise.resolve(uid);
                })
                .exceptionally(throwable -> {
                    Utils.promiseReject(promise,
                        "Unable to add layer: " + throwable.getMessage());
                    return null;
                });

        } catch (Exception e) {
            e.printStackTrace();
            Utils.promiseReject(promise, e.getMessage());
        }
    }

    @ReactMethod
    public void removeLayer(ReadableMap params, Promise promise) {
        layerHelper.removeLayerAsync(params)
            .thenRun(() -> {
                if (Utils.rMapHasKey(params, "uuid")) {
                    promise.resolve(params.getString("uuid"));
                } else {
                    promise.resolve("");
                }
            })
            .exceptionally(t -> {
                Utils.promiseReject(promise, t.getMessage());
                return null;
            });
    }

    @ReactMethod
    public void updateEnabledZoomMinMax(ReadableMap params, Promise promise) {
        try {
            if (!Utils.rMapHasKey(params, "uuid")
                || !Utils.rMapHasKey(params, "nativeNodeHandle")) {
                Utils.promiseReject(promise, "Undefined uuid or nativeNodeHandle");
                return;
            }
            zoomBoundsHelper.updateEnabledZoomMinMax(params, promise);
        } catch (Exception e) {
            e.printStackTrace();
            Utils.promiseReject(promise, e.getMessage());
        }
    }

    @ReactMethod
    public void setOpacity(ReadableMap params, Promise promise) {
        try {
            if (!Utils.rMapHasKey(params, "uuid")
                || !Utils.rMapHasKey(params, "nativeNodeHandle")) {
                Utils.promiseReject(promise, "Undefined uuid or nativeNodeHandle");
                return;
            }

            MapView mapView = Utils.getMapView(
                getReactApplicationContext(),
                params.getInt("nativeNodeHandle")
            );
            if (null == mapView) {
                Utils.promiseReject(promise, "Unable to find mapView");
                return;
            }

            double opacity = Utils.rMapHasKey(params, "opacity")
                ? params.getDouble("opacity")
                : (double) getTypedExportedConstants().get("opacity");

            // Route through the UI thread — BitmapTileLayer.setBitmapAlpha
            // triggers a map redraw and must not be called from the bridge
            // thread (consistent with the core library's threading model).
            com.facebook.react.bridge.UiThreadUtil.runOnUiThread(() -> {
                try {
                    BitmapTileLayer layer = (BitmapTileLayer) layerHelper
                        .getLayers(params.getInt("nativeNodeHandle"))
                        .get(params.getString("uuid"));

                    if (null == layer) {
                        Utils.promiseReject(promise, "Unable to find layer");
                        return;
                    }

                    layer.setBitmapAlpha((float) opacity, true);
                    promise.resolve(params.getString("uuid"));
                } catch (Exception e) {
                    Utils.promiseReject(promise, e.getMessage());
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
            Utils.promiseReject(promise, e.getMessage());
        }
    }

    /**
     * Resolves with the value and its unit. The value is null where the grid has
     * no data. Resolves with null if the layer is not on the map (any more).
     */
    @ReactMethod
    public void getValueAt(ReadableMap params, Promise promise) {
        try {
            if (!Utils.rMapHasKey(params, "uuid")
                || !Utils.rMapHasKey(params, "nativeNodeHandle")) {
                Utils.promiseReject(promise, "Undefined uuid or nativeNodeHandle");
                return;
            }
            if (!Utils.rMapHasKey(params, "lng") || !Utils.rMapHasKey(params, "lat")) {
                Utils.promiseReject(promise, "Undefined lng or lat");
                return;
            }

            // Safe on this thread: the layers are in a concurrent map, and the
            // grid is immutable.
            Layer layer = LayerHelper.getLayer(
                params.getInt("nativeNodeHandle"), params.getString("uuid")
            );
            if (!(layer instanceof WeatherTileLayer)) {
                promise.resolve(null);
                return;
            }

            WeatherGridData grid = ((WeatherTileLayer) layer).getGridData();
            float value = grid.getValueAt(params.getDouble("lat"), params.getDouble("lng"));

            WritableMap result = Arguments.createMap();
            if (Float.isNaN(value)) {
                result.putNull("value");
            } else {
                result.putDouble("value", value);
            }
            result.putString("unit", grid.unit);
            promise.resolve(result);

        } catch (Exception e) {
            e.printStackTrace();
            Utils.promiseReject(promise, e.getMessage());
        }
    }

    @ReactMethod
    public void setTimeIndex(ReadableMap params, Promise promise) {
        try {
            if (!Utils.rMapHasKey(params, "uuid")
                || !Utils.rMapHasKey(params, "nativeNodeHandle")) {
                Utils.promiseReject(promise, "Undefined uuid or nativeNodeHandle");
                return;
            }

            // Time index changes are handled by the JS side via the
            // remove+create pattern in WeatherOverlay's recreate useEffect
            // (timeIndex is in its dependency array). The recreate path gets
            // the other time step, usually from memory, and creates a new
            // WeatherTileSource. This method exists for API symmetry
            // and future in-place interpolation support.
            promise.resolve(params.getString("uuid"));

        } catch (Exception e) {
            e.printStackTrace();
            Utils.promiseReject(promise, e.getMessage());
        }
    }
}
