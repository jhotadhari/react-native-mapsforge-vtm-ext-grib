# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/)
and this project adheres to [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added

- **Value at a point** — a `ref` on `<WeatherOverlay>` has `getValueAt(lng, lat)`, which returns the
  value and its unit.
- **Weather data from a file** — `dataUrl` also takes an absolute path, `file://` or `content://`.

### Changed

- **Loading no longer blocks other native modules** — weather data is read in the background.
- **A file is read once for all its time steps**, not again for each of them. Up to 32 MB of
  grids stay in memory.
- **A time step with fewer `values` than `ni * nj` is reported** through `onError`.
- **`react-native-mapsforge-vtm` peer dependency bumped to `^0.11.0`** (breaking).

### Fixed

- **A new `dataUrl` after a failed load, or while loading, is no longer ignored.** The same goes
  for the other props that need a new layer, such as `timeIndex`.
- **Clearing `dataUrl` while loading** no longer leaves a layer on the map.
- **An inline `onError` no longer recreates the layer** on every render.
- **vtm is no longer bundled** — the extension brought its own vtm 0.29.0 into the
  app, next to the version of `react-native-mapsforge-vtm`. It now only compiles
  against vtm and uses the parent's version at runtime.
- **`yarn install` in a fresh checkout** — the `postinstall` script failed when
  `node_modules/react-native-mapsforge-vtm` did not exist yet.

## [0.2.0] - 2026-09-24

### Changed

- **Scene-based layer ordering** — migrated from `useLayerOrder` to the parent's scene-model
  hooks (`useLayerAnchor({ kind: 'layer' })` + `useSceneUuidBinding`). Layer z-order is now
  derived from React tree order; the component renders a `VtmAnchorView` instead of `null`.
- **`react-native-mapsforge-vtm` peer dependency bumped to `^0.9.0`** (breaking — the scene-model
  release). The example app consumes the published `^0.9.0` instead of a local yalc copy.

### Removed

- **`positionIndex` create-time param** — the `createLayer` native call no longer carries a
  `positionIndex`; ordering is applied by the parent's scene (`reorderLayers`).

### Fixed

- **Sample data grid dimensions** — `example/data/sample-wind.json` declared `nj: 24` but only
  contained 384 values; corrected to `nj: 12` (32 × 12) so tile queries no longer index out of
  bounds.

[Unreleased]: https://github.com/jhotadhari/react-native-mapsforge-vtm-ext-grib/compare/v0.2.0...HEAD
[0.2.0]: https://github.com/jhotadhari/react-native-mapsforge-vtm-ext-grib/releases/tag/v0.2.0
