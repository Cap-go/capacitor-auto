package app.capgo.auto

import android.content.Context
import com.getcapacitor.JSObject
import java.lang.ref.WeakReference
import java.util.concurrent.CopyOnWriteArrayList
import org.json.JSONArray
import org.json.JSONObject

internal const val ROOT_TEMPLATE_STATE_KEY = "__capgo_auto_root_template"
internal const val TAB_TEMPLATE_STATE_KEY = "__capgo_auto_tab_template"
internal const val MIN_TAB_CAR_API_LEVEL = 6

data class AutoTemplateItem(
    val id: String,
    val title: String,
    val subtitle: String?,
    val payload: JSONObject?,
    val enabled: Boolean,
)

data class AutoTemplateSection(
    val header: String?,
    val items: List<AutoTemplateItem>,
)

data class AutoTemplate(
    val title: String,
    val sections: List<AutoTemplateSection>,
    val emptyText: String,
) {
    fun toJson(): JSObject {
        val sectionsJson = JSONArray()
        sections.forEach { section ->
            val sectionJson = JSONObject()
            section.header?.let { sectionJson.put("header", it) }

            val itemsJson = JSONArray()
            section.items.forEach { item ->
                val itemJson = JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    item.subtitle?.let { put("subtitle", it) }
                    item.payload?.let { put("payload", it) }
                    put("enabled", item.enabled)
                }
                itemsJson.put(itemJson)
            }

            sectionJson.put("items", itemsJson)
            sectionsJson.put(sectionJson)
        }

        return JSObject().apply {
            put("title", title)
            put("sections", sectionsJson)
            put("emptyText", emptyText)
        }
    }

    companion object {
        val fallback = AutoTemplate(
            title = "Auto",
            sections = emptyList(),
            emptyText = "Open the app to configure Auto.",
        )

        fun fromJson(rawTemplate: JSONObject?): AutoTemplate? {
            if (rawTemplate == null) {
                return null
            }

            val title = rawTemplate.optString("title").takeIf { it.isNotBlank() } ?: return null
            return AutoTemplate(
                title = title,
                sections = parseSections(rawTemplate.optJSONArray("sections")),
                emptyText = rawTemplate.optString("emptyText").takeIf { it.isNotBlank() } ?: "No actions available.",
            )
        }

        private fun parseSections(rawSections: JSONArray?): List<AutoTemplateSection> {
            if (rawSections == null) {
                return emptyList()
            }

            return buildList {
                for (sectionIndex in 0 until rawSections.length()) {
                    val rawSection = rawSections.optJSONObject(sectionIndex) ?: continue
                    add(
                        AutoTemplateSection(
                            header = rawSection.optString("header").takeIf { it.isNotBlank() },
                            items = parseItems(rawSection.optJSONArray("items")),
                        ),
                    )
                }
            }
        }

        private fun parseItems(rawItems: JSONArray?): List<AutoTemplateItem> {
            if (rawItems == null) {
                return emptyList()
            }

            return buildList {
                for (itemIndex in 0 until rawItems.length()) {
                    val rawItem = rawItems.optJSONObject(itemIndex) ?: continue
                    val id = rawItem.optString("id")
                    val title = rawItem.optString("title")

                    if (id.isBlank() || title.isBlank()) {
                        continue
                    }

                    add(
                        AutoTemplateItem(
                            id = id,
                            title = title,
                            subtitle = rawItem.optString("subtitle").takeIf { it.isNotBlank() },
                            payload = rawItem.optJSONObject("payload"),
                            enabled = if (rawItem.has("enabled")) rawItem.optBoolean("enabled") else true,
                        ),
                    )
                }
            }
        }
    }
}

enum class AutoRootDisplayMode {
    LIST,
    TABS,
}

data class AutoTabDefinition(
    val id: String,
    val title: String,
    val icon: String?,
    val template: AutoTemplate,
)

data class AutoTabBarTemplate(
    val tabs: List<AutoTabDefinition>,
    val activeTabId: String,
) {
    fun toJson(): JSObject {
        val tabsJson = JSONArray()
        tabs.forEach { tab ->
            val tabJson = JSONObject().apply {
                put("id", tab.id)
                put("title", tab.title)
                tab.icon?.let { put("icon", it) }
                put("template", tab.template.toJson())
            }
            tabsJson.put(tabJson)
        }

        return JSObject().apply {
            put("tabs", tabsJson)
            put("activeTabId", activeTabId)
        }
    }

    companion object {
        fun fromJson(rawTemplate: JSONObject?): AutoTabBarTemplate? {
            if (rawTemplate == null) {
                return null
            }

            val rawTabs = rawTemplate.optJSONArray("tabs") ?: return null
            val tabs = buildList {
                for (index in 0 until rawTabs.length()) {
                    val rawTab = rawTabs.optJSONObject(index) ?: continue
                    val id = rawTab.optString("id")
                    val title = rawTab.optString("title")
                    val template = AutoTemplate.fromJson(rawTab.optJSONObject("template"))
                    if (id.isBlank() || title.isBlank() || template == null) {
                        continue
                    }
                    add(
                        AutoTabDefinition(
                            id = id,
                            title = title,
                            icon = rawTab.optString("icon").takeIf { it.isNotBlank() },
                            template = template,
                        ),
                    )
                }
            }

            if (tabs.isEmpty()) {
                return null
            }

            val activeTabId = rawTemplate.optString("activeTabId").takeIf { it.isNotBlank() }
            val resolvedActiveTabId = tabs.firstOrNull { it.id == activeTabId }?.id ?: tabs.first().id
            return AutoTabBarTemplate(tabs = tabs, activeTabId = resolvedActiveTabId)
        }
    }
}

data class AutoAlertAction(
    val id: String,
    val title: String,
    val style: String,
)

data class AutoAlertTemplate(
    val id: String,
    val title: String,
    val message: String?,
    val actions: List<AutoAlertAction>,
) {
    companion object {
        fun fromJson(rawAlert: JSONObject?): AutoAlertTemplate? {
            if (rawAlert == null) {
                return null
            }

            val id = rawAlert.optString("id")
            val title = rawAlert.optString("title")
            if (id.isBlank() || title.isBlank()) {
                return null
            }

            val actions = buildList {
                val rawActions = rawAlert.optJSONArray("actions") ?: JSONArray()
                for (index in 0 until rawActions.length()) {
                    val rawAction = rawActions.optJSONObject(index) ?: continue
                    val actionId = rawAction.optString("id")
                    val actionTitle = rawAction.optString("title")
                    if (actionId.isBlank() || actionTitle.isBlank()) {
                        continue
                    }
                    add(
                        AutoAlertAction(
                            id = actionId,
                            title = actionTitle,
                            style = rawAction.optString("style").takeIf { it.isNotBlank() } ?: "default",
                        ),
                    )
                }
            }

            if (actions.isEmpty()) {
                return null
            }

            return AutoAlertTemplate(
                id = id,
                title = title,
                message = rawAlert.optString("message").takeIf { it.isNotBlank() },
                actions = actions,
            )
        }
    }
}

internal fun stableAlertNumericId(alertId: String): Int {
    var hash = 0
    for (character in alertId) {
        hash = hash * 31 + character.code
    }
    return if (hash == 0) 1 else kotlin.math.abs(hash)
}

internal enum class AutoTabIconResolution {
    DRAWABLE,
    STANDARD_APP_ICON,
    STANDARD_ALERT,
    STANDARD_ERROR,
    STANDARD_BACK,
    FALLBACK_APP_ICON,
}

internal fun resolveAutoTabIcon(icon: String?, drawableResourceId: Int): AutoTabIconResolution {
    if (drawableResourceId != 0) {
        return AutoTabIconResolution.DRAWABLE
    }

    when (icon?.trim()?.uppercase()) {
        "APP_ICON" -> return AutoTabIconResolution.STANDARD_APP_ICON
        "ALERT" -> return AutoTabIconResolution.STANDARD_ALERT
        "ERROR" -> return AutoTabIconResolution.STANDARD_ERROR
        "BACK" -> return AutoTabIconResolution.STANDARD_BACK
    }

    return AutoTabIconResolution.FALLBACK_APP_ICON
}

internal const val MIN_ANDROID_AUTO_TAB_COUNT = 2
internal const val MAX_ANDROID_AUTO_TAB_COUNT = 4

class Auto {
    fun getPluginVersion(): String {
        return "native"
    }
}

internal object AutoBridge {
    private var plugin: AutoPlugin? = null
    private var store: AutoStore? = null
    private val pendingEvents = mutableListOf<Pair<String, JSObject>>()
    private val screens = CopyOnWriteArrayList<WeakReference<AutoScreen>>()
    private val storeListener = AutoStore.Listener { key, value, transient ->
        if (
            key != ROOT_TEMPLATE_STATE_KEY &&
            key != TAB_TEMPLATE_STATE_KEY &&
            plugin != null
        ) {
            emitStateChanged(key, value, transient)
        }
    }

    var template: AutoTemplate = AutoTemplate.fallback
        private set

    var tabBarTemplate: AutoTabBarTemplate? = null
        private set

    var rootDisplayMode: AutoRootDisplayMode = AutoRootDisplayMode.LIST
        private set

    var presentedAlert: AutoAlertTemplate? = null
        private set

    var hostCarApiLevel: Int? = null
        private set

    var connected: Boolean = false
        private set

    var lastMessage: JSObject? = null
        private set

    fun attach(plugin: AutoPlugin) {
        this.plugin = plugin
        emitConnection()

        pendingEvents.forEach { (name, data) ->
            plugin.emitEvent(name, data)
        }
        pendingEvents.clear()
    }

    fun detach(plugin: AutoPlugin) {
        if (this.plugin === plugin) {
            this.plugin = null
        }
    }

    fun configure(context: Context) {
        val nextStore = AutoStore.get(context)
        if (store !== nextStore) {
            store?.removeListener(storeListener)
            store = nextStore
            nextStore.addListener(storeListener)
        }

        AutoTabBarTemplate.fromJson(nextStore.load(TAB_TEMPLATE_STATE_KEY))?.let {
            tabBarTemplate = it
            rootDisplayMode = AutoRootDisplayMode.TABS
        }

        AutoTemplate.fromJson(nextStore.load(ROOT_TEMPLATE_STATE_KEY))?.let {
            template = it
        }
    }

    fun registerScreen(screen: AutoScreen) {
        screens.add(WeakReference(screen))
    }

    fun updateHostCarApiLevel(carApiLevel: Int) {
        hostCarApiLevel = carApiLevel
    }

    fun canUseTabTemplate(): Boolean {
        val level = hostCarApiLevel ?: return true
        return level >= MIN_TAB_CAR_API_LEVEL
    }

    fun canUseAlert(): Boolean {
        return true
    }

    fun setTemplate(template: AutoTemplate) {
        this.template = template
        tabBarTemplate = null
        rootDisplayMode = AutoRootDisplayMode.LIST
        store?.save(ROOT_TEMPLATE_STATE_KEY, template.toJson(), synchronous = true)
        store?.remove(TAB_TEMPLATE_STATE_KEY)
        refreshScreens()
    }

    fun setTabBarTemplate(tabBarTemplate: AutoTabBarTemplate) {
        this.tabBarTemplate = tabBarTemplate
        rootDisplayMode = AutoRootDisplayMode.TABS
        store?.save(TAB_TEMPLATE_STATE_KEY, tabBarTemplate.toJson(), synchronous = true)
        refreshScreens()
    }

    fun setActiveTabId(tabId: String) {
        val current = tabBarTemplate ?: return
        if (current.tabs.none { it.id == tabId }) {
            return
        }
        val updated = AutoTabBarTemplate(tabs = current.tabs, activeTabId = tabId)
        tabBarTemplate = updated
        store?.save(TAB_TEMPLATE_STATE_KEY, updated.toJson(), synchronous = true)
    }

    fun presentAlert(alert: AutoAlertTemplate) {
        presentedAlert = alert
        refreshScreens()
    }

    fun dismissAlert() {
        if (presentedAlert == null) {
            return
        }
        presentedAlert = null
        refreshScreens()
    }

    fun setState(key: String, value: JSONObject) {
        requireStore().save(key, value)
    }

    fun getState(key: String): JSONObject? {
        return requireStore().load(key)
    }

    fun removeState(key: String) {
        requireStore().remove(key)
    }

    fun setTransientState(key: String, value: JSONObject) {
        requireStore().setTransient(key, value)
    }

    fun getTransientState(key: String): JSONObject? {
        return requireStore().getTransient(key)
    }

    fun setConnected(connected: Boolean) {
        this.connected = connected
        emitConnection()
    }

    fun receiveAction(item: AutoTemplateItem) {
        val data = JSObject().apply {
            put("id", item.id)
            put("title", item.title)
            put("platform", "android")
            item.payload?.let { put("payload", it) }
        }

        emit("carAction", data)
    }

    fun receiveTabSelected(tabId: String) {
        val tab = tabBarTemplate?.tabs?.firstOrNull { it.id == tabId } ?: return
        setActiveTabId(tab.id)
        val payload = JSObject().apply {
            put("kind", "tabSelected")
            put("tabId", tab.id)
        }
        emit(
            "carAction",
            JSObject().apply {
                put("id", tab.id)
                put("title", tab.title)
                put("payload", payload)
                put("platform", "android")
            },
        )
    }

    fun receiveAlertAction(alert: AutoAlertTemplate, action: AutoAlertAction) {
        val payload = JSObject().apply {
            put("kind", "alertAction")
            put("alertId", alert.id)
            put("style", action.style)
        }
        emit(
            "carAction",
            JSObject().apply {
                put("id", action.id)
                put("title", action.title)
                put("payload", payload)
                put("platform", "android")
            },
        )

        dismissAlert()
    }

    fun receiveMessage(type: String, payload: JSONObject?) {
        val data = JSObject().apply {
            put("type", type)
            put("platform", "android")
            payload?.let { put("payload", it) }
        }

        lastMessage = data
        emit("messageReceived", data)
    }

    private fun emitStateChanged(key: String, value: JSONObject?, transient: Boolean) {
        val data = JSObject().apply {
            put("key", key)
            put("platform", "android")
            put("transient", transient)
            value?.let { put("value", it) }
        }
        emit("stateChanged", data)
    }

    private fun emitConnection() {
        val data = JSObject().apply {
            put("connected", connected)
            put("platform", "android")
        }
        emit("connectionChanged", data)
    }

    private fun emit(eventName: String, data: JSObject) {
        val currentPlugin = plugin
        if (currentPlugin == null) {
            pendingEvents.add(eventName to data)
            return
        }

        currentPlugin.emitEvent(eventName, data)
    }

    private fun refreshScreens() {
        screens.removeAll { reference ->
            val screen = reference.get()
            if (screen == null) {
                true
            } else {
                screen.refresh()
                false
            }
        }
    }

    private fun requireStore(): AutoStore {
        return store ?: throw IllegalStateException("AutoBridge is not configured with an Android context")
    }
}
