package io.github.bonfiglioalessio.openlauncher.service

import io.github.bonfiglioalessio.openlauncher.trellis.trigger.ContextTriggerEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class TriggerEvaluationWorkerTest {
    @Test
    fun `unique periodic work name is stable for KEEP policy`() {
        assertEquals("trellis_trigger_evaluation", ContextTriggerEngine.UNIQUE_PERIODIC_WORK)
    }
}
