/**
 * External dependencies
 */
import { useContext, useEffect, useImperativeHandle, useRef } from 'react';

/**
 * Internal dependencies
 */
import WeatherOverlayModule, {
	type WeatherOverlayProps,
} from '../NativeModules/NativeWeatherOverlay';
import type { ErrorBase } from '../types';
import reportNativeError from '../reportNativeError';

/**
 * Peer dependencies (from react-native-mapsforge-vtm)
 */
import {
	MapHandleContext,
	useLayerAnchor,
	useSceneUuidBinding,
	useNativeLayerLifecycle,
} from 'react-native-mapsforge-vtm';

const WeatherOverlay = ({
	ref,
	dataUrl,
	parameter,
	timeIndex,
	colorMap,
	opacity,
	zoomMin,
	zoomMax,
	enabledZoomMin,
	enabledZoomMax,
	onCreate,
	onRemove,
	onChange,
	onError,
}: WeatherOverlayProps) => {
	const { nativeNodeHandle } = useContext(MapHandleContext);

	const { uid: anchorUid, element: anchorElement } = useLayerAnchor({
		kind: 'layer',
	});

	const { uuid, triggerCreate, triggerRemove } = useNativeLayerLifecycle({
		enabled: !!nativeNodeHandle && !!dataUrl,
		create: ({ triggerOnCreate, triggerOnChange }) => {
			if (!nativeNodeHandle) {
				return Promise.reject<string>({
					userInfo: { errorMsg: 'Missing nativeNodeHandle' },
				} as ErrorBase);
			}
			return WeatherOverlayModule.createLayer({
				nativeNodeHandle,
				...(dataUrl && { dataUrl }),
				...(parameter && { parameter }),
				...(timeIndex != null && { timeIndex: Math.round(timeIndex) }),
				...(colorMap && { colorMap }),
				...(opacity != null && { opacity }),
				...(zoomMin != null && { zoomMin: Math.round(zoomMin) }),
				...(zoomMax != null && { zoomMax: Math.round(zoomMax) }),
				...(enabledZoomMin != null && {
					enabledZoomMin: Math.round(enabledZoomMin),
				}),
				...(enabledZoomMax != null && {
					enabledZoomMax: Math.round(enabledZoomMax),
				}),
			}).then((newUuid) => {
				triggerOnCreate && onCreate
					? onCreate({ nativeNodeHandle, uuid: newUuid })
					: null;
				triggerOnChange && onChange
					? onChange({ nativeNodeHandle, uuid: newUuid })
					: null;
				return newUuid;
			});
		},
		remove: (currentUuid, { triggerOnRemove }) => {
			if (!nativeNodeHandle) {
				return Promise.resolve(false);
			}
			return WeatherOverlayModule.removeLayer({
				nativeNodeHandle,
				uuid: currentUuid,
			})
				.then((removedUuid) => {
					triggerOnRemove && onRemove
						? onRemove({ nativeNodeHandle, uuid: removedUuid })
						: null;
					return true;
				})
				.catch((err: ErrorBase) => {
					reportNativeError(err, onError);
					return false;
				});
		},
		onError,
	});

	useSceneUuidBinding(anchorUid, uuid);

	const uuidRef = useRef(uuid);
	uuidRef.current = uuid;
	// Their identity changes with onError. As refs they don't re-run the effect
	// below: with an inline onError, every render would create a new layer, and
	// a failing load could repeat endlessly.
	const triggerRemoveRef = useRef(triggerRemove);
	triggerRemoveRef.current = triggerRemove;
	const triggerCreateRef = useRef(triggerCreate);
	triggerCreateRef.current = triggerCreate;

	useImperativeHandle(
		ref,
		() => ({
			getValueAt: async (lng, lat) =>
				nativeNodeHandle && uuidRef.current
					? WeatherOverlayModule.getValueAt({
							nativeNodeHandle,
							uuid: uuidRef.current,
							lng,
							lat,
						})
					: null,
		}),
		[nativeNodeHandle]
	);

	// Update enabledZoomMin/enabledZoomMax in place.
	useEffect(() => {
		if (nativeNodeHandle && uuid) {
			WeatherOverlayModule.updateEnabledZoomMinMax({
				nativeNodeHandle,
				uuid,
				...(enabledZoomMin != null && {
					enabledZoomMin: Math.round(enabledZoomMin),
				}),
				...(enabledZoomMax != null && {
					enabledZoomMax: Math.round(enabledZoomMax),
				}),
			}).catch((err: ErrorBase) => {
				reportNativeError(err, onError);
			});
		}
	}, [
		enabledZoomMin,
		enabledZoomMax,
		nativeNodeHandle,
		uuid,
		onError,
	]);

	// Update opacity in place.
	useEffect(() => {
		if (nativeNodeHandle && uuid && opacity != null) {
			WeatherOverlayModule.setOpacity({
				nativeNodeHandle,
				uuid,
				opacity,
			}).catch((err: ErrorBase) => {
				reportNativeError(err, onError);
			});
		}
	}, [
		opacity,
		nativeNodeHandle,
		uuid,
		onError,
	]);

	// Recreate on these prop changes (baked into native construction).
	// timeIndex is included here because changing it requires another grid
	// and tile source — same as dataUrl or parameter changes.
	// The first create is done by useNativeLayerLifecycle.
	useEffect(() => {
		if (!dataUrl) {
			return; // See the effect below.
		}
		// false: the last create is still loading, or it failed (e.g. a wrong
		// path). There is nothing to remove then, but the new props still need
		// a layer. If the old create finishes later, the lifecycle discards it.
		const isPendingOrFailed = uuidRef.current === false;
		triggerRemoveRef.current({ triggerOnRemove: false }).then((success) => {
			if (success || isPendingOrFailed) {
				triggerCreateRef.current({
					triggerOnCreate: isPendingOrFailed,
					triggerOnChange: !isPendingOrFailed,
				});
			}
		});
	}, [
		dataUrl,
		parameter,
		timeIndex,
		colorMap,
		zoomMin,
		zoomMax,
	]);

	// Remove the layer when there is no dataUrl any more. Depends on uuid too:
	// a load that was running at that moment still ends with a layer.
	useEffect(() => {
		if (!dataUrl && uuid) {
			triggerRemoveRef.current({ triggerOnRemove: false });
		}
	}, [dataUrl, uuid]);

	return anchorElement;
};

WeatherOverlay.defaults = WeatherOverlayModule.getConstants();

export default WeatherOverlay;
