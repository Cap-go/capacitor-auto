import type { PluginListenerHandle } from '@capacitor/core';

export type AutoPlatform = 'ios' | 'android' | 'web';

export type AutoPayloadValue =
  | null
  | boolean
  | number
  | string
  | AutoPayloadValue[]
  | { [key: string]: AutoPayloadValue };

export interface AutoPayload {
  [key: string]: AutoPayloadValue;
}

export interface PluginVersionResult {
  /**
   * Version identifier returned by the platform implementation.
   */
  version: string;
}

export interface AutoAvailability {
  /**
   * Whether the current platform ships a native car integration.
   */
  available: boolean;

  /**
   * Whether a car host is currently connected to this app.
   */
  connected: boolean;

  /**
   * Platform that answered the request.
   */
  platform: AutoPlatform;
}

export interface AutoTemplateItem {
  /**
   * Stable action id sent back in the `carAction` event when the row is selected.
   */
  id: string;

  /**
   * Primary row text.
   */
  title: string;

  /**
   * Optional secondary row text.
   */
  subtitle?: string;

  /**
   * Optional value returned with the `carAction` event.
   */
  payload?: AutoPayload;

  /**
   * Whether the row can be selected.
   *
   * @default true
   */
  enabled?: boolean;
}

export interface AutoTemplateSection {
  /**
   * Optional section title. Supported by CarPlay; Android Auto currently flattens sections.
   */
  header?: string;

  /**
   * Rows to render in this section.
   */
  items: AutoTemplateItem[];
}

export interface AutoTemplateOptions {
  /**
   * Title shown at the top of the car template.
   */
  title: string;

  /**
   * Sections and rows to show in the car UI.
   */
  sections: AutoTemplateSection[];

  /**
   * Text shown when there are no rows.
   */
  emptyText?: string;
}

export interface AutoTabDefinition {
  /**
   * Stable tab id emitted in `carAction` when the tab is selected.
   */
  id: string;

  /**
   * Tab label shown in the car tab bar.
   */
  title: string;

  /**
   * Optional icon hint. CarPlay uses an SF Symbol name when available.
   * Android Auto falls back to the app icon when the icon hint is missing or unknown.
   */
  icon?: string;

  /**
   * List template rendered when this tab is active.
   */
  template: AutoTemplateOptions;
}

export interface AutoTabTemplateOptions {
  /**
   * Tabs to render in the car tab bar.
   */
  tabs: AutoTabDefinition[];

  /**
   * Tab id to show first. Defaults to the first tab in `tabs`.
   */
  activeTabId?: string;
}

export type AutoAlertActionStyle = 'default' | 'cancel' | 'destructive';

export interface AutoAlertAction {
  /**
   * Stable action id emitted in `carAction` when the button is tapped.
   */
  id: string;

  /**
   * Button label shown in the car alert.
   */
  title: string;

  /**
   * CarPlay alert button style.
   *
   * @default 'default'
   */
  style?: AutoAlertActionStyle;
}

export interface AutoAlertOptions {
  /**
   * Application-defined alert id included in action payloads.
   */
  id: string;

  /**
   * Primary alert title.
   */
  title: string;

  /**
   * Optional supporting message shown under the title.
   */
  message?: string;

  /**
   * Driver-safe alert buttons.
   */
  actions: AutoAlertAction[];
}

export interface AutoMessageOptions {
  /**
   * Application-defined message type.
   */
  type: string;

  /**
   * Optional application-defined payload.
   */
  payload?: AutoPayload;
}

export interface AutoStateKeyOptions {
  /**
   * Application-defined state key.
   */
  key: string;
}

export interface AutoStateOptions {
  /**
   * Application-defined state key.
   */
  key: string;

  /**
   * JSON object to make available to native car code.
   */
  value: AutoPayload;
}

export interface AutoStateResult {
  /**
   * Application-defined state key.
   */
  key: string;

  /**
   * Current JSON value for the requested key. Omitted when the key has no value.
   */
  value?: AutoPayload;
}

export interface AutoConnectionChangedEvent {
  connected: boolean;
  platform: AutoPlatform;
}

export interface AutoActionEvent {
  id: string;
  title?: string;
  payload?: AutoPayload;
  platform: AutoPlatform;
}

export interface AutoMessageEvent {
  type: string;
  payload?: AutoPayload;
  platform: AutoPlatform;
}

export interface AutoStateChangedEvent {
  /**
   * Application-defined state key.
   */
  key: string;

  /**
   * Current JSON value for the updated key. Omitted when the key has no value.
   */
  value?: AutoPayload;

  /**
   * Platform that emitted the state update.
   */
  platform: AutoPlatform;

  /**
   * Whether the update came from transient in-memory state instead of persisted state.
   */
  transient: boolean;
}

export interface AutoPlugin {
  /**
   * Returns whether the current platform supports this plugin and whether a car is connected.
   */
  isAvailable(): Promise<AutoAvailability>;

  /**
   * Sets the root car template. Use this to push phone app state to the car display.
   */
  setRootTemplate(options: AutoTemplateOptions): Promise<void>;

  /**
   * Sets a tab bar root template for CarPlay and Android Auto (car API level 6+).
   */
  setTabTemplate(options: AutoTabTemplateOptions): Promise<void>;

  /**
   * Presents a driver-safe alert on the car display.
   */
  presentAlert(options: AutoAlertOptions): Promise<void>;

  /**
   * Dismisses the alert currently shown on the car display.
   */
  dismissAlert(): Promise<void>;

  /**
   * Persists a JSON state slice that native Android Auto and CarPlay code can read even when the
   * Capacitor WebView is not alive.
   */
  setState(options: AutoStateOptions): Promise<void>;

  /**
   * Reads a persisted JSON state slice.
   */
  getState(options: AutoStateKeyOptions): Promise<AutoStateResult>;

  /**
   * Removes a persisted JSON state slice.
   */
  removeState(options: AutoStateKeyOptions): Promise<void>;

  /**
   * Stores a process-local JSON state slice and emits the same `stateChanged` event.
   */
  setTransientState(options: AutoStateOptions): Promise<void>;

  /**
   * Reads a process-local JSON state slice.
   */
  getTransientState(options: AutoStateKeyOptions): Promise<AutoStateResult>;

  /**
   * Sends an application-defined message to the native car bridge.
   */
  sendMessage(options: AutoMessageOptions): Promise<void>;

  /**
   * Returns the platform implementation version marker.
   */
  getPluginVersion(): Promise<PluginVersionResult>;

  /**
   * Fired when the car host connects or disconnects.
   */
  addListener(
    eventName: 'connectionChanged',
    listenerFunc: (event: AutoConnectionChangedEvent) => void,
  ): Promise<PluginListenerHandle>;

  /**
   * Fired when the user selects an action row in the car UI.
   */
  addListener(eventName: 'carAction', listenerFunc: (event: AutoActionEvent) => void): Promise<PluginListenerHandle>;

  /**
   * Fired for application-defined native car bridge messages.
   */
  addListener(
    eventName: 'messageReceived',
    listenerFunc: (event: AutoMessageEvent) => void,
  ): Promise<PluginListenerHandle>;

  /**
   * Fired when a persisted or transient state value changes.
   */
  addListener(
    eventName: 'stateChanged',
    listenerFunc: (event: AutoStateChangedEvent) => void,
  ): Promise<PluginListenerHandle>;

  removeAllListeners(): Promise<void>;
}
