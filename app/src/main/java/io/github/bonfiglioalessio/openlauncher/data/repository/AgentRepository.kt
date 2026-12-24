package io.github.bonfiglioalessio.openlauncher.data.repository

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import android.service.notification.StatusBarNotification
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.bonfiglioalessio.openlauncher.data.model.AgentPrefs
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSourceState
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
import io.github.sammy1881.trellis.agentcontract.AgentCompanionProtocol
import io.github.sammy1881.trellis.agentcontract.AgentCompanionProtocol.ClientMessage
import io.github.sammy1881.trellis.agentcontract.AgentCompanionProtocol.ServerMessage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/** Availability/guidance for one opt-in agent source, resolved from notification access or companion state. */
data class AgentSourceAvailability(
    val sourceId: String,
    val displayName: String,
    val availability: io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability,
    val guidance: String?,
    val modelStatus: String? = null,
)

/**
 * Hilt singleton that connects explicitly selected agent sources to Trellis.
 *
 * Hands-free rule: notification contents, RemoteInput pending intents and reply drafts stay in
 * memory only. Only opt-in source package selections, pinned/hidden keys and enable toggles go
 * through [PrefsRepository] (and therefore backup). There is no network access.
 */
@Singleton
class AgentRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefsRepository: PrefsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val notificationSources = ConcurrentHashMap<String, MutableStateFlow<AgentSourceState>>()
    private val companionState = MutableStateFlow(
        AgentSourceState(
            sourceId = AgentCompanionProtocol.SOURCE_ID,
            displayName = "Notes Assistant",
            availability = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Disconnected,
            connected = false,
        )
    )
    private val availabilityState = MutableStateFlow<List<AgentSourceAvailability>>(emptyList())
    val availability: StateFlow<List<AgentSourceAvailability>> = availabilityState.asStateFlow()

    private val modelStatus = MutableStateFlow<String?>(null)
    val companionModelStatus: StateFlow<String?> = modelStatus.asStateFlow()
    private val companionGuidance = MutableStateFlow<String?>(null)
    val companionSetupGuidance: StateFlow<String?> = companionGuidance.asStateFlow()

    private val _resolved = MutableStateFlow<List<io.github.bonfiglioalessio.openlauncher.trellis.agents.ResolvedAgent>>(emptyList())
    val resolved: StateFlow<List<io.github.bonfiglioalessio.openlauncher.trellis.agents.ResolvedAgent>> = _resolved.asStateFlow()
    private val _agentPrefs = MutableStateFlow(AgentPrefs())
    val agentPrefs: StateFlow<AgentPrefs> = _agentPrefs.asStateFlow()

    private val replyActions = ConcurrentHashMap<String, NotificationReplyHandle>()
    private val openActions = ConcurrentHashMap<String, PendingIntent>()
    private val pendingCompanionReplies = ConcurrentHashMap<String, CompletableDeferred<ServerMessage>>()
    private val requestCounter = AtomicLong(0L)
    private var companionEnabled = false
    private var notificationListenerConnected = false
    private var companionMessenger: Messenger? = null
    private var started = false
    private var companionCapabilities: Set<String> = emptySet()
    private var companionError: String? = null

    private data class NotificationReplyHandle(
        val pendingIntent: PendingIntent,
        val resultKey: String,
        val appLabel: String,
    )

    private val companionClient = Messenger(object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            val raw = msg.data?.getString(AgentCompanionProtocol.PAYLOAD_KEY)
            when (val decoded = AgentCompanionProtocol.decodeServer(raw)) {
                is ServerMessage.Capabilities -> {
                    companionCapabilities = decoded.capabilities
                    if (decoded.modelStatus.isNotBlank()) modelStatus.value = decoded.modelStatus
                    companionGuidance.value = decoded.setupGuidance
                    publishAvailability()
                }
                is ServerMessage.Availability -> {
                    companionState.value = companionState.value.copy(
                        availability = if (decoded.available) {
                            io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Available
                        } else {
                            io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Unavailable(
                                decoded.reason ?: "Notes Assistant is not available."
                            )
                        },
                    )
                    if (!decoded.available) companionGuidance.value = decoded.reason
                    publishAgents()
                    publishAvailability()
                }
                is ServerMessage.Snapshot -> {
                    val snapshot = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSnapshot(
                        sourceId = AgentCompanionProtocol.SOURCE_ID,
                        agentId = decoded.agentId,
                        conversationId = decoded.conversationId,
                        displayName = decoded.displayName,
                        status = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentStatus.fromId(decoded.status),
                        progress = decoded.progress,
                        updatedAt = decoded.updatedAt,
                        revision = decoded.revision,
                        updateSummary = decoded.summary,
                        actions = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAction.fromIds(decoded.actions),
                    )
                    val filteredActions = snapshot.actions.filterTo(LinkedHashSet()) { action ->
                        when (action) {
                            io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAction.REPLY ->
                                companionCapabilities.isEmpty() || AgentCompanionProtocol.CAP_REPLY in companionCapabilities
                            io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAction.CANCEL ->
                                companionCapabilities.isEmpty() || AgentCompanionProtocol.CAP_CANCEL in companionCapabilities
                            io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAction.OPEN -> true
                        }
                    }
                    companionError = null
                    companionState.value = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSourceResolver.applySnapshot(
                        source = companionState.value.copy(
                            displayName = "Notes Assistant",
                            availability = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Available,
                        ),
                        incoming = snapshot.copy(actions = filteredActions),
                        nowMs = System.currentTimeMillis(),
                    )
                    publishAgents()
                }
                is ServerMessage.ReplyAck -> {
                    pendingCompanionReplies.remove(decoded.requestId)?.complete(decoded)
                }
                is ServerMessage.Error -> {
                    companionError = decoded.message
                    companionGuidance.value = decoded.message
                    decoded.requestId?.let { pendingCompanionReplies.remove(it)?.complete(decoded) }
                    publishAvailability()
                }
                null -> Unit
            }
        }
    })

    private val companionConnection = object : android.content.ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: android.os.IBinder?) {
            companionMessenger = Messenger(service)
            companionState.value = companionState.value.copy(
                connected = true,
                availability = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Available,
            )
            runCatching {
                val bundle = Bundle().apply {
                    putString(AgentCompanionProtocol.PAYLOAD_KEY, AgentCompanionProtocol.encode(ClientMessage.Hello("trellis")))
                }
                messengerForSend().send(
                    Message.obtain(null, 1).apply {
                        data = bundle
                        replyTo = companionClient
                    },
                )
            }.onFailure {
                markCompanionDisconnected("Notes Assistant could not be reached. Reopen the companion and try again.")
            }
            publishAgents()
            publishAvailability()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            markCompanionDisconnected("Notes Assistant disconnected. Reopen it to reconnect.")
        }

        override fun onBindingDied(name: ComponentName?) {
            markCompanionDisconnected("Notes Assistant binding ended. Reopen it to reconnect.")
        }

        override fun onNullBinding(name: ComponentName?) {
            markCompanionDisconnected("Notes Assistant did not expose its local service.")
        }
    }

    fun start() {
        if (started) return
        started = true
        MediaNotificationListener.agentSourceLookup = { pkg -> pkg in _agentPrefs.value.notificationSources }
        MediaNotificationListener.notificationObserver = { sbn -> ingestNotification(sbn) }
        MediaNotificationListener.notificationRemovedObserver = { sbn -> removeNotificationSnapshot(sbn) }
        MediaNotificationListener.connectionObserver = { connected -> onListenerConnected(connected) }
        notificationListenerConnected = runCatching { MediaNotificationListener.isConnected() }.getOrDefault(false)
        if (notificationListenerConnected) MediaNotificationListener.rescanActiveNotifications()
        scope.launch {
            prefsRepository.agentPrefs.collect { prefs ->
                _agentPrefs.value = prefs
                reconcileSources(prefs)
            }
        }
    }

    fun onListenerConnected(connected: Boolean) {
        notificationListenerConnected = connected
        val hasAccess = runCatching { MediaNotificationListener.isEnabled(context) }.getOrDefault(false)
        notificationSources.values.forEach { flow ->
            val current = flow.value
            val availability = when {
                !hasAccess -> io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.PermissionRequired
                !connected -> io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Disconnected
                else -> io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Available
            }
            flow.value = if (connected && hasAccess) {
                io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSourceResolver.reconnect(
                    current,
                    System.currentTimeMillis(),
                    availability,
                )
            } else {
                io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSourceResolver.disconnect(
                    current.copy(availability = availability),
                    availability,
                )
            }
        }
        if (!connected) {
            replyActions.keys.removeAll { key -> notificationSources.values.none { flow -> flow.value.sourceId.let { key.startsWith("$it|") } } }
        }
        publishAgents()
        publishAvailability()
        if (connected) MediaNotificationListener.rescanActiveNotifications()
    }

    private fun reconcileSources(prefs: AgentPrefs) {
        val selected = prefs.notificationSources
        notificationSources.keys.filterNot { it in selected }.forEach { removed ->
            notificationSources.remove(removed)
            replyActions.keys.removeAll { it.startsWith("$removed|") }
            openActions.keys.removeAll { it.startsWith("$removed|") }
        }
        selected.forEach { pkg ->
            notificationSources.getOrPut(pkg) {
                val hasAccess = runCatching { MediaNotificationListener.isEnabled(context) }.getOrDefault(false)
                MutableStateFlow(
                    io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSourceState(
                        sourceId = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentNotificationAdapter.sourceIdFor(pkg),
                        displayName = pkg,
                        availability = when {
                            !hasAccess -> io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.PermissionRequired
                            !notificationListenerConnected -> io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Disconnected
                            else -> io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Available
                        },
                        connected = hasAccess && notificationListenerConnected,
                    )
                )
            }
        }
        if (prefs.companionEnabled && !companionEnabled) bindCompanion() else if (!prefs.companionEnabled && companionEnabled) unbindCompanion()
        publishAgents()
        publishAvailability()
        if (notificationListenerConnected) MediaNotificationListener.rescanActiveNotifications()
    }

    private fun bindCompanion() {
        companionEnabled = true
        val intent = Intent(AgentCompanionProtocol.ACTION_BIND).setComponent(
            ComponentName(AgentCompanionProtocol.COMPANION_PACKAGE, AgentCompanionProtocol.SERVICE_CLASS)
        )
        val bound = runCatching { context.bindService(intent, companionConnection, Context.BIND_AUTO_CREATE) }.getOrDefault(false)
        if (!bound) {
            markCompanionDisconnected(
                "Notes Assistant is not installed or not available. Install the separate Notes Assistant app to use Gemini Nano summaries."
            )
        }
    }

    private fun unbindCompanion() {
        companionEnabled = false
        runCatching { context.unbindService(companionConnection) }
        companionMessenger = null
        companionState.value = companionState.value.copy(connected = false)
        companionState.value = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSourceResolver.disconnect(
            companionState.value,
            io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Disconnected,
        )
        companionGuidance.value = null
        publishAgents()
        publishAvailability()
    }

    private fun markCompanionDisconnected(reason: String) {
        companionMessenger = null
        companionGuidance.value = reason
        companionState.value = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSourceResolver.disconnect(
            companionState.value,
            io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Disconnected,
        )
        publishAgents()
        publishAvailability()
    }

    private fun messengerForSend(): Messenger = companionMessenger ?: throw RemoteException("Companion is not connected")

    private fun publishAgents() {
        val prefs = _agentPrefs.value
        val sources = buildList {
            if (prefs.companionEnabled) add(companionState.value)
            addAll(notificationSources.values.map { it.value })
        }
        val selected = buildSet {
            if (prefs.companionEnabled) add(AgentCompanionProtocol.SOURCE_ID)
            addAll(prefs.notificationSources.map { io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentNotificationAdapter.sourceIdFor(it) })
        }
        _resolved.value = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSourceResolver.resolve(
            sources = sources,
            selectedSourceIds = selected,
            nowMs = System.currentTimeMillis(),
        )
    }

    private fun publishAvailability() {
        val prefs = _agentPrefs.value
        val list = ArrayList<AgentSourceAvailability>()
        if (prefs.companionEnabled) {
            val state = companionState.value
            val availability = if (state.connected) {
                io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Available
            } else {
                io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Disconnected
            }
            list.add(
                AgentSourceAvailability(
                    sourceId = AgentCompanionProtocol.SOURCE_ID,
                    displayName = "Notes Assistant",
                    availability = availability,
                    guidance = companionGuidance.value
                        ?: io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSourceResolver.availabilityGuidance(availability),
                    modelStatus = modelStatus.value,
                )
            )
        }
        val hasAccess = runCatching { MediaNotificationListener.isEnabled(context) }.getOrDefault(false)
        prefs.notificationSources.forEach { pkg ->
            val availability = when {
                !hasAccess -> io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.PermissionRequired
                !notificationListenerConnected -> io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Disconnected
                else -> io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAvailability.Available
            }
            list.add(
                AgentSourceAvailability(
                    sourceId = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentNotificationAdapter.sourceIdFor(pkg),
                    displayName = pkg,
                    availability = availability,
                    guidance = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSourceResolver.availabilityGuidance(availability),
                )
            )
        }
        availabilityState.value = list
    }

    /** Reads only notifications from user-selected packages and only when they expose agent signals. */
    internal fun ingestNotification(sbn: StatusBarNotification) {
        val prefs = _agentPrefs.value
        if (sbn.packageName !in prefs.notificationSources) return
        val notification = sbn.notification ?: return
        val payload = toPayload(sbn, notification)
        val snapshot = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentNotificationAdapter.toSnapshot(payload)
            ?: return
        val sourceId = snapshot.sourceId
        val stateFlow = notificationSources.getOrPut(sbn.packageName) {
            MutableStateFlow(
                io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSourceState(
                    sourceId = sourceId,
                    displayName = payload.appLabel,
                )
            )
        }
        val previous = stateFlow.value.snapshots.firstOrNull { it.agentId == snapshot.agentId }
        val revision = (previous?.revision ?: 0L) + 1L
        val accepted = snapshot.copy(revision = revision, updatedAt = System.currentTimeMillis())
        val cardKey = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentCardLayout.cardKey(accepted)
        val replyAction = findReplyAction(notification)
        if (replyAction != null) {
            replyActions[cardKey] = NotificationReplyHandle(
                pendingIntent = replyAction.actionIntent,
                resultKey = replyAction.remoteInputs?.firstOrNull()?.resultKey ?: "reply",
                appLabel = payload.appLabel,
            )
        } else {
            replyActions.remove(cardKey)
        }
        val openIntent = notification.contentIntent
        if (openIntent != null) openActions[cardKey] = openIntent else openActions.remove(cardKey)
        stateFlow.value = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSourceResolver.applySnapshot(
            source = stateFlow.value.copy(displayName = payload.appLabel, connected = true),
            incoming = accepted,
            nowMs = System.currentTimeMillis(),
        )
        publishAgents()
    }

    private fun toPayload(sbn: StatusBarNotification, notification: Notification):
        io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentNotificationPayload {
        val extras = notification.extras
        val hasReply = findReplyAction(notification) != null
        return io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentNotificationPayload(
            packageName = sbn.packageName,
            appLabel = runCatching {
                val pm = context.packageManager
                pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
            }.getOrDefault(sbn.packageName),
            notificationKey = sbn.key.orEmpty(),
            title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
            text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
            summaryText = extras?.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()
                ?: extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
            progress = extras?.let { if (it.containsKey(Notification.EXTRA_PROGRESS)) it.getInt(Notification.EXTRA_PROGRESS) else null },
            progressMax = extras?.let { if (it.containsKey(Notification.EXTRA_PROGRESS_MAX)) it.getInt(Notification.EXTRA_PROGRESS_MAX) else null },
            progressIndeterminate = extras?.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false) ?: false,
            hasReplyAction = hasReply,
            replyLabel = findReplyAction(notification)?.title?.toString(),
            postTime = sbn.postTime,
            isOngoing = notification.flags and Notification.FLAG_ONGOING_EVENT != 0,
            category = notification.category,
        )
    }

    private fun findReplyAction(notification: Notification): Notification.Action? =
        runCatching {
            notification.actions?.firstOrNull { action ->
                !action.remoteInputs.isNullOrEmpty()
            }
        }.getOrNull()

    fun openAgent(card: io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentCardModel): Boolean {
        val action = openActions[card.key] ?: return false
        return runCatching { action.send() }.isSuccess
    }

    fun cancelAgent(card: io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentCardModel): Boolean {
        if (card.sourceId == AgentCompanionProtocol.SOURCE_ID) {
            return runCatching {
                val bundle = Bundle().apply {
                    putString(
                        AgentCompanionProtocol.PAYLOAD_KEY,
                        AgentCompanionProtocol.encode(
                            ClientMessage.Cancel(card.agentId, card.conversationId)
                        ),
                    )
                }
                messengerForSend().send(Message.obtain(null, 1).apply { data = bundle; replyTo = companionClient })
                true
            }.getOrDefault(false)
        }
        return false
    }

    /** Cancels every cancellable card; returns how many sources acknowledged. */
    fun cancelAll(cards: List<io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentCardModel>): Int =
        cards.count { cancelAgent(it) }

    /**
     * Routes an explicit user reply. Fails as Expired when [expectedRevision] no longer matches
     * the latest snapshot, and returns Rejected/Expired instead of a false success.
     */
    suspend fun sendReply(
        card: io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentCardModel,
        expectedRevision: Long,
        text: String,
    ): io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyResult {
        val draft = text.trim()
        if (draft.isEmpty()) return io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyResult.Rejected("Reply is empty")
        val current = _resolved.value.firstOrNull { card.key == io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentCardLayout.cardKey(it.snapshot) }
            ?: return io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyResult.Expired
        if (current.stale || current.snapshot.revision != expectedRevision) {
            return io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyResult.Expired
        }
        if (card.sourceId == AgentCompanionProtocol.SOURCE_ID) {
            if (companionMessenger == null) {
                return io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyResult.Rejected(
                    "Notes Assistant is disconnected. Reopen it and retry."
                )
            }
            val requestId = "r${requestCounter.incrementAndGet()}"
            val waiter = CompletableDeferred<ServerMessage>()
            pendingCompanionReplies[requestId] = waiter
            val sent = runCatching {
                val bundle = Bundle().apply {
                    putString(
                        AgentCompanionProtocol.PAYLOAD_KEY,
                        AgentCompanionProtocol.encode(
                            ClientMessage.Reply(
                                requestId = requestId,
                                agentId = card.agentId,
                                conversationId = card.conversationId,
                                text = draft,
                                expectedRevision = expectedRevision,
                            )
                        ),
                    )
                }
                messengerForSend().send(Message.obtain(null, 1).apply { data = bundle; replyTo = companionClient })
                true
            }.getOrDefault(false)
            if (!sent) {
                pendingCompanionReplies.remove(requestId)
                return io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyResult.Rejected(
                    "Could not contact Notes Assistant. Retry when it reconnects."
                )
            }
            val response = withTimeoutOrNull(8_000L) { waiter.await() }
            pendingCompanionReplies.remove(requestId)
            return when (response) {
                is ServerMessage.ReplyAck -> io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyResult.Acknowledged(
                    conversationId = response.conversationId,
                    revision = response.revision,
                )
                is ServerMessage.Error -> io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyResult.Rejected(
                    message = response.message,
                    retryable = response.retryable,
                )
                else -> io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyResult.Rejected(
                    "Notes Assistant did not confirm the reply. Retry.",
                )
            }
        }

        val handle = replyActions[card.key]
            ?: return io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyResult.Unsupported
        val sent = runCatching {
            val intent = Intent()
            val results = Bundle().apply { putCharSequence(handle.resultKey, draft) }
            RemoteInput.addResultsToIntent(
                arrayOf(RemoteInput.Builder(handle.resultKey).build()),
                intent,
                results,
            )
            handle.pendingIntent.send(context, 0, intent)
            true
        }.getOrDefault(false)
        if (!sent) {
            return io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyResult.Rejected(
                "The reply action expired. Open ${handle.appLabel} and try again.",
                retryable = false,
            )
        }
        return io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentReplyResult.Acknowledged(
            conversationId = card.conversationId,
            revision = expectedRevision + 1L,
        )
    }

    /** Discards live handles for a removed source; snapshots disappear on next prefs emission. */
    fun removeNotificationSource(packageName: String) {
        scope.launch {
            prefsRepository.setAgentNotificationSource(packageName, false)
            notificationSources.remove(packageName)
            val prefix = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentNotificationAdapter.sourceIdFor(packageName)
            replyActions.keys.removeAll { it.startsWith(prefix) }
            openActions.keys.removeAll { it.startsWith(prefix) }
            publishAgents()
            publishAvailability()
        }
    }

    fun companionDiagnostics(): String = buildString {
        append("Model: ").append(modelStatus.value ?: "unknown")
        companionGuidance.value?.let { append(" · ").append(it) }
        companionError?.let { append(" · ").append(it) }
    }

    /** Test hook to publish available prefs synchronously without an Android DataStore write. */
    internal fun applyPrefsForTest(prefs: AgentPrefs) {
        _agentPrefs.value = prefs
        reconcileSources(prefs)
    }

    /** Test hook to feed a notification snapshot without Android framework objects. */
    internal fun ingestSnapshotForTest(payload: io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentNotificationPayload) {
        val snapshot = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentNotificationAdapter.toSnapshot(payload)
            ?: return
        val sourceId = snapshot.sourceId
        val stateFlow = notificationSources.getOrPut(payload.packageName) {
            MutableStateFlow(AgentSourceState(sourceId = sourceId, displayName = payload.appLabel))
        }
        val previous = stateFlow.value.snapshots.firstOrNull { it.agentId == snapshot.agentId }
        val accepted = snapshot.copy(
            revision = (previous?.revision ?: 0L) + 1L,
            updatedAt = System.currentTimeMillis(),
        )
        stateFlow.value = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentSourceResolver.applySnapshot(
            source = stateFlow.value.copy(displayName = payload.appLabel, connected = true),
            incoming = accepted,
            nowMs = System.currentTimeMillis(),
        )
        publishAgents()
    }

    private fun removeNotificationSnapshot(sbn: StatusBarNotification) {
        val sourceId = io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentNotificationAdapter.sourceIdFor(sbn.packageName)
        val flow = notificationSources[sbn.packageName] ?: return
        val updated = flow.value.copy(
            snapshots = flow.value.snapshots.filterNot {
                it.sourceId == sourceId && it.agentId == sbn.key.orEmpty()
            },
        )
        if (updated.snapshots.size == flow.value.snapshots.size) return
        flow.value = updated
        val remainingKeys = updated.snapshots.mapTo(HashSet()) {
            io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentCardLayout.cardKey(it)
        }
        replyActions.keys.removeAll { key -> key.startsWith("$sourceId|") && key !in remainingKeys }
        openActions.keys.removeAll { key -> key.startsWith("$sourceId|") && key !in remainingKeys }
        publishAgents()
    }

    internal fun availableActionsForTest(card: io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentCardModel): Set<io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAction> =
        buildSet {
            if (openActions.containsKey(card.key)) add(io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAction.OPEN)
            if (replyActions.containsKey(card.key)) add(io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentAction.REPLY)
        }
}
