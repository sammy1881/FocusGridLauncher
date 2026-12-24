package io.github.sammy1881.trellis.agentcontract

import org.json.JSONArray
import org.json.JSONObject

/**
 * Versioned local protocol between Trellis and an explicitly selected agent companion app.
 * Messages are JSON strings placed in the `payload` extra of an Android Messenger Message.
 * No network socket or INTERNET permission is involved.
 *
 * Capabilities include: "reply", "cancel", "progress-percent", "fixture".
 * Status ids mirror AgentStatus: queued, working, waiting_reply, complete, idle, error.
 */
object AgentCompanionProtocol {
    const val VERSION = 1
    const val PAYLOAD_KEY = "payload"
    const val ACTION_BIND = "io.github.sammy1881.trellis.agents.action.BIND_COMPANION"
    const val COMPANION_PACKAGE = "io.github.sammy1881.trellis.notesassistant"
    const val SERVICE_CLASS = "io.github.sammy1881.trellis.notesassistant.AgentCompanionService"
    const val SOURCE_ID = "companion:notes"
    const val AGENT_ID = "notes-assistant"

    const val CAP_REPLY = "reply"
    const val CAP_CANCEL = "cancel"
    const val CAP_PROGRESS = "progress-percent"
    const val CAP_FIXTURE = "fixture"

    sealed interface ClientMessage {
        data class Hello(val clientName: String) : ClientMessage
        data class Reply(
            val requestId: String,
            val agentId: String,
            val conversationId: String,
            val text: String,
            val expectedRevision: Long,
        ) : ClientMessage
        data class Cancel(val agentId: String, val conversationId: String) : ClientMessage
    }

    sealed interface ServerMessage {
        data class Capabilities(
            val companionName: String,
            val capabilities: Set<String>,
            val modelStatus: String,
            val setupGuidance: String?,
        ) : ServerMessage

        data class Availability(val available: Boolean, val reason: String?) : ServerMessage

        data class Snapshot(
            val agentId: String,
            val conversationId: String,
            val displayName: String,
            val status: String,
            val progress: Float?,
            val summary: String,
            val updatedAt: Long,
            val revision: Long,
            val actions: Set<String>,
        ) : ServerMessage

        data class ReplyAck(
            val requestId: String,
            val agentId: String,
            val conversationId: String,
            val revision: Long,
        ) : ServerMessage

        data class Error(
            val requestId: String?,
            val code: String,
            val message: String,
            val retryable: Boolean,
        ) : ServerMessage
    }

    fun encode(message: ClientMessage): String = when (message) {
        is ClientMessage.Hello -> JSONObject()
            .put("v", VERSION)
            .put("type", "hello")
            .put("client", message.clientName.take(64))
            .toString()

        is ClientMessage.Reply -> JSONObject()
            .put("v", VERSION)
            .put("type", "reply")
            .put("requestId", message.requestId.take(80))
            .put("agentId", message.agentId.take(200))
            .put("conversationId", message.conversationId.take(200))
            .put("text", message.text.take(4000))
            .put("expectedRevision", message.expectedRevision)
            .toString()

        is ClientMessage.Cancel -> JSONObject()
            .put("v", VERSION)
            .put("type", "cancel")
            .put("agentId", message.agentId.take(200))
            .put("conversationId", message.conversationId.take(200))
            .toString()
    }

    fun decodeClient(raw: String?): ClientMessage? = runCatching {
        val json = JSONObject(raw ?: return null)
        if (json.optInt("v", -1) != VERSION) return null
        when (json.optString("type")) {
            "hello" -> ClientMessage.Hello(json.optString("client", "trellis").take(64))
            "reply" -> ClientMessage.Reply(
                requestId = json.optString("requestId").take(80),
                agentId = json.optString("agentId").take(200),
                conversationId = json.optString("conversationId").take(200),
                text = json.optString("text").take(4000),
                expectedRevision = json.optLong("expectedRevision", -1L),
            ).takeIf { it.requestId.isNotBlank() && it.agentId.isNotBlank() && it.conversationId.isNotBlank() }

            "cancel" -> ClientMessage.Cancel(
                agentId = json.optString("agentId").take(200),
                conversationId = json.optString("conversationId").take(200),
            ).takeIf { it.agentId.isNotBlank() && it.conversationId.isNotBlank() }

            else -> null
        }
    }.getOrNull()

    fun encode(message: ServerMessage): String = when (message) {
        is ServerMessage.Capabilities -> JSONObject()
            .put("v", VERSION)
            .put("type", "capabilities")
            .put("companionName", message.companionName.take(80))
            .put("capabilities", JSONArray(message.capabilities.sorted()))
            .put("modelStatus", message.modelStatus.take(40))
            .apply { message.setupGuidance?.let { put("setupGuidance", it.take(500)) } }
            .toString()

        is ServerMessage.Availability -> JSONObject()
            .put("v", VERSION)
            .put("type", "availability")
            .put("available", message.available)
            .apply { message.reason?.let { put("reason", it.take(500)) } }
            .toString()

        is ServerMessage.Snapshot -> JSONObject()
            .put("v", VERSION)
            .put("type", "snapshot")
            .put("agentId", message.agentId.take(200))
            .put("conversationId", message.conversationId.take(200))
            .put("displayName", message.displayName.take(120))
            .put("status", message.status.take(40))
            .put("summary", message.summary.take(500))
            .put("updatedAt", message.updatedAt)
            .put("revision", message.revision)
            .put("actions", JSONArray(message.actions.sorted()))
            .apply { message.progress?.let { put("progress", it.coerceIn(0f, 1f).toDouble()) } }
            .toString()

        is ServerMessage.ReplyAck -> JSONObject()
            .put("v", VERSION)
            .put("type", "reply_ack")
            .put("requestId", message.requestId.take(80))
            .put("agentId", message.agentId.take(200))
            .put("conversationId", message.conversationId.take(200))
            .put("revision", message.revision)
            .toString()

        is ServerMessage.Error -> JSONObject()
            .put("v", VERSION)
            .put("type", "error")
            .put("code", message.code.take(60))
            .put("message", message.message.take(500))
            .put("retryable", message.retryable)
            .apply { message.requestId?.let { put("requestId", it.take(80)) } }
            .toString()
    }

    fun decodeServer(raw: String?): ServerMessage? = runCatching {
        val json = JSONObject(raw ?: return null)
        if (json.optInt("v", -1) != VERSION) return null
        when (json.optString("type")) {
            "capabilities" -> ServerMessage.Capabilities(
                companionName = json.optString("companionName", "Agent companion").take(80),
                capabilities = json.optJSONArray("capabilities").toStringSet(),
                modelStatus = json.optString("modelStatus", "unknown").take(40),
                setupGuidance = json.optString("setupGuidance").takeIf { it.isNotBlank() }?.take(500),
            )

            "availability" -> ServerMessage.Availability(
                available = json.optBoolean("available", false),
                reason = json.optString("reason").takeIf { it.isNotBlank() }?.take(500),
            )

            "snapshot" -> ServerMessage.Snapshot(
                agentId = json.optString("agentId").take(200),
                conversationId = json.optString("conversationId").take(200),
                displayName = json.optString("displayName", "Agent").take(120),
                status = json.optString("status", "idle").take(40),
                progress = if (json.has("progress") && !json.isNull("progress")) {
                    json.optDouble("progress").toFloat().takeIf { !it.isNaN() }?.coerceIn(0f, 1f)
                } else null,
                summary = json.optString("summary").take(500),
                updatedAt = json.optLong("updatedAt", 0L),
                revision = json.optLong("revision", 0L),
                actions = json.optJSONArray("actions").toStringSet(),
            ).takeIf { it.agentId.isNotBlank() && it.conversationId.isNotBlank() }

            "reply_ack" -> ServerMessage.ReplyAck(
                requestId = json.optString("requestId").take(80),
                agentId = json.optString("agentId").take(200),
                conversationId = json.optString("conversationId").take(200),
                revision = json.optLong("revision", 0L),
            ).takeIf { it.requestId.isNotBlank() }

            "error" -> ServerMessage.Error(
                requestId = json.optString("requestId").takeIf { it.isNotBlank() }?.take(80),
                code = json.optString("code", "error").take(60),
                message = json.optString("message", "Request failed").take(500),
                retryable = json.optBoolean("retryable", false),
            )

            else -> null
        }
    }.getOrNull()

    private fun JSONArray?.toStringSet(): Set<String> {
        if (this == null) return emptySet()
        val out = LinkedHashSet<String>()
        for (i in 0 until length()) {
            val value = optString(i).trim()
            if (value.isNotEmpty() && value.length <= 512) out.add(value)
        }
        return out
    }
}
