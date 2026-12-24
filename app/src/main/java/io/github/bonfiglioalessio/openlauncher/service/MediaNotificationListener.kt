package io.github.bonfiglioalessio.openlauncher.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.os.UserManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dagger.hilt.android.AndroidEntryPoint
import io.github.bonfiglioalessio.openlauncher.data.model.DigestNotificationEntity
import io.github.bonfiglioalessio.openlauncher.data.repository.DigestNotificationRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.EntitlementRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.FocusProfileRepository
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationPreviewStore
import io.github.bonfiglioalessio.openlauncher.data.notification.RawNotificationInfo
import io.github.bonfiglioalessio.openlauncher.data.notification.buildHubNotifications
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.notification.buildNotificationPreviews
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import io.github.bonfiglioalessio.openlauncher.util.sendPendingIntent
import io.github.bonfiglioalessio.openlauncher.trellis.notification.DigestIntakePolicy
import io.github.bonfiglioalessio.openlauncher.trellis.notification.DigestNotificationDescriptor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject
import java.util.concurrent.ConcurrentHashMap

/**
 * Minimal NotificationListenerService required by MediaSessionManager, ephemeral Home
 * notification count badges, the in-RAM Notification Hub and the inline lists under app rows. Stores zero data to disk,
 * and holds zero Bitmaps/PendingIntents.
 */
@AndroidEntryPoint
class MediaNotificationListener : NotificationListenerService() {

    @Inject lateinit var digestRepository: DigestNotificationRepository
    @Inject lateinit var profileRepository: FocusProfileRepository
    @Inject lateinit var entitlementRepository: EntitlementRepository
    private val digestScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val syncThread = HandlerThread("MediaNotificationSync").apply { start() }
    private val syncHandler = Handler(syncThread.looper)
    private val syncRunnable = Runnable { syncActiveNotifications() }
    private val appLabelCache = ConcurrentHashMap<String, String>()

    private data class LocalizedResourcesCache(val tag: String, val resources: Resources)

    @Volatile
    private var localizedResourcesCache: LocalizedResourcesCache? = null

    /**
     * The service context is not wrapped with the saved language, so resolve
     * the resources once per language instead of on every notification.
     */
    private fun localizedResources(): Resources {
        val tag = AppLocale.selectedTag(this)
        val cached = localizedResourcesCache
        if (cached != null && tag == cached.tag) return cached.resources
        val resources = AppLocale.wrap(this).resources
        localizedResourcesCache = LocalizedResourcesCache(tag, resources)
        return resources
    }

    private fun scheduleSync(immediate: Boolean = false) {
        syncHandler.removeCallbacks(syncRunnable)
        if (!NotificationPreviewStore.shouldSyncLive) return
        if (immediate) {
            syncHandler.post(syncRunnable)
        } else {
            syncHandler.postDelayed(syncRunnable, SYNC_DEBOUNCE_MS)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeInstance = this
        runCatching { connectionObserver?.invoke(true) }
        NotificationPreviewStore.registerRefreshHook { scheduleSync(immediate = true) }
        NotificationPreviewStore.registerDismissHook { key ->
            runCatching { cancelNotification(key) }
        }
        NotificationPreviewStore.registerOpenHook { context, key ->
            openNotification(context, key)
        }
        if (NotificationPreviewStore.shouldSyncLive) {
            scheduleSync(immediate = true)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn?.let { posted ->
            runCatching { notificationObserver?.invoke(posted) }
            handleDigest(posted)
        }
        if (NotificationPreviewStore.shouldSyncLive && sbn?.packageName != packageName) {
            scheduleSync(immediate = false)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.let { removed -> runCatching { notificationRemovedObserver?.invoke(removed) } }
        if (NotificationPreviewStore.shouldSyncLive && sbn?.packageName != packageName) {
            scheduleSync(immediate = false)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (activeInstance === this) activeInstance = null
        runCatching { connectionObserver?.invoke(false) }
        syncHandler.removeCallbacks(syncRunnable)
        appLabelCache.clear()
        localizedResourcesCache = null
        NotificationPreviewStore.registerRefreshHook(null)
        NotificationPreviewStore.registerDismissHook(null)
        NotificationPreviewStore.registerOpenHook(null)
        NotificationPreviewStore.clear()
    }

    override fun onDestroy() {
        if (activeInstance === this) activeInstance = null
        digestScope.cancel()
        syncHandler.removeCallbacks(syncRunnable)
        appLabelCache.clear()
        localizedResourcesCache = null
        NotificationPreviewStore.registerRefreshHook(null)
        NotificationPreviewStore.registerDismissHook(null)
        NotificationPreviewStore.registerOpenHook(null)
        syncThread.quitSafely()
        super.onDestroy()
    }

    private fun handleDigest(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val notification = sbn.notification ?: return
        digestScope.launch {
            runCatching {
                val isPro = entitlementRepository.isPro.value
                val profile = profileRepository.resolveActiveProfile(isPro) ?: return@runCatching
                val descriptor = descriptorFor(sbn, notification)
                val decision = DigestIntakePolicy.decide(
                    hasAccess = true,
                    profileFilteringEnabled = profile.filterNotifications,
                    notification = descriptor,
                    isAgentSource = isAgentSource(sbn.packageName),
                )
                if (!decision.eligible) return@runCatching
                val stored = runCatching { recordDigest(sbn, notification, profile.id, isPro) }.isSuccess
                if (DigestIntakePolicy.shouldCancelAfterStore(decision, stored)) {
                    runCatching { cancelNotification(sbn.key) }
                }
            }
        }
    }

    /** Opt-in scan of notifications already in the shade; deduplicates and respects exemptions. */
    private suspend fun scanExistingForDigest(): Boolean {
        val isPro = entitlementRepository.isPro.value
        val profile = profileRepository.resolveActiveProfile(isPro) ?: return false
        if (!profile.filterNotifications) return false
        val active = runCatching { activeNotifications }.getOrNull()?.toList().orEmpty()
        val byKey = active.filter { it.notification != null }.associateBy { it.key }
        val descriptors = active.mapNotNull { sbn ->
            sbn.notification?.let { descriptorFor(sbn, it) }
        }
        val existingKeys = runCatching { digestRepository.storedKeys() }.getOrDefault(emptySet())
        val agentPackages = active.map { it.packageName }.filter(::isAgentSource).toSet()
        val candidates = DigestIntakePolicy.scanCandidates(
            notifications = descriptors,
            hasAccess = true,
            profileFilteringEnabled = true,
            existingKeys = existingKeys,
            agentPackages = agentPackages,
        )
        if (candidates.isEmpty()) return true
        var anyStored = false
        for (candidate in candidates) {
            val sbn = byKey[candidate.notificationKey] ?: continue
            val notification = sbn.notification ?: continue
            val stored = runCatching { recordDigest(sbn, notification, profile.id, isPro) }.isSuccess
            if (stored) {
                anyStored = true
                runCatching { cancelNotification(sbn.key) }
            }
        }
        return anyStored || candidates.isNotEmpty()
    }

    private fun descriptorFor(sbn: StatusBarNotification, notification: Notification): DigestNotificationDescriptor =
        DigestNotificationDescriptor(
            notificationKey = sbn.key.orEmpty(),
            packageName = sbn.packageName,
            isOwnNotification = sbn.packageName == packageName,
            isOngoing = notification.flags and Notification.FLAG_ONGOING_EVENT != 0,
            isForegroundService = notification.flags and Notification.FLAG_FOREGROUND_SERVICE != 0,
            isGroupSummary = notification.flags and Notification.FLAG_GROUP_SUMMARY != 0,
            category = notification.category,
        )

    private fun isAgentSource(pkg: String): Boolean = runCatching { agentSourceLookup(pkg) }.getOrDefault(false)

    private suspend fun recordDigest(
        sbn: StatusBarNotification,
        notification: Notification,
        profileId: Int,
        isPro: Boolean,
    ) {
        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString()
        val appLabel = resolveAppLabel(sbn.packageName)
        digestRepository.record(
            DigestNotificationEntity(
                notificationKey = sbn.key,
                packageName = sbn.packageName,
                appLabel = appLabel,
                title = title,
                text = text,
                postedAt = sbn.postTime,
                profileId = profileId,
            ),
            isPro = isPro,
        )
    }

    private fun openNotification(context: Context, key: String): Boolean {
        val notifications = runCatching { activeNotifications }.getOrNull()?.toList().orEmpty()
        val notification = notifications.firstOrNull { it.key == key }?.notification ?: return false
        if (!context.sendPendingIntent(notification.contentIntent)) return false
        if (shouldCancelAfterOpen(notification)) {
            runCatching { cancelNotification(key) }
        }
        return true
    }

    private fun resolveAppLabel(pkg: String): String {
        appLabelCache[pkg]?.let { return it }
        val resolved = runCatching {
            val ai = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrElse { pkg }
        appLabelCache[pkg] = resolved
        return resolved
    }

    private fun syncActiveNotifications() {
        val badgesEnabled = NotificationPreviewStore.isEnabled
        // Titles and texts are read only for the Hub or the inline lists under app rows.
        val detailsEnabled = NotificationPreviewStore.needsDetails
        if (!badgesEnabled && !detailsEnabled) {
            NotificationPreviewStore.clear()
            return
        }
        if (!NotificationPreviewStore.isHomeActive) return
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (powerManager != null && !powerManager.isInteractive) return
        val active = runCatching { activeNotifications }.getOrNull().orEmpty()
        val userManager = getSystemService(Context.USER_SERVICE) as? UserManager
        val rawList = active.map { sbn ->
            val notif = sbn.notification
            val serial = userManager?.getSerialNumberForUser(sbn.user)?.takeIf { it >= 0L } ?: 0L
            val extras = if (detailsEnabled) notif.extras else null
            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString()
            RawNotificationInfo(
                packageName = sbn.packageName,
                userSerialNumber = serial,
                title = title,
                text = text,
                flags = notif.flags,
                category = notif.category,
                postTime = sbn.postTime,
                key = sbn.key.orEmpty(),
                appLabel = if (detailsEnabled) resolveAppLabel(sbn.packageName) else "",
            )
        }
        if (badgesEnabled) {
            val resources = localizedResources()
            NotificationPreviewStore.update(
                buildNotificationPreviews(
                    notifications = rawList,
                    selfPackageName = packageName,
                    emptyMessage = { count ->
                        resources.getQuantityString(
                            R.plurals.notification_preview_count,
                            count,
                            count,
                        )
                    },
                ),
            )
        } else {
            NotificationPreviewStore.update(emptyMap())
        }
        if (detailsEnabled) {
            NotificationPreviewStore.updateHub(buildHubNotifications(rawList, packageName))
        } else {
            NotificationPreviewStore.updateHub(emptyList())
        }
    }

    companion object {
        private const val SYNC_DEBOUNCE_MS = 150L

        @Volatile
        private var activeInstance: MediaNotificationListener? = null

        /** Set by AgentRepository so opted-in agent notification sources skip digest filtering. */
        @Volatile
        var agentSourceLookup: (String) -> Boolean = { false }

        /** Set by AgentRepository to observe selected agent notifications (never persisted). */
        @Volatile
        var notificationObserver: ((StatusBarNotification) -> Unit)? = null

        /** Set by AgentRepository to remove snapshots when a notification is dismissed. */
        @Volatile
        var notificationRemovedObserver: ((StatusBarNotification) -> Unit)? = null

        /** Set by AgentRepository to learn listener lifecycle for source availability. */
        @Volatile
        var connectionObserver: ((Boolean) -> Unit)? = null

        fun isConnected(): Boolean = activeInstance != null

        /** Re-ingests every currently posted notification through the agent observer. */
        fun rescanActiveNotifications() {
            val instance = activeInstance ?: return
            runCatching {
                instance.activeNotifications?.forEach { sbn -> runCatching { notificationObserver?.invoke(sbn) } }
            }
        }

        /** Requests an explicit opt-in scan of currently posted notifications. */
        fun requestDigestScan(): Boolean {
            val instance = activeInstance ?: return false
            instance.digestScope.launch { runCatching { instance.scanExistingForDigest() } }
            return true
        }

        fun componentName(context: Context): ComponentName =
            ComponentName(context, MediaNotificationListener::class.java)

        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ) ?: return false
            val component = componentName(context)
            val full = component.flattenToString()
            val short = component.flattenToShortString()
            return enabled.split(':').any { it == full || it == short }
        }

        fun openSettings(context: Context) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}

/**
 * Whether opening [notification] should also dismiss it, mirroring a SystemUI tap:
 * only notifications the app marked auto-cancel and left clearable.
 */
internal fun shouldCancelAfterOpen(notification: Notification): Boolean {
    val flags = notification.flags
    if ((flags and Notification.FLAG_AUTO_CANCEL) == 0) return false
    if ((flags and Notification.FLAG_NO_CLEAR) != 0) return false
    if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return false
    if ((flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) return false
    return true
}
