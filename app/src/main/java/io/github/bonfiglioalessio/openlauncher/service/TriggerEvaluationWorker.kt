package io.github.bonfiglioalessio.openlauncher.service

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.bonfiglioalessio.openlauncher.trellis.trigger.ContextTriggerEngine

/**
 * 15-minute periodic WorkManager fallback for context-trigger evaluation.
 * Enqueued once with a unique name and [ExistingPeriodicWorkPolicy.KEEP] from
 * [ContextTriggerEngine.start], so re-starts never duplicate the fallback.
 */
@HiltWorker
class TriggerEvaluationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val engine: ContextTriggerEngine,
) : CoroutineWorker(context, workerParams) {
    override suspend fun doWork(): Result = runCatching {
        engine.evaluateNow()
    }.fold({ Result.success() }, { Result.retry() })
}
