package io.github.bonfiglioalessio.openlauncher.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import io.github.bonfiglioalessio.openlauncher.trellis.trigger.ContextTriggerEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class TriggerReceiver : BroadcastReceiver() {
    @Inject lateinit var engine: ContextTriggerEngine

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ContextTriggerEngine.ACTION_EVALUATE) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                engine.evaluateNow()
            } finally {
                pending.finish()
            }
        }
    }
}
