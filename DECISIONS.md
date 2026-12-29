# Decisions

- **Tiles first.** The overlay is drawn as bitmap tiles, like hillshading in the parent library.
  A custom vtm layer may replace this later; the API of `<WeatherOverlay>` stays the same.
- **Rendering only.** The library takes processed grids. It doesn't parse GRIB, download or
  manage files, and it has no controls. That is up to the app.
- **Wind particles won't be React Native views.** Too slow beyond a few hundred, and no trails.
