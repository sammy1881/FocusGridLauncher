package io.github.bonfiglioalessio.openlauncher

import android.app.Application
import android.content.Context
import io.github.bonfiglioalessio.openlauncher.util.AppIconCache
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import io.github.bonfiglioalessio.openlauncher.util.CrashHandler
import io.github.bonfiglioalessio.openlauncher.util.ShortcutIconCache
import io.github.bonfiglioalessio.openlauncher.data.repository.AgentRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.DigestNotificationRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.EntitlementRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.FocusProfileRepository
import io.github.bonfiglioalessio.openlauncher.trellis.trigger.ContextTriggerEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class OpenLauncherApp : Application() {
    @Inject lateinit var contextTriggerEngine: ContextTriggerEngine
    @Inject lateinit var focusProfileRepository: FocusProfileRepository
    @Inject lateinit var digestNotificationRepository: DigestNotificationRepository
    @Inject lateinit var entitlementRepository: EntitlementRepository
    @Inject lateinit var agentRepository: AgentRepository

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base))
    }

    override fun onCreate() {
        runCatching { io.github.sammy1881.trellis.notesassistant.NotesAssistantEngine.init(this) }
        super.onCreate()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            focusProfileRepository.seedIfEmpty()
        }
        // Prune the digest to the free cap immediately after a Pro downgrade.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            entitlementRepository.isPro.collectLatest { isPro ->
                digestNotificationRepository.pruneForEntitlement(isPro)
            }
        }
        contextTriggerEngine.start()
        agentRepository.start()
        Thread.setDefaultUncaughtExceptionHandler(
            CrashHandler(this, Thread.getDefaultUncaughtExceptionHandler())
        )
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        AppIconCache.trimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) ShortcutIconCache.clear()
    }
}
