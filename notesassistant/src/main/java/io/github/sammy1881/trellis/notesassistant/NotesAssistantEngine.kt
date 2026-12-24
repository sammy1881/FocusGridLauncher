package io.github.sammy1881.trellis.notesassistant

import android.content.Context
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EngineSnapshot(
    val conversationId: String = "notes-main",
    val status: String = "idle",
    val progress: Float? = null,
    val summary: String = "Add a note to summarize it with Gemini Nano.",
    val revision: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis(),
    val note: String = "",
)

data class ModelCapabilities(
    val status: String,
    val setupGuidance: String?,
)

/**
 * Owns the notes assistant conversation and on-device inference. State and monotonic revisions
 * are persisted locally so a reconnecting launcher sees stable IDs across process recreation.
 */
object NotesAssistantEngine {
    private const val PREFS = "notes_assistant_state"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(EngineSnapshot())
    val state: StateFlow<EngineSnapshot> = _state.asStateFlow()

    private var initialized = false
    private var appContext: Context? = null
    private var taskJob: Job? = null
    private var modelStatus = "unknown"
    private var modelGuidance: String? = null

    @Synchronized
    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val app = context.applicationContext
        appContext = app
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val restored = EngineSnapshot(
            conversationId = prefs.getString("conversationId", "notes-main") ?: "notes-main",
            status = prefs.getString("status", "idle") ?: "idle",
            summary = prefs.getString("summary", "Add a note to summarize it with Gemini Nano.")
                ?: "Add a note to summarize it with Gemini Nano.",
            revision = prefs.getLong("revision", 0L),
            updatedAt = prefs.getLong("updatedAt", System.currentTimeMillis()),
            note = prefs.getString("note", "") ?: "",
        )
        // A task interrupted by process death cannot continue in the background; surface recovery.
        val safeStatus = if (restored.status == "working" || restored.status == "queued") "error" else restored.status
        _state.value = restored.copy(
            status = safeStatus,
            progress = null,
            summary = if (safeStatus == "error" && restored.summary.isBlank()) {
                "The previous task was interrupted. Start a new summary."
            } else {
                restored.summary
            },
        )
        persist(_state.value)
    }

    private fun prefs(): android.content.SharedPreferences? =
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun persist(snapshot: EngineSnapshot) {
        prefs()?.edit()?.apply {
            putString("conversationId", snapshot.conversationId)
            putString("status", snapshot.status)
            putString("summary", snapshot.summary)
            putString("note", snapshot.note)
            putLong("revision", snapshot.revision)
            putLong("updatedAt", snapshot.updatedAt)
        }?.apply()
    }

    private fun emit(
        transform: (EngineSnapshot) -> EngineSnapshot,
    ) {
        val next = transform(_state.value).let {
            it.copy(
                revision = _state.value.revision + 1L,
                updatedAt = System.currentTimeMillis(),
                progress = null,
            )
        }
        _state.value = next
        persist(next)
    }

    fun isFixtureMode(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("fixture_mode", false)

    fun setFixtureMode(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("fixture_mode", enabled).apply()
    }

    suspend fun capabilities(context: Context): ModelCapabilities {
        if (isFixtureMode(context)) {
            return ModelCapabilities("fixture", "Fixture mode is enabled for emulator testing.")
        }
        val result = runCatching { Generation.getClient() }.getOrNull()
            ?: return ModelCapabilities("unavailable", "Gemini Nano requires the ML Kit GenAI runtime on a supported device.")
        val status = runCatching { result.checkStatus() }.getOrElse { error ->
            return ModelCapabilities("unavailable", "Gemini Nano is not ready: ${error.message ?: "unknown error"}.")
        }
        val (id, guidance) = when (status) {
            FeatureStatus.AVAILABLE -> "available" to null
            FeatureStatus.DOWNLOADABLE -> "downloadable" to
                "Gemini Nano can be downloaded on this device. Connect to Wi-Fi and open Settings to download it, then reopen Notes Assistant."
            FeatureStatus.DOWNLOADING -> "downloading" to "Gemini Nano is downloading. Open Notes Assistant again when it finishes."
            FeatureStatus.UNAVAILABLE -> "unavailable" to
                "Gemini Nano is not supported on this device. Notes Assistant stays available, but model replies need supported hardware."
            else -> "unknown" to "Gemini Nano availability could not be checked yet. Try again shortly."
        }
        modelStatus = id
        modelGuidance = guidance
        return ModelCapabilities(id, guidance)
    }

    fun startNote(context: Context, rawNote: String) {
        init(context)
        val note = rawNote.trim()
        if (note.isEmpty()) return
        taskJob?.cancel()
        val baseRevision = _state.value.revision
        var snapshot = _state.value.copy(
            conversationId = "notes-main",
            note = note,
            status = "queued",
            progress = null,
            summary = "Queued: preparing a summary.",
            revision = baseRevision + 1L,
            updatedAt = System.currentTimeMillis(),
        )
        _state.value = snapshot
        persist(snapshot)
        taskJob = scope.launch {
            delay(120)
            snapshot = _state.value.copy(
                status = "working",
                summary = "Summarizing with Gemini Nano…",
                revision = _state.value.revision + 1L,
                updatedAt = System.currentTimeMillis(),
            )
            _state.value = snapshot
            persist(snapshot)
            val fixture = isFixtureMode(context)
            if (fixture) {
                delay(700)
                val summary = buildFixtureSummary(note)
                emit { it.copy(status = "waiting_reply", summary = summary) }
                return@launch
            }
            val cap = capabilities(context)
            if (cap.status != "available") {
                emit {
                    it.copy(
                        status = "error",
                        summary = cap.setupGuidance ?: "Gemini Nano is unavailable on this device.",
                    )
                }
                return@launch
            }
            val result = generateSafely("Summarize this note in two short sentences:\n\n$note")
            if (result == null) {
                emit { it.copy(status = "error", summary = "Summary failed. Check Gemini Nano setup and try again.") }
            } else {
                emit { it.copy(status = "waiting_reply", summary = result.take(400)) }
            }
        }
    }

    /** Accepts an explicit follow-up reply for the active conversation. */
    fun acceptReply(context: Context, rawReply: String): Boolean {
        init(context)
        val reply = rawReply.trim()
        val current = _state.value
        if (reply.isEmpty()) return false
        if (current.status != "waiting_reply" && current.status != "complete" && current.status != "error") return false
        taskJob?.cancel()
        val working = current.copy(
            status = "working",
            progress = null,
            summary = "Working on your follow-up…",
            revision = current.revision + 1L,
            updatedAt = System.currentTimeMillis(),
        )
        _state.value = working
        persist(working)
        taskJob = scope.launch {
            if (isFixtureMode(context)) {
                delay(500)
                emit {
                    it.copy(
                        status = "complete",
                        summary = "Follow-up handled: ${reply.take(160)}",
                    )
                }
                return@launch
            }
            val cap = capabilities(context)
            if (cap.status != "available") {
                emit { it.copy(status = "error", summary = cap.setupGuidance ?: "Gemini Nano is unavailable.") }
                return@launch
            }
            val result = generateSafely(
                "Note:\n${current.note}\n\nPrevious summary:\n${current.summary}\n\nFollow-up: $reply\nGive a short answer.",
            )
            if (result == null) {
                emit { it.copy(status = "error", summary = "Follow-up failed. Try again.") }
            } else {
                emit { it.copy(status = "complete", summary = result.take(400)) }
            }
        }
        return true
    }

    fun cancel(context: Context) {
        init(context)
        taskJob?.cancel()
        val current = _state.value
        if (current.status == "idle") return
        emit { it.copy(status = "idle", summary = "Task cancelled.") }
    }

    private suspend fun generateSafely(prompt: String): String? = runCatching {
        val model = Generation.getClient()
        val response = model.generateContent(prompt)
        response.candidates.firstOrNull()?.text?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    private fun buildFixtureSummary(note: String): String {
        val oneLine = note.replace(Regex("\\s+"), " ").trim()
        val clipped = if (oneLine.length > 100) oneLine.take(100) + "…" else oneLine
        return "Fixture summary: $clipped. Send a follow-up to see the complete state."
    }
}
