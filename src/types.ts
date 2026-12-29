/**
 * Base types shared across the ext-grib library.
 *
 * Mirrors the pattern from react-native-mapsforge-vtm's types.ts.
 */

export interface ResponseBase {
	uuid: string;
	nativeNodeHandle: number;
}

export interface ErrorBase {
	userInfo?: {
		errorMsg?: string;
	};
}

/**
 * Represents one time step of gridded weather data.
 * This is the format produced by server-side GRIB to JSON conversion.
 */
export interface WeatherGrid {
	/** UTC ISO timestamp e.g. "2026-07-03T00:00:00Z" */
	validTime: string;
	/** Minimum latitude of the grid (southern edge) */
	minLat: number;
	/** Maximum latitude of the grid (northern edge) */
	maxLat: number;
	/** Minimum longitude of the grid (western edge) */
	minLng: number;
	/** Maximum longitude of the grid (eastern edge) */
	maxLng: number;
	/** Number of grid points in the longitude direction */
	ni: number;
	/** Number of grid points in the latitude direction */
	nj: number;
	/** Row-major grid values, length = ni * nj. Missing values are NaN. */
	values: number[];
}

/**
 * Metadata for a weather data source (returned after loading).
 */
export interface WeatherMetadata {
	parameter: string;
	levelType?: string;
	unit: string;
	timeSteps: WeatherGrid[];
}

/**
 * The value of a weather layer at one place.
 */
export interface WeatherValue {
	/**
	 * Interpolated between the surrounding grid points. `null` = no data:
	 * outside the grid, or next to a missing value.
	 */
	value: number | null;
	/** The unit from the weather data, e.g. "m/s". Empty if it has none. */
	unit: string;
}

/**
 * What a `ref` on `<WeatherOverlay>` gives access to.
 */
export interface WeatherOverlayRef {
	/**
	 * Reads the value of the time step that is on the map, also where the layer
	 * is hidden because of the zoom level.
	 *
	 * Resolves with `null` while there is no layer: the data is still loading,
	 * it failed to load, or the layer is being recreated because a prop such as
	 * `timeIndex` or `dataUrl` changed.
	 */
	getValueAt(lng: number, lat: number): Promise<WeatherValue | null>;
}

/**
 * Built-in color ramp identifiers.
 */
export type ColorMapName =
	'temperature' | 'wind' | 'pressure' | 'rainfall' | 'waves' | 'grayscale';
