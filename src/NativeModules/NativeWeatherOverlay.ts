import type { Ref } from 'react';
import type { TurboModule } from 'react-native';
import { TurboModuleRegistry } from 'react-native';
import type { Double, Int32 } from 'react-native/Libraries/Types/CodegenTypes';
import type { ErrorBase, ResponseBase, WeatherOverlayRef } from '../types';

export interface ModuleParams {
	dataUrl?: string;
	parameter?: string;
	timeIndex?: Int32;
	colorMap?: string;
	opacity?: Double;
	zoomMin?: Int32;
	zoomMax?: Int32;
	enabledZoomMin?: Int32;
	enabledZoomMax?: Int32;
}

interface CreateLayerParams extends ModuleParams {
	nativeNodeHandle?: Int32;
}

interface RemoveLayerParams {
	nativeNodeHandle: Int32;
	uuid: string;
}

interface UpdateEnabledZoomMinMaxParams {
	nativeNodeHandle: Int32;
	uuid: string;
	enabledZoomMin?: Int32;
	enabledZoomMax?: Int32;
}

interface SetOpacityParams {
	nativeNodeHandle: Int32;
	uuid: string;
	opacity?: Double;
}

interface SetTimeIndexParams {
	nativeNodeHandle: Int32;
	uuid: string;
	timeIndex: Int32;
}

interface GetValueAtParams {
	nativeNodeHandle: Int32;
	uuid: string;
	lng: Double;
	lat: Double;
}

// Same as WeatherValue in types.ts: codegen can't follow imports.
interface GetValueAtResponse {
	value: Double | null;
	unit: string;
}

export type WeatherOverlayProps = {
	/** To read values, see `WeatherOverlayRef`. */
	ref?: Ref<WeatherOverlayRef>;
	/**
	 * Where the JSON weather grid comes from: a URL (`http://`, `https://`), or a
	 * file on the device (absolute path, `file://` or `content://`).
	 */
	dataUrl?: string;
	/** Only a label. It doesn't select data: a file has one parameter. */
	parameter?: string;
	timeIndex?: number;
	colorMap?: string;
	opacity?: number;
	zoomMin?: number;
	zoomMax?: number;
	enabledZoomMin?: number;
	enabledZoomMax?: number;
	onCreate?: null | ((result: ResponseBase) => void);
	onRemove?: null | ((result: ResponseBase) => void);
	onChange?: null | ((result: ResponseBase) => void);
	onError?: null | ((err: ErrorBase) => void);
};

export interface Spec extends TurboModule {
	getConstants(): ModuleParams;
	createLayer(params: CreateLayerParams): Promise<string>;
	removeLayer(params: RemoveLayerParams): Promise<string>;
	updateEnabledZoomMinMax(
		params: UpdateEnabledZoomMinMaxParams
	): Promise<string>;
	setOpacity(params: SetOpacityParams): Promise<string>;
	setTimeIndex(params: SetTimeIndexParams): Promise<string>;
	getValueAt(params: GetValueAtParams): Promise<GetValueAtResponse | null>;
}

export default TurboModuleRegistry.getEnforcing<Spec>('WeatherOverlay');
