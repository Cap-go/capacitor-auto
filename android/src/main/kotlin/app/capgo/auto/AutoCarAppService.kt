package app.capgo.auto

import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.CarIcon
import androidx.car.app.model.CarText
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Tab
import androidx.car.app.model.TabContents
import androidx.car.app.model.TabTemplate
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import androidx.core.graphics.drawable.IconCompat

class AutoCarAppService : CarAppService() {
    override fun onCreate() {
        super.onCreate()
        AutoBridge.configure(applicationContext)
    }

    override fun createHostValidator(): HostValidator {
        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

        return if (isDebuggable) {
            HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        } else {
            HostValidator.Builder(applicationContext)
                .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample)
                .build()
        }
    }

    override fun onCreateSession(): Session {
        AutoBridge.setConnected(true)
        return AutoSession()
    }

    override fun onDestroy() {
        AutoBridge.setConnected(false)
        super.onDestroy()
    }
}

class AutoSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen {
        AutoBridge.setConnected(true)
        return AutoScreen(carContext)
    }
}

class AutoScreen(carContext: CarContext) : Screen(carContext) {
    init {
        AutoBridge.updateHostCarApiLevel(carContext.carAppApiLevel)
        AutoBridge.registerScreen(this)
    }

    override fun onGetTemplate(): Template {
        AutoBridge.presentedAlert?.let { alert ->
            return buildAlertMessageTemplate(alert)
        }

        val tabBarTemplate = AutoBridge.tabBarTemplate
        if (AutoBridge.rootDisplayMode == AutoRootDisplayMode.TABS && tabBarTemplate != null) {
            if (carContext.carAppApiLevel >= MIN_TAB_CAR_API_LEVEL) {
                return buildTabTemplate(tabBarTemplate)
            }
        }

        return buildListTemplate(AutoBridge.template)
    }

    fun refresh() {
        invalidate()
    }

    private fun buildAlertMessageTemplate(alert: AutoAlertTemplate): Template {
        val messageText = alert.message?.takeIf { it.isNotBlank() } ?: alert.title
        val builder = MessageTemplate.Builder(messageText).setTitle(alert.title)

        alert.actions.take(2).forEach { action ->
            builder.addAction(
                Action.Builder()
                    .setTitle(CarText.create(action.title))
                    .setOnClickListener {
                        AutoBridge.receiveAlertAction(alert, action)
                    }
                    .build(),
            )
        }

        return builder.build()
    }

    private fun buildTabTemplate(tabBarTemplate: AutoTabBarTemplate): Template {
        val activeTab = tabBarTemplate.tabs.firstOrNull { it.id == tabBarTemplate.activeTabId }
            ?: tabBarTemplate.tabs.first()

        val tabCount = tabBarTemplate.tabs.size
        if (tabCount !in MIN_ANDROID_AUTO_TAB_COUNT..MAX_ANDROID_AUTO_TAB_COUNT) {
            return buildListTemplate(activeTab.template)
        }

        val tabs = tabBarTemplate.tabs.map { tab ->
            Tab.Builder().apply {
                setContentId(tab.id)
                setTitle(tab.title)
                setIcon(resolveTabCarIcon(tab))
            }.build()
        }

        val builder = TabTemplate.Builder(
            object : TabTemplate.TabCallback {
                override fun onTabSelected(tabContentId: String) {
                    AutoBridge.receiveTabSelected(tabContentId)
                    invalidate()
                }
            },
        )

        builder.setHeaderAction(Action.APP_ICON)
        builder.setActiveTabContentId(activeTab.id)
        builder.setTabContents(TabContents.Builder(buildListTemplate(activeTab.template)).build())
        tabs.forEach { builder.addTab(it) }
        return builder.build()
    }

    private fun resolveTabCarIcon(tab: AutoTabDefinition): CarIcon {
        val drawableId = tab.icon?.let { name ->
            carContext.resources.getIdentifier(name, "drawable", carContext.packageName)
        } ?: 0

        return when (resolveAutoTabIcon(tab.icon, drawableId)) {
            AutoTabIconResolution.DRAWABLE ->
                CarIcon.Builder(IconCompat.createWithResource(carContext, drawableId)).build()
            AutoTabIconResolution.STANDARD_APP_ICON -> CarIcon.APP_ICON
            AutoTabIconResolution.STANDARD_ALERT -> CarIcon.ALERT
            AutoTabIconResolution.STANDARD_ERROR -> CarIcon.ERROR
            AutoTabIconResolution.STANDARD_BACK -> CarIcon.BACK
            AutoTabIconResolution.FALLBACK_APP_ICON -> CarIcon.APP_ICON
        }
    }

    private fun buildListTemplate(template: AutoTemplate): Template {
        val items = template.sections.flatMap { it.items }

        if (items.isEmpty()) {
            return MessageTemplate.Builder(template.emptyText)
                .setTitle(template.title)
                .build()
        }

        val itemList = ItemList.Builder().apply {
            items.forEach { item ->
                addItem(makeRow(item))
            }
        }.build()

        return ListTemplate.Builder()
            .setTitle(template.title)
            .setSingleList(itemList)
            .build()
    }

    private fun makeRow(item: AutoTemplateItem): Row {
        return Row.Builder().apply {
            setTitle(item.title)
            item.subtitle?.let { addText(it) }
            if (item.enabled) {
                setOnClickListener {
                    AutoBridge.receiveAction(item)
                }
            }
        }.build()
    }
}