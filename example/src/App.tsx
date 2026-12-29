import { useRef, useState } from 'react';
import {
	Pressable,
	StyleSheet,
	Text,
	useWindowDimensions,
	View,
} from 'react-native';
import {
	LayerBitmapTile,
	LayerScalebar,
	MapContainer,
	type MapContainerProps,
} from 'react-native-mapsforge-vtm';
import {
	WeatherOverlay,
	type WeatherOverlayRef,
} from 'react-native-mapsforge-vtm-ext-grib';

/**
 * Weather overlay example.
 *
 * Shows the sample data from a file. A tap on the map shows the value at that
 * place, "no data" outside the grid. A tap on the box in the corner switches
 * to the same data from a URL. For that, serve it on your computer:
 *   cd example/data && python3 -m http.server 8000
 * and forward the port to a physical device:
 *   adb reverse tcp:8000 tcp:8000
 * (or use your machine's IP / 10.0.2.2 for the Android emulator host loopback).
 */
// MainApplication.kt copies the sample data there.
const DATA_FILE =
	'/data/data/com.jhotadhari.reactnative.mapsforge.vtm.ext.grib.example/files/sample-wind.json';
// const DATA_URL = 'http://10.0.2.2:8000/sample-wind.json';	// emulator
const DATA_URL = 'http://127.0.0.1:8000/sample-wind.json'; // physical device via adb reverse

// Central Germany — the sample wind data covers 48-54°N, 6-14°E
const defaultCenter: [number, number] = [10, 51];

export default function App() {
	const { width, height } = useWindowDimensions();
	const [isFile, setIsFile] = useState(true);
	const weatherRef = useRef<WeatherOverlayRef>(null);
	const [valueText, setValueText] = useState('Tap on the map for a value');

	const showValue: MapContainerProps['onTap'] = async ({ nativeEvent }) => {
		const { lng, lat } = nativeEvent;
		const place = `${lat.toFixed(2)}, ${lng.toFixed(2)}`;
		try {
			const result = await weatherRef.current?.getValueAt(lng, lat);
			if (!result) {
				setValueText(`${place}: not loaded`);
			} else if (result.value === null) {
				setValueText(`${place}: no data`);
			} else {
				setValueText(
					`${place}: ${result.value.toFixed(1)} ${result.unit}`
				);
			}
		} catch (err) {
			console.warn('getValueAt error:', err);
		}
	};

	return (
		<View style={styles.container}>
			<MapContainer
				width={width}
				height={height}
				center={defaultCenter}
				zoomLevel={6}
				onTap={showValue}
			>
				<LayerBitmapTile />
				<WeatherOverlay
					ref={weatherRef}
					dataUrl={isFile ? DATA_FILE : DATA_URL}
					parameter="WIND"
					timeIndex={0}
					colorMap="wind"
					opacity={0.7}
					onError={(err) => {
						console.warn(
							'WeatherOverlay error:',
							err?.userInfo?.errorMsg ?? err
						);
					}}
				/>
				<LayerScalebar />
			</MapContainer>

			<Pressable
				style={styles.overlay}
				onPress={() => setIsFile((value) => !value)}
			>
				<Text style={styles.text}>WIND @ surface</Text>
				<Text style={styles.value}>{valueText}</Text>
				<Text style={styles.hint}>
					{isFile ? 'From a file' : 'From a URL (needs a server)'},
					tap to switch
				</Text>
			</Pressable>
		</View>
	);
}

const styles = StyleSheet.create({
	container: {
		flex: 1,
		backgroundColor: '#1a1a1a',
	},
	overlay: {
		position: 'absolute',
		top: 16,
		left: 16,
		backgroundColor: 'rgba(0,0,0,0.65)',
		paddingHorizontal: 12,
		paddingVertical: 8,
		borderRadius: 6,
	},
	text: {
		color: '#fff',
		fontSize: 14,
		fontWeight: '600',
	},
	value: {
		color: '#fff',
		fontSize: 14,
		marginTop: 4,
	},
	hint: {
		color: '#aaa',
		fontSize: 10,
		marginTop: 4,
	},
});
