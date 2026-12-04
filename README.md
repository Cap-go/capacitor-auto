# @capgo/capacitor-auto

Connect your Capacitor app to CarPlay and Android Auto with a small bridge: set the car screen template, share state with native car code and receive car actions in JavaScript.

<a href="https://capgo.app/?ref=plugin_auto"><img src="https://capgo.app/readme-banner.svg?repo=Cap-go/capacitor-auto" alt="Capgo - Build Capacitor apps with AI, ship updates instantly" /></a>

<div align="center">
  <p><b>Capgo</b>: push fixes to your Capacitor users in minutes, build signed iOS and Android apps without a Mac, and roll back in one click.</p>
  <h2><a href="https://capgo.app/register/?ref=plugin_auto">➡️ Get started for free</a></h2>
  <p>14-day unlimited free trial. No credit card required</p>
</div>

> 🤖 **Building with an AI coding agent?** Install [Capgo skills](https://capgo.app/skills/?ref=plugin_auto) so Claude Code, Codex, Cursor, Copilot, or Gemini CLI know how to install and use `@capgo/capacitor-auto` in your Capacitor app: `npx skills add Cap-go/capgo-skills`. Then ask your agent: *"Add @capgo/capacitor-auto to my Capacitor app and wire it up."* [Agent setup guides](https://capgo.app/agents/?ref=plugin_auto) · [Hosted MCP](https://capgo.app/docs/ai/mcp/?ref=plugin_auto)

<p align="center">
  <img src="https://raw.githubusercontent.com/Cap-go/capacitor-auto/main/assets/github-social-preview.png" alt="@capgo/capacitor-auto for Capacitor apps" width="300" />
</p>

## Built and maintained with AI

We build, improve and fix our plugins with heavy use of AI, so issues usually get fixed in under a day and pull requests get feedback the same day. A human still reviews, tests and merges 50+ pull requests daily.

- Most plugin issues get a fix pull request the same day, often within a couple of hours, and are usually resolved in one to two days.
- Every pull request goes through our AI review system, usually within minutes.
- Our AI pre-checks tests, code review, conventions and security, then a human reviews, tests and merges.
- A human, Martin, reviews, tests and merges 50+ pull requests every day.
- In the last 90 days, 95% of plugin issues were resolved.

[Learn more about how we build with AI](https://capgo.app/docs/plugins/ai-engineering/)

## Tab bar and alerts

Use `setTabTemplate()` when your car experience needs top-level tabs across CarPlay (`CPTabBarTemplate`) and Android Auto (`TabTemplate`, car API level 6+). Tab selection arrives in JavaScript through the existing `carAction` event with `payload.kind = "tabSelected"`.

Use `presentAlert()` and `dismissAlert()` for driver-safe confirmations on CarPlay (`CPAlertTemplate`) and Android Auto (`MessageTemplate`). Button taps also emit `carAction` with `payload.kind = "alertAction"`.

```typescript
await Auto.setTabTemplate({
  tabs: [
  {
    id: 'home',
    title: 'Home',
    template: { title: 'Home', sections: [] },
  },
  {
    id: 'favorites',
    title: 'Favorites',
    template: { title: 'Favorites', sections: [] },
  },
  ],
});

await Auto.presentAlert({
  id: 'confirm-action',
  title: 'Confirm action',
  message: 'Do you want to proceed?',
  actions: [
    { id: 'confirm', title: 'Confirm', style: 'default' },
    { id: 'cancel', title: 'Cancel', style: 'cancel' },
  ],
});
```

## Key features

- **Car templates**: `setRootTemplate()` sets the root CarPlay or Android Auto template.
- **Tab bar and alerts**: `setTabTemplate()`, `presentAlert()` and `dismissAlert()` for multi-section car UIs and confirmations.
- **Shared state**: `setState()`, `getState()` and `removeState()` persist JSON state that native car code can read, even when the WebView is not running.
- **Transient state**: `setTransientState()` and `getTransientState()` share process-local state and emit `stateChanged`.
- **Messages and actions**: `sendMessage()` plus `carAction`, `messageReceived` and `connectionChanged` events.
- **Connection check**: `isAvailable()` reports platform support and whether a car is connected.
- **Platforms**: iOS and Android. iOS uses the CarPlay framework, Android uses `androidx.car.app`. On web only the state and message helpers work.

## Install

You can use our AI-Assisted Setup to install the plugin. Add the Capgo skills to your AI tool using the following command:

```bash
npx skills add https://github.com/cap-go/capacitor-skills --skill capacitor-plugins
```

Then use the following prompt:

```text
Use the `capacitor-plugins` skill from `cap-go/capacitor-skills` to install the `@capgo/capacitor-auto` plugin in my project.
```

If you prefer Manual Setup, install the plugin by running the following commands and follow the platform-specific instructions below:

```bash
npm install @capgo/capacitor-auto
npx cap sync
```

## What it does

- Sends a simple list template from the phone app to the car display.
- Emits `carAction` events when the driver selects a car UI row.
- Emits connection events when the car host connects or disconnects.
- Persists a small JSON state slice that native car code can read when the Capacitor app is not running.
- Provides native entry points for CarPlay and Android Auto templated apps.

## What it does not do

- It does not mirror a Capacitor WebView into the car display.
- It does not bypass Apple CarPlay entitlements, Google Play car app review, or driver-distraction template rules.
- It does not replace category-specific media, navigation, messaging, or calling APIs.

## Usage

```typescript
import { Auto } from '@capgo/capacitor-auto';

await Auto.setRootTemplate({
  title: 'Garage',
  sections: [
    {
      header: 'Doors',
      items: [
        {
          id: 'open-main-door',
          title: 'Open main door',
          subtitle: 'Tap to send the action to the phone app',
          payload: { doorId: 'main' },
        },
      ],
    },
  ],
});

await Auto.addListener('connectionChanged', (event) => {
  console.log('Car connected:', event.connected, event.platform);
});

await Auto.addListener('carAction', async (event) => {
  if (event.id === 'open-main-door') {
    await openGarageDoor(event.payload?.doorId);
  }
});
```

## Shared car state

Android Auto and CarPlay can start without the Capacitor WebView. Keep the car experience independent by writing the state it needs into the plugin store whenever the phone app has fresh data.

```typescript
await Auto.setState({
  key: 'navigation',
  value: {
    routeId: 'morning-commute',
    remainingDistanceMeters: 4200,
    instruction: 'Turn right in 300 meters',
  },
});

await Auto.addListener('stateChanged', (event) => {
  if (event.key === 'navigation') {
    console.log('Navigation state updated:', event.value);
  }
});
```

Native Android Auto or CarPlay code can read the same store directly through `AutoStore.get(context)` on Android and `AutoStore.shared` on iOS. The plugin also persists the last root template set with `setRootTemplate`, so a cold car session can render the most recent template before the web app wakes up.

## iOS setup

CarPlay apps require Apple approval for the matching CarPlay entitlement and must use Apple-approved CarPlay templates for the app category.

Add a CarPlay scene configuration to the app `Info.plist` and point its delegate to the plugin scene delegate. The exact module prefix depends on how the plugin is integrated:

- Swift Package Manager target: `AutoPlugin.AutoCarPlaySceneDelegate`
- CocoaPods module: `CapgoCapacitorAuto.AutoCarPlaySceneDelegate`

```xml
<key>UIApplicationSceneManifest</key>
<dict>
  <key>UIApplicationSupportsMultipleScenes</key>
  <true/>
  <key>UISceneConfigurations</key>
  <dict>
    <key>CPTemplateApplicationSceneSessionRoleApplication</key>
    <array>
      <dict>
        <key>UISceneClassName</key>
        <string>CPTemplateApplicationScene</string>
        <key>UISceneDelegateClassName</key>
        <string>AutoPlugin.AutoCarPlaySceneDelegate</string>
      </dict>
    </array>
  </dict>
</dict>
```

## Android setup

The plugin includes an Android Auto `CarAppService`, declares the `template` capability, and defaults to the `IOT` car app category. Your app still has to qualify for the declared car category before publishing on Google Play.

If your app uses another category, override the service declaration in your app manifest and use the category Google requires for your use case.

## Compatibility

| Plugin version | Capacitor compatibility | Maintained |
| -------------- | ----------------------- | ---------- |
| v9.\*.\* | v9.\*.\* | Yes |
| v8.\*.\* | v8.\*.\* | On demand |

## Migrating from v8 to v9

v9 of `@capgo/capacitor-auto` targets Capacitor 9. Update Capacitor and this plugin together, then sync the native projects:

```bash
npm install @capacitor/core@^9.0.0 @capacitor/cli@^9.0.0 @capacitor/ios@^9.0.0 @capacitor/android@^9.0.0 @capgo/capacitor-auto@^9.0.0
npx cap sync
```

Capacitor 9 needs Node.js 24+, iOS 16+ (Xcode 27) and Android minSdk 26 / compileSdk 37. Follow the official [Capacitor 9 update guide](https://capacitorjs.com/docs/updating/9-0) for the app side changes.

No plugin API was removed: the JavaScript API of v9 is the same as v8.

## API

<docgen-index>

* [`isAvailable()`](#isavailable)
* [`setRootTemplate(...)`](#setroottemplate)
* [`setTabTemplate(...)`](#settabtemplate)
* [`presentAlert(...)`](#presentalert)
* [`dismissAlert()`](#dismissalert)
* [`setState(...)`](#setstate)
* [`getState(...)`](#getstate)
* [`removeState(...)`](#removestate)
* [`setTransientState(...)`](#settransientstate)
* [`getTransientState(...)`](#gettransientstate)
* [`sendMessage(...)`](#sendmessage)
* [`getPluginVersion()`](#getpluginversion)
* [`addListener('connectionChanged', ...)`](#addlistenerconnectionchanged-)
* [`addListener('carAction', ...)`](#addlistenercaraction-)
* [`addListener('messageReceived', ...)`](#addlistenermessagereceived-)
* [`addListener('stateChanged', ...)`](#addlistenerstatechanged-)
* [`removeAllListeners()`](#removealllisteners)
* [Interfaces](#interfaces)
* [Type Aliases](#type-aliases)

</docgen-index>

<docgen-api>
<!--Update the source file JSDoc comments and rerun docgen to update the docs below-->

### isAvailable()

```typescript
isAvailable() => Promise<AutoAvailability>
```

Returns whether the current platform supports this plugin and whether a car is connected.

**Returns:** <code>Promise&lt;<a href="#autoavailability">AutoAvailability</a>&gt;</code>

--------------------


### setRootTemplate(...)

```typescript
setRootTemplate(options: AutoTemplateOptions) => Promise<void>
```

Sets the root car template. Use this to push phone app state to the car display.

| Param         | Type                                                                |
| ------------- | ------------------------------------------------------------------- |
| **`options`** | <code><a href="#autotemplateoptions">AutoTemplateOptions</a></code> |

--------------------


### setTabTemplate(...)

```typescript
setTabTemplate(options: AutoTabTemplateOptions) => Promise<void>
```

Sets a tab bar root template for CarPlay and Android Auto (car API level 6+).

| Param         | Type                                                                      |
| ------------- | ------------------------------------------------------------------------- |
| **`options`** | <code><a href="#autotabtemplateoptions">AutoTabTemplateOptions</a></code> |

--------------------


### presentAlert(...)

```typescript
presentAlert(options: AutoAlertOptions) => Promise<void>
```

Presents a driver-safe alert on the car display.

| Param         | Type                                                          |
| ------------- | ------------------------------------------------------------- |
| **`options`** | <code><a href="#autoalertoptions">AutoAlertOptions</a></code> |

--------------------


### dismissAlert()

```typescript
dismissAlert() => Promise<void>
```

Dismisses the alert currently shown on the car display.

--------------------


### setState(...)

```typescript
setState(options: AutoStateOptions) => Promise<void>
```

Persists a JSON state slice that native Android Auto and CarPlay code can read even when the
Capacitor WebView is not alive.

| Param         | Type                                                          |
| ------------- | ------------------------------------------------------------- |
| **`options`** | <code><a href="#autostateoptions">AutoStateOptions</a></code> |

--------------------


### getState(...)

```typescript
getState(options: AutoStateKeyOptions) => Promise<AutoStateResult>
```

Reads a persisted JSON state slice.

| Param         | Type                                                                |
| ------------- | ------------------------------------------------------------------- |
| **`options`** | <code><a href="#autostatekeyoptions">AutoStateKeyOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#autostateresult">AutoStateResult</a>&gt;</code>

--------------------


### removeState(...)

```typescript
removeState(options: AutoStateKeyOptions) => Promise<void>
```

Removes a persisted JSON state slice.

| Param         | Type                                                                |
| ------------- | ------------------------------------------------------------------- |
| **`options`** | <code><a href="#autostatekeyoptions">AutoStateKeyOptions</a></code> |

--------------------


### setTransientState(...)

```typescript
setTransientState(options: AutoStateOptions) => Promise<void>
```

Stores a process-local JSON state slice and emits the same `stateChanged` event.

| Param         | Type                                                          |
| ------------- | ------------------------------------------------------------- |
| **`options`** | <code><a href="#autostateoptions">AutoStateOptions</a></code> |

--------------------


### getTransientState(...)

```typescript
getTransientState(options: AutoStateKeyOptions) => Promise<AutoStateResult>
```

Reads a process-local JSON state slice.

| Param         | Type                                                                |
| ------------- | ------------------------------------------------------------------- |
| **`options`** | <code><a href="#autostatekeyoptions">AutoStateKeyOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#autostateresult">AutoStateResult</a>&gt;</code>

--------------------


### sendMessage(...)

```typescript
sendMessage(options: AutoMessageOptions) => Promise<void>
```

Sends an application-defined message to the native car bridge.

| Param         | Type                                                              |
| ------------- | ----------------------------------------------------------------- |
| **`options`** | <code><a href="#automessageoptions">AutoMessageOptions</a></code> |

--------------------


### getPluginVersion()

```typescript
getPluginVersion() => Promise<PluginVersionResult>
```

Returns the platform implementation version marker.

**Returns:** <code>Promise&lt;<a href="#pluginversionresult">PluginVersionResult</a>&gt;</code>

--------------------


### addListener('connectionChanged', ...)

```typescript
addListener(eventName: 'connectionChanged', listenerFunc: (event: AutoConnectionChangedEvent) => void) => Promise<PluginListenerHandle>
```

Fired when the car host connects or disconnects.

| Param              | Type                                                                                                  |
| ------------------ | ----------------------------------------------------------------------------------------------------- |
| **`eventName`**    | <code>'connectionChanged'</code>                                                                      |
| **`listenerFunc`** | <code>(event: <a href="#autoconnectionchangedevent">AutoConnectionChangedEvent</a>) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

--------------------


### addListener('carAction', ...)

```typescript
addListener(eventName: 'carAction', listenerFunc: (event: AutoActionEvent) => void) => Promise<PluginListenerHandle>
```

Fired when the user selects an action row in the car UI.

| Param              | Type                                                                            |
| ------------------ | ------------------------------------------------------------------------------- |
| **`eventName`**    | <code>'carAction'</code>                                                        |
| **`listenerFunc`** | <code>(event: <a href="#autoactionevent">AutoActionEvent</a>) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

--------------------


### addListener('messageReceived', ...)

```typescript
addListener(eventName: 'messageReceived', listenerFunc: (event: AutoMessageEvent) => void) => Promise<PluginListenerHandle>
```

Fired for application-defined native car bridge messages.

| Param              | Type                                                                              |
| ------------------ | --------------------------------------------------------------------------------- |
| **`eventName`**    | <code>'messageReceived'</code>                                                    |
| **`listenerFunc`** | <code>(event: <a href="#automessageevent">AutoMessageEvent</a>) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

--------------------


### addListener('stateChanged', ...)

```typescript
addListener(eventName: 'stateChanged', listenerFunc: (event: AutoStateChangedEvent) => void) => Promise<PluginListenerHandle>
```

Fired when a persisted or transient state value changes.

| Param              | Type                                                                                        |
| ------------------ | ------------------------------------------------------------------------------------------- |
| **`eventName`**    | <code>'stateChanged'</code>                                                                 |
| **`listenerFunc`** | <code>(event: <a href="#autostatechangedevent">AutoStateChangedEvent</a>) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

--------------------


### removeAllListeners()

```typescript
removeAllListeners() => Promise<void>
```

--------------------


### Interfaces


#### AutoAvailability

| Prop            | Type                                                  | Description                                                  |
| --------------- | ----------------------------------------------------- | ------------------------------------------------------------ |
| **`available`** | <code>boolean</code>                                  | Whether the current platform ships a native car integration. |
| **`connected`** | <code>boolean</code>                                  | Whether a car host is currently connected to this app.       |
| **`platform`**  | <code><a href="#autoplatform">AutoPlatform</a></code> | Platform that answered the request.                          |


#### AutoTemplateOptions

| Prop            | Type                               | Description                                 |
| --------------- | ---------------------------------- | ------------------------------------------- |
| **`title`**     | <code>string</code>                | Title shown at the top of the car template. |
| **`sections`**  | <code>AutoTemplateSection[]</code> | Sections and rows to show in the car UI.    |
| **`emptyText`** | <code>string</code>                | Text shown when there are no rows.          |


#### AutoTemplateSection

| Prop         | Type                            | Description                                                                             |
| ------------ | ------------------------------- | --------------------------------------------------------------------------------------- |
| **`header`** | <code>string</code>             | Optional section title. Supported by CarPlay; Android Auto currently flattens sections. |
| **`items`**  | <code>AutoTemplateItem[]</code> | Rows to render in this section.                                                         |


#### AutoTemplateItem

| Prop           | Type                                                | Description                                                                   | Default           |
| -------------- | --------------------------------------------------- | ----------------------------------------------------------------------------- | ----------------- |
| **`id`**       | <code>string</code>                                 | Stable action id sent back in the `carAction` event when the row is selected. |                   |
| **`title`**    | <code>string</code>                                 | Primary row text.                                                             |                   |
| **`subtitle`** | <code>string</code>                                 | Optional secondary row text.                                                  |                   |
| **`payload`**  | <code><a href="#autopayload">AutoPayload</a></code> | Optional value returned with the `carAction` event.                           |                   |
| **`enabled`**  | <code>boolean</code>                                | Whether the row can be selected.                                              | <code>true</code> |


#### AutoPayload


#### AutoTabTemplateOptions

| Prop              | Type                             | Description                                                |
| ----------------- | -------------------------------- | ---------------------------------------------------------- |
| **`tabs`**        | <code>AutoTabDefinition[]</code> | Tabs to render in the car tab bar.                         |
| **`activeTabId`** | <code>string</code>              | Tab id to show first. Defaults to the first tab in `tabs`. |


#### AutoTabDefinition

| Prop           | Type                                                                | Description                                                                                                                                          |
| -------------- | ------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- |
| **`id`**       | <code>string</code>                                                 | Stable tab id emitted in `carAction` when the tab is selected.                                                                                       |
| **`title`**    | <code>string</code>                                                 | Tab label shown in the car tab bar.                                                                                                                  |
| **`icon`**     | <code>string</code>                                                 | Optional icon hint. CarPlay uses an SF Symbol name when available. Android Auto falls back to the app icon when the icon hint is missing or unknown. |
| **`template`** | <code><a href="#autotemplateoptions">AutoTemplateOptions</a></code> | List template rendered when this tab is active.                                                                                                      |


#### AutoAlertOptions

| Prop          | Type                           | Description                                               |
| ------------- | ------------------------------ | --------------------------------------------------------- |
| **`id`**      | <code>string</code>            | Application-defined alert id included in action payloads. |
| **`title`**   | <code>string</code>            | Primary alert title.                                      |
| **`message`** | <code>string</code>            | Optional supporting message shown under the title.        |
| **`actions`** | <code>AutoAlertAction[]</code> | Driver-safe alert buttons.                                |


#### AutoAlertAction

| Prop        | Type                                                                  | Description                                                        | Default                |
| ----------- | --------------------------------------------------------------------- | ------------------------------------------------------------------ | ---------------------- |
| **`id`**    | <code>string</code>                                                   | Stable action id emitted in `carAction` when the button is tapped. |                        |
| **`title`** | <code>string</code>                                                   | Button label shown in the car alert.                               |                        |
| **`style`** | <code><a href="#autoalertactionstyle">AutoAlertActionStyle</a></code> | CarPlay alert button style.                                        | <code>'default'</code> |


#### AutoStateOptions

| Prop        | Type                                                | Description                                       |
| ----------- | --------------------------------------------------- | ------------------------------------------------- |
| **`key`**   | <code>string</code>                                 | Application-defined state key.                    |
| **`value`** | <code><a href="#autopayload">AutoPayload</a></code> | JSON object to make available to native car code. |


#### AutoStateResult

| Prop        | Type                                                | Description                                                                  |
| ----------- | --------------------------------------------------- | ---------------------------------------------------------------------------- |
| **`key`**   | <code>string</code>                                 | Application-defined state key.                                               |
| **`value`** | <code><a href="#autopayload">AutoPayload</a></code> | Current JSON value for the requested key. Omitted when the key has no value. |


#### AutoStateKeyOptions

| Prop      | Type                | Description                    |
| --------- | ------------------- | ------------------------------ |
| **`key`** | <code>string</code> | Application-defined state key. |


#### AutoMessageOptions

| Prop          | Type                                                | Description                           |
| ------------- | --------------------------------------------------- | ------------------------------------- |
| **`type`**    | <code>string</code>                                 | Application-defined message type.     |
| **`payload`** | <code><a href="#autopayload">AutoPayload</a></code> | Optional application-defined payload. |


#### PluginVersionResult

| Prop          | Type                | Description                                                 |
| ------------- | ------------------- | ----------------------------------------------------------- |
| **`version`** | <code>string</code> | Version identifier returned by the platform implementation. |


#### PluginListenerHandle

| Prop         | Type                                      |
| ------------ | ----------------------------------------- |
| **`remove`** | <code>() =&gt; Promise&lt;void&gt;</code> |


#### AutoConnectionChangedEvent

| Prop            | Type                                                  |
| --------------- | ----------------------------------------------------- |
| **`connected`** | <code>boolean</code>                                  |
| **`platform`**  | <code><a href="#autoplatform">AutoPlatform</a></code> |


#### AutoActionEvent

| Prop           | Type                                                  |
| -------------- | ----------------------------------------------------- |
| **`id`**       | <code>string</code>                                   |
| **`title`**    | <code>string</code>                                   |
| **`payload`**  | <code><a href="#autopayload">AutoPayload</a></code>   |
| **`platform`** | <code><a href="#autoplatform">AutoPlatform</a></code> |


#### AutoMessageEvent

| Prop           | Type                                                  |
| -------------- | ----------------------------------------------------- |
| **`type`**     | <code>string</code>                                   |
| **`payload`**  | <code><a href="#autopayload">AutoPayload</a></code>   |
| **`platform`** | <code><a href="#autoplatform">AutoPlatform</a></code> |


#### AutoStateChangedEvent

| Prop            | Type                                                  | Description                                                                        |
| --------------- | ----------------------------------------------------- | ---------------------------------------------------------------------------------- |
| **`key`**       | <code>string</code>                                   | Application-defined state key.                                                     |
| **`value`**     | <code><a href="#autopayload">AutoPayload</a></code>   | Current JSON value for the updated key. Omitted when the key has no value.         |
| **`platform`**  | <code><a href="#autoplatform">AutoPlatform</a></code> | Platform that emitted the state update.                                            |
| **`transient`** | <code>boolean</code>                                  | Whether the update came from transient in-memory state instead of persisted state. |


### Type Aliases


#### AutoPlatform

<code>'ios' | 'android' | 'web'</code>


#### AutoAlertActionStyle

<code>'default' | 'cancel' | 'destructive'</code>

</docgen-api>
