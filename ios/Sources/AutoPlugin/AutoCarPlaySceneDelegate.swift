#if canImport(CarPlay)
import CarPlay
import Foundation
import UIKit

@objc(AutoCarPlaySceneDelegate)
public class AutoCarPlaySceneDelegate: UIResponder, CPTemplateApplicationSceneDelegate, CPTabBarTemplateDelegate, AutoCarPlayPresenting {
    private var interfaceController: CPInterfaceController?
    private var templateObserver: NSObjectProtocol?
    private var tabBarTemplate: CPTabBarTemplate?
    private var tabLookup: [String: AutoTabDefinition] = [:]

    public func templateApplicationScene(
        _ templateApplicationScene: CPTemplateApplicationScene,
        didConnect interfaceController: CPInterfaceController
    ) {
        self.interfaceController = interfaceController
        observeTemplateChanges()
        AutoBridge.shared.reloadStoredTemplate()
        AutoBridge.shared.setConnected(true)
        AutoBridge.shared.attachCarPlayPresenter(self)
        reloadRootTemplate(animated: false)
    }

    public func templateApplicationScene(
        _ templateApplicationScene: CPTemplateApplicationScene,
        didDisconnectInterfaceController interfaceController: CPInterfaceController
    ) {
        removeTemplateObserver()
        AutoBridge.shared.detachCarPlayPresenter(self)
        self.interfaceController = nil
        tabBarTemplate = nil
        tabLookup = [:]
        AutoBridge.shared.setConnected(false)
    }

    public func reloadRootTemplate(animated: Bool) {
        guard let interfaceController else {
            return
        }

        if AutoBridge.shared.rootDisplayMode == .tabs, let tabBarTemplate = makeTabBarTemplate(AutoBridge.shared) {
            self.tabBarTemplate = tabBarTemplate
            let activeTabId = AutoBridge.shared.tabBarTemplate?.activeTabId
            let tabIds = AutoBridge.shared.tabBarTemplate?.tabs.map(\.id) ?? []
            interfaceController.setRootTemplate(tabBarTemplate, animated: animated) { [weak self] _, _ in
                self?.selectActiveTab(activeTabId: activeTabId, tabIds: tabIds, in: tabBarTemplate)
            }
            return
        }

        tabBarTemplate = nil
        interfaceController.setRootTemplate(makeListTemplate(AutoBridge.shared.template), animated: animated, completion: nil)
    }

    public func presentAlert(_ alert: AutoAlertTemplate, animated: Bool) {
        guard let interfaceController else {
            return
        }

        let actions = alert.actions.map { action in
            CPAlertAction(
                title: action.title,
                style: alertStyle(action.style)
            ) { _ in
                AutoBridge.shared.receiveAlertAction(alert, action: action)
            }
        }

        let titleVariants: [String]
        if let message = alert.message, !message.isEmpty {
            titleVariants = ["\(alert.title)\n\(message)", alert.title]
        } else {
            titleVariants = [alert.title]
        }

        let alertTemplate = CPAlertTemplate(titleVariants: titleVariants, actions: actions)
        interfaceController.presentTemplate(alertTemplate, animated: animated, completion: nil)
    }

    public func dismissAlert(animated: Bool) {
        interfaceController?.dismissTemplate(animated: animated, completion: nil)
    }

    public func tabBarTemplate(_ tabBarTemplate: CPTabBarTemplate, didSelect selectedTemplate: CPTemplate) {
        guard let tab = tabLookup[templateKey(selectedTemplate)] else {
            return
        }

        AutoBridge.shared.receiveTabSelected(tab)
    }

    private func observeTemplateChanges() {
        removeTemplateObserver()
        templateObserver = NotificationCenter.default.addObserver(
            forName: .capgoAutoTemplateChanged,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            self?.reloadRootTemplate(animated: true)
        }
    }

    private func removeTemplateObserver() {
        if let templateObserver {
            NotificationCenter.default.removeObserver(templateObserver)
        }
        templateObserver = nil
    }

    private func selectActiveTab(activeTabId: String?, tabIds: [String], in tabBarTemplate: CPTabBarTemplate) {
        guard #available(iOS 17.0, *) else {
            return
        }

        guard let activeTabId, let index = tabIds.firstIndex(of: activeTabId) else {
            return
        }

        tabBarTemplate.selectTemplate(at: index)
    }

    private func makeTabBarTemplate(_ bridge: AutoBridge) -> CPTabBarTemplate? {
        guard let tabBarTemplate = bridge.tabBarTemplate else {
            return nil
        }

        tabLookup = [:]
        let templates = tabBarTemplate.tabs.map { tab in
            let listTemplate = makeListTemplate(tab.template)
            tabLookup[templateKey(listTemplate)] = tab
            listTemplate.tabTitle = tab.title
            listTemplate.tabImage = tabIcon(tab.icon)
            return listTemplate
        }

        let template = CPTabBarTemplate(templates: templates)
        template.delegate = self
        return template
    }

    private func makeListTemplate(_ template: AutoTemplate) -> CPListTemplate {
        CPListTemplate(title: template.title, sections: makeSections(template))
    }

    private func makeSections(_ template: AutoTemplate) -> [CPListSection] {
        if template.sections.isEmpty || template.sections.allSatisfy({ $0.items.isEmpty }) {
            let item = CPListItem(text: template.emptyText, detailText: nil)
            item.isEnabled = false
            return [CPListSection(items: [item])]
        }

        return template.sections.compactMap { section in
            let items = section.items.map(makeListItem)
            guard !items.isEmpty else {
                return nil
            }

            if let header = section.header, !header.isEmpty {
                return CPListSection(items: items, header: header, sectionIndexTitle: nil)
            }

            return CPListSection(items: items)
        }
    }

    private func makeListItem(_ item: AutoTemplateItem) -> CPListItem {
        let listItem = CPListItem(text: item.title, detailText: item.subtitle)
        listItem.isEnabled = item.enabled
        listItem.handler = { _, completion in
            AutoBridge.shared.receiveAction(item)
            completion()
        }
        return listItem
    }

    private func tabIcon(_ icon: String?) -> UIImage {
        guard let icon, !icon.isEmpty else {
            return UIImage(systemName: "square.grid.2x2") ?? UIImage()
        }

        return UIImage(systemName: icon) ?? UIImage(systemName: "square.grid.2x2") ?? UIImage()
    }

    private func templateKey(_ template: CPTemplate) -> String {
        String(ObjectIdentifier(template).hashValue)
    }

    private func alertStyle(_ style: String) -> CPAlertAction.Style {
        switch style {
        case "cancel":
            return .cancel
        case "destructive":
            return .destructive
        default:
            return .default
        }
    }
}
#endif