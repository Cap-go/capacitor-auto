package app.capgo.auto

import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AutoTemplateTest {
    @After
    fun tearDown() {
        AutoBridge.dismissAlert()
    }

    @Test
    fun templateRoundTripsThroughJson() {
        val payload = JSONObject().put("routeId", "main")
        val template = AutoTemplate(
            title = "Drive",
            sections = listOf(
                AutoTemplateSection(
                    header = "Routes",
                    items = listOf(
                        AutoTemplateItem(
                            id = "start",
                            title = "Start route",
                            subtitle = "Main",
                            payload = payload,
                            enabled = true,
                        ),
                    ),
                ),
            ),
            emptyText = "No routes",
        )

        val restored = AutoTemplate.fromJson(template.toJson())

        assertNotNull(restored)
        assertEquals("Drive", restored?.title)
        assertEquals("Routes", restored?.sections?.first()?.header)
        assertEquals("start", restored?.sections?.first()?.items?.first()?.id)
        assertEquals("main", restored?.sections?.first()?.items?.first()?.payload?.getString("routeId"))
    }

    @Test
    fun tabTemplateRoundTripsThroughJson() {
        val tabBarTemplate = AutoTabBarTemplate(
            tabs = listOf(
                AutoTabDefinition(
                    id = "home",
                    title = "Home",
                    icon = "home",
                    template = AutoTemplate(
                        title = "Home",
                        sections = emptyList(),
                        emptyText = "Empty",
                    ),
                ),
            ),
            activeTabId = "home",
        )

        val restored = AutoTabBarTemplate.fromJson(tabBarTemplate.toJson())

        assertEquals("home", restored?.activeTabId)
        assertEquals("home", restored?.tabs?.first()?.id)
    }

    @Test
    fun alertTemplateParsesActions() {
        val alert = AutoAlertTemplate.fromJson(
            JSONObject()
                .put("id", "confirm")
                .put("title", "Confirm")
                .put("message", "Proceed?")
                .put(
                    "actions",
                    JSONArray()
                        .put(JSONObject().put("id", "yes").put("title", "Yes"))
                        .put(JSONObject().put("id", "no").put("title", "Cancel").put("style", "cancel")),
                ),
        )

        assertNotNull(alert)
        assertEquals(2, alert?.actions?.size)
        assertEquals("cancel", alert?.actions?.last()?.style)
    }

    @Test
    fun stableAlertNumericIdIsStable() {
        assertEquals(stableAlertNumericId("confirm"), stableAlertNumericId("confirm"))
    }

    @Test
    fun resolveAutoTabIconUsesDrawableWhenPresent() {
        assertEquals(AutoTabIconResolution.DRAWABLE, resolveAutoTabIcon("home", 42))
    }

    @Test
    fun resolveAutoTabIconMapsStandardNames() {
        assertEquals(AutoTabIconResolution.STANDARD_ALERT, resolveAutoTabIcon("alert", 0))
        assertEquals(AutoTabIconResolution.STANDARD_ERROR, resolveAutoTabIcon("ERROR", 0))
        assertEquals(AutoTabIconResolution.STANDARD_BACK, resolveAutoTabIcon(" back ", 0))
    }

    @Test
    fun resolveAutoTabIconFallsBackToAppIcon() {
        assertEquals(AutoTabIconResolution.FALLBACK_APP_ICON, resolveAutoTabIcon(null, 0))
        assertEquals(AutoTabIconResolution.FALLBACK_APP_ICON, resolveAutoTabIcon("unknown-symbol", 0))
    }

    @Test
    fun dismissAlertClearsPresentedAlert() {
        val alert = AutoAlertTemplate(
            id = "confirm",
            title = "Confirm",
            message = "Proceed?",
            actions = listOf(AutoAlertAction(id = "yes", title = "Yes", style = "default")),
        )

        AutoBridge.presentAlert(alert)
        assertNotNull(AutoBridge.presentedAlert)

        AutoBridge.dismissAlert()
        assertNull(AutoBridge.presentedAlert)
    }

    @Test
    fun invalidRowsAreSkipped() {
        val rawTemplate = JSONObject()
            .put("title", "Drive")
            .put(
                "sections",
                JSONArray().put(
                    JSONObject().put(
                        "items",
                        JSONArray()
                            .put(JSONObject().put("title", "Missing id"))
                            .put(JSONObject().put("id", "valid").put("title", "Valid")),
                    ),
                ),
            )

        val restored = AutoTemplate.fromJson(rawTemplate)

        assertEquals(1, restored?.sections?.first()?.items?.size)
        assertEquals("valid", restored?.sections?.first()?.items?.first()?.id)
    }
}
