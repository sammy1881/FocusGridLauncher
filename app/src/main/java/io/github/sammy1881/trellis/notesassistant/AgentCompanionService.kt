package io.github.sammy1881.trellis.notesassistant

import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import io.github.sammy1881.trellis.agentcontract.AgentCompanionProtocol
import io.github.sammy1881.trellis.agentcontract.AgentCompanionProtocol.ServerMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.CopyOnWriteArrayList

/** Local bound service implementing AgentCompanionProtocol; never opens a network connection. */
class AgentCompanionService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val clients = CopyOnWriteArrayList<Messenger>()
    private var stateJob: Job? = null

    private val incoming = object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            val raw = msg.data.getString(AgentCompanionProtocol.PAYLOAD_KEY)
            when (val decoded = AgentCompanionProtocol.decodeClient(raw)) {
                is AgentCompanionProtocol.ClientMessage.Hello -> register(msg.replyTo)
                is AgentCompanionProtocol.ClientMessage.Reply -> handleReply(decoded, msg.replyTo)
                is AgentCompanionProtocol.ClientMessage.Cancel -> {
                    NotesAssistantEngine.cancel(this@AgentCompanionService)
                }
                null -> Unit
            }
        }
    }
    private val messenger = Messenger(incoming)

    override fun onCreate() {
        super.onCreate()
        NotesAssistantEngine.init(this)
        stateJob = scope.launch {
            NotesAssistantEngine.state.collect { snapshot ->
                broadcast(ServerMessage.Snapshot(
                    agentId = AgentCompanionProtocol.AGENT_ID,
                    conversationId = snapshot.conversationId,
                    displayName = "Notes Assistant",
                    status = snapshot.status,
                    progress = snapshot.progress,
                    summary = snapshot.summary.take(400),
                    updatedAt = snapshot.updatedAt,
                    revision = snapshot.revision,
                    actions = actionsFor(snapshot.status),
                ))
            }
        }
    }

    private fun actionsFor(status: String): Set<String> = when (status) {
        "waiting_reply", "complete", "error" -> setOf("open", "reply", "cancel")
        "queued", "working" -> setOf("open", "cancel")
        else -> setOf("open")
    }

    private fun register(replyTo: Messenger?) {
        val client = replyTo ?: return
        if (clients.none { it.binder == client.binder }) clients.add(client)
        scope.launch {
            val caps = NotesAssistantEngine.capabilities(this@AgentCompanionService)
            send(client, ServerMessage.Capabilities(
                companionName = "Notes Assistant",
                capabilities = buildSet {
                    add(AgentCompanionProtocol.CAP_REPLY)
                    add(AgentCompanionProtocol.CAP_CANCEL)
                    add(AgentCompanionProtocol.CAP_PROGRESS)
                    if (NotesAssistantEngine.isFixtureMode(this@AgentCompanionService)) {
                        add(AgentCompanionProtocol.CAP_FIXTURE)
                    }
                },
                modelStatus = caps.status,
                setupGuidance = caps.setupGuidance,
            ))
            send(client, ServerMessage.Availability(available = true, reason = null))
            val snapshot = NotesAssistantEngine.state.value
            send(client, ServerMessage.Snapshot(
                agentId = AgentCompanionProtocol.AGENT_ID,
                conversationId = snapshot.conversationId,
                displayName = "Notes Assistant",
                status = snapshot.status,
                progress = snapshot.progress,
                summary = snapshot.summary.take(400),
                updatedAt = snapshot.updatedAt,
                revision = snapshot.revision,
                actions = actionsFor(snapshot.status),
            ))
        }
    }

    private fun handleReply(reply: AgentCompanionProtocol.ClientMessage.Reply, replyTo: Messenger?) {
        val accepted = NotesAssistantEngine.acceptReply(this, reply.text)
        if (!accepted) {
            replyTo?.let {
                send(it, ServerMessage.Error(
                    requestId = reply.requestId,
                    code = "not_waiting",
                    message = "Start a note task before sending a follow-up.",
                    retryable = true,
                ))
            }
            return
        }
        replyTo?.let {
            send(it, ServerMessage.ReplyAck(
                requestId = reply.requestId,
                agentId = reply.agentId,
                conversationId = NotesAssistantEngine.state.value.conversationId,
                revision = NotesAssistantEngine.state.value.revision,
            ))
        }
    }

    private fun broadcast(message: ServerMessage) {
        clients.removeAll { client ->
            val sent = send(client, message)
            !sent
        }
    }

    private fun send(client: Messenger, message: ServerMessage): Boolean = try {
        val bundle = Bundle().apply {
            putString(AgentCompanionProtocol.PAYLOAD_KEY, AgentCompanionProtocol.encode(message))
        }
        client.send(Message.obtain(null, MSG_PAYLOAD).apply { data = bundle })
        true
    } catch (_: RemoteException) {
        false
    } catch (_: RuntimeException) {
        false
    }

    override fun onBind(intent: Intent?): IBinder = messenger.binder

    override fun onDestroy() {
        stateJob?.cancel()
        scope.cancel()
        clients.clear()
        super.onDestroy()
    }

    companion object {
        const val MSG_PAYLOAD = 1
    }
}
