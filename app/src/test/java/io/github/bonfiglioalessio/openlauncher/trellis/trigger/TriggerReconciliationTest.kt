package io.github.bonfiglioalessio.openlauncher.trellis.trigger

import io.github.bonfiglioalessio.openlauncher.trellis.model.ContextTrigger
import io.github.bonfiglioalessio.openlauncher.trellis.model.TriggerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class TriggerReconciliationTest {
    private fun env(ssid: String? = null) =
        TriggerEnvironment(ZonedDateTime.of(2026, 3, 10, 10, 0, 0, 0, ZoneId.of("UTC")), ssid, emptySet())

    private fun trigger(id: Long, profileId: Long, enabled: Boolean = true) =
        ContextTrigger(id = id, profileId = profileId, triggerType = TriggerType.WIFI_SSID, triggerValue = "Home", isEnabled = enabled)

    @Test
    fun `lowest id wins across trigger types and no match leaves active profile unchanged`() {
        val triggers = listOf(trigger(id = 9, profileId = 2), trigger(id = 3, profileId = 1))
        assertEquals(3L, ContextTriggerEvaluator.findMatchingTrigger(triggers, true, env("Home"))?.id)
        assertNull(ContextTriggerEvaluator.findMatchingTrigger(triggers, true, env("Elsewhere")))
    }

    @Test
    fun `disabled triggers are skipped and pro lock returns no match`() {
        assertNull(ContextTriggerEvaluator.findMatchingTrigger(listOf(trigger(1, 1, enabled = false)), true, env("Home")))
        assertNull(ContextTriggerEvaluator.findMatchingTrigger(listOf(trigger(1, 1)), false, env("Home")))
    }

    @Test
    fun `delayed schedule window recovers after process delay`() {
        val schedule = ContextTrigger(1, 1, TriggerType.SCHEDULE, "09:50", true)
        val env = TriggerEnvironment(ZonedDateTime.of(2026, 3, 10, 10, 3, 0, 0, ZoneId.of("UTC")), null, emptySet())
        assertEquals(1L, ContextTriggerEvaluator.findMatchingTrigger(listOf(schedule), true, env, scheduleWindowMinutes = 15)?.id)
    }
}
