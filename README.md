# react-native-mapsforge-vtm-ext-grib

Weather GRIB overlay extension for [`react-native-mapsforge-vtm`](https://github.com/jhotadhari/react-native-mapsforge-vtm).
Renders gridded weather data (wind, temperature, pressure, precipitation, waves) as colored overlays on offline vector maps.

**Android only** — matches the platform scope of the parent library.

## Quick Start

```tsx
import { MapContainer, LayerMapsforge } from 'react-native-mapsforge-vtm';
import { WeatherOverlay } from 'react-native-mapsforge-vtm-ext-grib';

<MapContainer>
  <LayerMapsforge mapFile="/sdcard/maps/germany.map" />
  <WeatherOverlay
    dataUrl="https://weather.example.com/forecast.json"
    parameter="WIND"
    timeIndex={0}
    colorMap="wind"
    opacity={0.7}
  />
</MapContainer>
```

## Features

- Colored grid overlay from pre-processed JSON weather data, from a URL or from a file on the device
- 6 built-in color ramps: `temperature`, `wind`, `pressure`, `rainfall`, `waves`, `grayscale`
- Per-pixel bilinear interpolation from the source grid
- Zoom-level bounds (`zoomMin`/`zoomMax`, `enabledZoomMin`/`enabledZoomMax`)
- Layer opacity control
- Time step selection
- The value at a point, for example at a tap

## Value at a point

A `ref` on `<WeatherOverlay>` reads the value at a place:

```tsx
import { WeatherOverlay, type WeatherOverlayRef } from 'react-native-mapsforge-vtm-ext-grib';

const windRef = useRef<WeatherOverlayRef>(null);

<MapContainer
  onTap={async ({ nativeEvent: { lng, lat } }) => {
    const wind = await windRef.current?.getValueAt(lng, lat);
    // { value: 3.4, unit: 'm/s' }
  }}
>
  <WeatherOverlay ref={windRef} dataUrl="https://weather.example.com/wind.json" />
</MapContainer>
```

- `value` is interpolated between the grid points, like the colors, and not rounded. It is `null` where there is no
  data: outside the grid, or next to a missing value.
- The result is `null` instead of an object while there is no layer: the data is still loading, it failed to load, or
  the layer is being recreated because a prop such as `timeIndex` or `dataUrl` changed.
- A layer has one parameter. For several, give each layer its own `ref` and ask all of them.

## JSON Data Format

`dataUrl` is one of:

- a URL: `https://…` or `http://…`
- a file on the device: an absolute path (`/…`), `file://…` or `content://…`. The app needs access to it.

All time steps are kept in memory after the first load, up to 32 MB. A file that was replaced is read again when the
layer is created the next time. URLs and `content://` are not checked for changes.

The `parameter` prop is only a label, it doesn't select data.

`dataUrl` should point to a JSON file with this structure:

```json
{
  "parameter": "WIND",
  "unit": "m/s",
  "timeSteps": [
    {
      "validTime": "2026-07-03T00:00:00Z",
      "minLat": 47.0,
      "maxLat": 55.0,
      "minLng": 5.0,
      "maxLng": 16.0,
      "ni": 44,
      "nj": 32,
      "values": [0.5, 1.2, null, 3.1, ...]
    }
  ]
}
```

- `values` is a row-major array of length `ni * nj`. `null` entries represent missing data (rendered as transparent).
- `ni`: number of grid points in the longitude direction.
- `nj`: number of grid points in the latitude direction.

Use [`@weacast/grib2json`](https://www.npmjs.com/package/@weacast/grib2json) for server-side GRIB→JSON conversion.

## Installation

```sh
yarn add react-native-mapsforge-vtm-ext-grib
```

This library has a **peer dependency** on `react-native-mapsforge-vtm` and `react-native-reanimated`.

## Example app

```sh
# Clone and install:
git clone https://github.com/jhotadhari/react-native-mapsforge-vtm-ext-grib
cd react-native-mapsforge-vtm-ext-grib
yarn install

# Build the library (again after every change in src/), then the example on a connected device:
yarn prepare
yarn example android

# The example shows sample data from a file. To try a URL, serve the same data:
adb reverse tcp:8000 tcp:8000
cd example/data && python3 -m http.server 8000
```

## Documentation

- [Extending react-native-mapsforge-vtm](https://github.com/jhotadhari/react-native-mapsforge-vtm/blob/main/docs/advanced/extending.md) — extension architecture guide
- [ext-plan skill](https://github.com/jhotadhari/react-native-mapsforge-vtm/blob/main/.claude/skills/ext-plan.md) — interactive scaffolding command

## Architecture

`WeatherOverlay` creates a custom vtm `TileSource` (`WeatherTileSource`) that renders weather grid data into bitmap tiles on demand. The tile source is backed by a `BitmapTileLayer` — the same layer type used for OSM raster tiles and hillshading in the parent library.

```
WeatherGridData (in-memory)
    → WeatherTileSource (extends TileSource)
        → WeatherTileDataSource (implements ITileDataSource)
            → query() → bitmap → setTileImage()
                → BitmapTileLayer
```

## Roadmap

Planned: time animation, wind barbs, isobars and particles.

## License

MIT
