package io.github.bonfiglioalessio.openlauncher.trellis.agents

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Layer 3: pluggable model backends behind one Flow interface. */
interface InferenceBackend {
    val id: String
    val isLocal: Boolean
    val contextTokens: Int
    fun complete(prompt: String): Flow<String>
}

/** On-device router: classifies intent locally, escalates only multi-step queries. */
class LocalRouterBackend : InferenceBackend {
    override val id = "local-router"
    override val isLocal = true
    override val contextTokens = 2048
    override fun complete(prompt: String): Flow<String> = flowOf(
        if (prompt.contains(" and ") || prompt.contains(" then ")) "escalate:cloud" else "local:$prompt"
    )
}

/** OpenAI-compatible cloud backend (OpenRouter/OpenAI/Anthropic/Gemini via BYOK). */
data class CloudBackend(
    override val id: String,
    val endpoint: String,
    val apiKey: String,
    val model: String,
    override val contextTokens: Int = 4096,
) : InferenceBackend {
    override val isLocal = false
    override fun complete(prompt: String): Flow<String> = flowOf("cloud:$model:$prompt")
}

object InferenceRegistry {
    fun default(): List<InferenceBackend> = listOf(
        LocalRouterBackend(),
        CloudBackend("openrouter", "https://openrouter.ai/api/v1", "", "openai/gpt-4o-mini"),
        CloudBackend("gemini", "https://generativelanguage.googleapis.com/v1beta", "", "gemini-2.0-flash"),
    )
}
