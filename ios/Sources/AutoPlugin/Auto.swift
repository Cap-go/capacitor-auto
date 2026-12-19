import Foundation

public struct AutoTemplateItem {
    let id: String
    let title: String
    let subtitle: String?
    let payload: [String: Any]?
    let enabled: Bool
}

public struct AutoTemplateSection {
    let header: String?
    let items: [AutoTemplateItem]
}

public struct AutoTemplate {
    let title: String
    let sections: [AutoTemplateSection]
    let emptyText: String

    static let fallback = AutoTemplate(
        title: "Auto",
        sections: [],
        emptyText: "Open the app to configure Auto."
    )

    func toDictionary() -> [String: Any] {
        [
            "title": title,
            "sections": sections.map { section in
                var sectionData: [String: Any] = [
                    "items": section.items.map { item in
                        var itemData: [String: Any] = [
                            "id": item.id,
                            "title": item.title,
                            "enabled": item.enabled
                        ]

                        if let subtitle = item.subtitle {
                            itemData["subtitle"] = subtitle
                        }
                        if let payload = item.payload {
                            itemData["payload"] = payload
                        }

                        return itemData
                    }
                ]

                if let header = section.header {
                    sectionData["header"] = header
                }

                return sectionData
            },
            "emptyText": emptyText
        ]
    }

    static func fromDictionary(_ rawTemplate: [String: Any]) -> AutoTemplate? {
        guard let title = rawTemplate["title"] as? String, !title.isEmpty else {
            return nil
        }

        return AutoTemplate(
            title: title,
            sections: parseSections(rawTemplate["sections"] as? [Any] ?? []),
            emptyText: rawTemplate["emptyText"] as? String ?? "No actions available."
        )
    }

    private static func parseSections(_ rawSections: [Any]) -> [AutoTemplateSection] {
        rawSections.compactMap { rawSection in
            guard let section = rawSection as? [String: Any] else {
                return nil
            }

            let rawItems = section["items"] as? [[String: Any]] ?? []
            let items = rawItems.compactMap(parseItem)

            return AutoTemplateSection(
                header: section["header"] as? String,
                items: items
            )
        }
    }

    private static func parseItem(_ rawItem: [String: Any]) -> AutoTemplateItem? {
        guard
            let id = rawItem["id"] as? String,
            let title = rawItem["title"] as? String,
            !id.isEmpty,
            !title.isEmpty
        else {
            return nil
        }

        return AutoTemplateItem(
            id: id,
            title: title,
            subtitle: rawItem["subtitle"] as? String,
            payload: rawItem["payload"] as? [String: Any],
            enabled: rawItem["enabled"] as? Bool ?? true
        )
    }
}

public enum AutoRootDisplayMode {
    case list
    case tabs
}

public struct AutoTabDefinition {
    let id: String
    let title: String
    let icon: String?
    let template: AutoTemplate
}

public struct AutoTabBarTemplate {
    let tabs: [AutoTabDefinition]
    let activeTabId: String

    func toDictionary() -> [String: Any] {
        [
            "tabs": tabs.map { tab in
                var tabData: [String: Any] = [
                    "id": tab.id,
                    "title": tab.title,
                    "template": tab.template.toDictionary()
                ]
                if let icon = tab.icon {
                    tabData["icon"] = icon
                }
                return tabData
            },
            "activeTabId": activeTabId
        ]
    }

    static func fromDictionary(_ rawTemplate: [String: Any]) -> AutoTabBarTemplate? {
        guard let rawTabs = rawTemplate["tabs"] as? [Any], !rawTabs.isEmpty else {
            return nil
        }

        let tabs = rawTabs.compactMap(parseTab)
        guard !tabs.isEmpty else {
            return nil
        }

        let activeTabId = rawTemplate["activeTabId"] as? String
        let resolvedActiveTabId = tabs.first(where: { $0.id == activeTabId })?.id ?? tabs[0].id

        return AutoTabBarTemplate(tabs: tabs, activeTabId: resolvedActiveTabId)
    }

    private static func parseTab(_ rawTab: Any) -> AutoTabDefinition? {
        guard let tab = rawTab as? [String: Any] else {
            return nil
        }

        guard
            let id = tab["id"] as? String,
            let title = tab["title"] as? String,
            let rawTemplate = tab["template"] as? [String: Any],
            let template = AutoTemplate.fromDictionary(rawTemplate),
            !id.isEmpty,
            !title.isEmpty
        else {
            return nil
        }

        return AutoTabDefinition(
            id: id,
            title: title,
            icon: tab["icon"] as? String,
            template: template
        )
    }
}

public struct AutoAlertAction {
    let id: String
    let title: String
    let style: String
}

public struct AutoAlertTemplate {
    let id: String
    let title: String
    let message: String?
    let actions: [AutoAlertAction]

    static func fromDictionary(_ rawAlert: [String: Any]) -> AutoAlertTemplate? {
        guard
            let id = rawAlert["id"] as? String,
            let title = rawAlert["title"] as? String,
            !id.isEmpty,
            !title.isEmpty
        else {
            return nil
        }

        let actions = (rawAlert["actions"] as? [Any] ?? []).compactMap(parseAction)
        guard !actions.isEmpty else {
            return nil
        }

        return AutoAlertTemplate(
            id: id,
            title: title,
            message: rawAlert["message"] as? String,
            actions: actions
        )
    }

    private static func parseAction(_ rawAction: Any) -> AutoAlertAction? {
        guard let action = rawAction as? [String: Any] else {
            return nil
        }

        guard
            let id = action["id"] as? String,
            let title = action["title"] as? String,
            !id.isEmpty,
            !title.isEmpty
        else {
            return nil
        }

        let style = action["style"] as? String ?? "default"
        return AutoAlertAction(id: id, title: title, style: style)
    }
}

public protocol AutoCarPlayPresenting: AnyObject {
    func reloadRootTemplate(animated: Bool)
    func presentAlert(_ alert: AutoAlertTemplate, animated: Bool)
    func dismissAlert(animated: Bool)
}

extension Notification.Name {
    static let capgoAutoTemplateChanged = Notification.Name("CapgoAutoTemplateChanged")
}

public final class AutoBridge {
    public static let shared = AutoBridge()

    static let rootTemplateStateKey = "__capgo_auto_root_template"
    static let tabTemplateStateKey = "__capgo_auto_tab_template"

    private weak var plugin: AutoPlugin?
    private weak var carPlayPresenter: AutoCarPlayPresenting?
    private var pendingEvents: [(String, [String: Any])] = []

    public private(set) var template = AutoTemplate.fallback
    public private(set) var tabBarTemplate: AutoTabBarTemplate?
    public private(set) var rootDisplayMode: AutoRootDisplayMode = .list
    public private(set) var presentedAlert: AutoAlertTemplate?
    public private(set) var connected = false
    public private(set) var lastMessage: [String: Any]?

    private init() {
        AutoStore.shared.addListener(self)
        loadStoredTemplate()
    }

    func attach(_ plugin: AutoPlugin) {
        self.plugin = plugin
        emit("connectionChanged", data: [
            "connected": connected,
            "platform": "ios"
        ])

        pendingEvents.forEach { name, data in
            plugin.emitEvent(name, data: data)
        }
        pendingEvents.removeAll()
    }

    func detach(_ plugin: AutoPlugin) {
        if self.plugin === plugin {
            self.plugin = nil
        }
    }

    func attachCarPlayPresenter(_ presenter: AutoCarPlayPresenting) {
        carPlayPresenter = presenter
        if let presentedAlert {
            presenter.presentAlert(presentedAlert, animated: false)
        } else {
            presenter.reloadRootTemplate(animated: false)
        }
    }

    func detachCarPlayPresenter(_ presenter: AutoCarPlayPresenting) {
        if carPlayPresenter === presenter {
            carPlayPresenter = nil
        }
    }

    func setTemplate(_ template: AutoTemplate) {
        self.template = template
        tabBarTemplate = nil
        rootDisplayMode = .list
        AutoStore.shared.save(Self.rootTemplateStateKey, template.toDictionary())
        AutoStore.shared.remove(Self.tabTemplateStateKey)
        NotificationCenter.default.post(name: .capgoAutoTemplateChanged, object: nil)
        carPlayPresenter?.reloadRootTemplate(animated: true)
    }

    func setTabBarTemplate(_ tabBarTemplate: AutoTabBarTemplate) {
        self.tabBarTemplate = tabBarTemplate
        rootDisplayMode = .tabs
        AutoStore.shared.save(Self.tabTemplateStateKey, tabBarTemplate.toDictionary())
        NotificationCenter.default.post(name: .capgoAutoTemplateChanged, object: nil)
        carPlayPresenter?.reloadRootTemplate(animated: true)
    }

    func setActiveTabId(_ tabId: String) {
        guard let current = tabBarTemplate, current.tabs.contains(where: { $0.id == tabId }) else {
            return
        }

        tabBarTemplate = AutoTabBarTemplate(tabs: current.tabs, activeTabId: tabId)
        if let tabBarTemplate {
            AutoStore.shared.save(Self.tabTemplateStateKey, tabBarTemplate.toDictionary())
        }
    }

    func presentAlert(_ alert: AutoAlertTemplate) {
        presentedAlert = alert
        carPlayPresenter?.presentAlert(alert, animated: true)
    }

    func dismissAlert() {
        presentedAlert = nil
        carPlayPresenter?.dismissAlert(animated: true)
    }

    func reloadStoredTemplate() {
        loadStoredTemplate()
    }

    func setState(key: String, value: [String: Any]) {
        AutoStore.shared.save(key, value)
    }

    func getState(key: String) -> [String: Any]? {
        AutoStore.shared.load(key)
    }

    func removeState(key: String) {
        AutoStore.shared.remove(key)
    }

    func setTransientState(key: String, value: [String: Any]) {
        AutoStore.shared.setTransient(key, value)
    }

    func getTransientState(key: String) -> [String: Any]? {
        AutoStore.shared.getTransient(key)
    }

    func setConnected(_ connected: Bool) {
        self.connected = connected
        emit("connectionChanged", data: [
            "connected": connected,
            "platform": "ios"
        ])
    }

    func receiveAction(_ item: AutoTemplateItem) {
        var data: [String: Any] = [
            "id": item.id,
            "title": item.title,
            "platform": "ios"
        ]

        if let payload = item.payload {
            data["payload"] = payload
        }

        emit("carAction", data: data)
    }

    func receiveTabSelected(_ tab: AutoTabDefinition) {
        setActiveTabId(tab.id)
        var payload: [String: Any] = [
            "kind": "tabSelected",
            "tabId": tab.id
        ]

        emit("carAction", data: [
            "id": tab.id,
            "title": tab.title,
            "payload": payload,
            "platform": "ios"
        ])
    }

    func receiveAlertAction(_ alert: AutoAlertTemplate, action: AutoAlertAction) {
        var payload: [String: Any] = [
            "kind": "alertAction",
            "alertId": alert.id,
            "style": action.style
        ]

        emit("carAction", data: [
            "id": action.id,
            "title": action.title,
            "payload": payload,
            "platform": "ios"
        ])

        dismissAlert()
    }

    func receiveMessage(type: String, payload: [String: Any]?) {
        var data: [String: Any] = [
            "type": type,
            "platform": "ios"
        ]

        if let payload = payload {
            data["payload"] = payload
        }

        lastMessage = data
        emit("messageReceived", data: data)
    }

    private func emit(_ name: String, data: [String: Any]) {
        guard let plugin else {
            pendingEvents.append((name, data))
            return
        }

        plugin.emitEvent(name, data: data)
    }

    private func loadStoredTemplate() {
        if
            let storedTabTemplate = AutoStore.shared.load(Self.tabTemplateStateKey),
            let tabBarTemplate = AutoTabBarTemplate.fromDictionary(storedTabTemplate)
        {
            self.tabBarTemplate = tabBarTemplate
            rootDisplayMode = .tabs
        }

        guard
            let storedTemplate = AutoStore.shared.load(Self.rootTemplateStateKey),
            let template = AutoTemplate.fromDictionary(storedTemplate)
        else {
            return
        }

        self.template = template
    }
}

extension AutoBridge: AutoStoreListener {
    public func onAutoStoreUpdated(_ key: String, value: [String: Any]?, transient: Bool) {
        guard key != Self.rootTemplateStateKey, key != Self.tabTemplateStateKey else {
            return
        }

        guard plugin != nil else {
            return
        }

        var data: [String: Any] = [
            "key": key,
            "platform": "ios",
            "transient": transient
        ]

        if let value = value {
            data["value"] = value
        }

        emit("stateChanged", data: data)
    }
}

@objc public class Auto: NSObject {
    @objc public func getPluginVersion() -> String {
        return "native"
    }
}
