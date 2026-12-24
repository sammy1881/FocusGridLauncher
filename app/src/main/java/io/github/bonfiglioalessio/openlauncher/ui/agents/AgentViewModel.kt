package io.github.bonfiglioalessio.openlauncher.ui.agents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.bonfiglioalessio.openlauncher.data.model.AgentPrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.AgentRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentCardLayout
import io.github.bonfiglioalessio.openlauncher.trellis.agents.AgentCardModel
import io.github.bonfiglioalessio.openlauncher.trellis.agents.ResolvedAgent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AgentViewModel @Inject constructor(
    private val agentRepository: AgentRepository,
    private val prefsRepository: PrefsRepository,
) : ViewModel() {
    val resolved: StateFlow<List<ResolvedAgent>> = agentRepository.resolved
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val prefs: StateFlow<AgentPrefs> = agentRepository.agentPrefs
        .stateIn(viewModelScope, SharingStarted.Eagerly, AgentPrefs())
    val availability: StateFlow<List<io.github.bonfiglioalessio.openlauncher.data.repository.AgentSourceAvailability>> =
        agentRepository.availability.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val companionModelStatus: StateFlow<String?> = agentRepository.companionModelStatus
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val companionSetupGuidance: StateFlow<String?> = agentRepository.companionSetupGuidance
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _expandedKeys = MutableStateFlow<Set<String>>(emptySet())
    val expandedKeys: StateFlow<Set<String>> = _expandedKeys.asStateFlow()

    fun cards(): List<AgentCardModel> = AgentCardLayout.arrange(
        agents = resolved.value,
        pinnedAgentKeys = prefs.value.pinnedAgents,
        hiddenAgentKeys = prefs.value.hiddenAgents,
        expandedKeys = expandedKeys.value,
        includeCompleted = true,
    )

    fun toggleExpanded(card: AgentCardModel) {
        _expandedKeys.value = if (card.key in expandedKeys.value) {
            expandedKeys.value - card.key
        } else {
            expandedKeys.value + card.key
        }
    }

    fun setPinned(card: AgentCardModel, pinned: Boolean) = viewModelScope.launch {
        prefsRepository.setAgentPinned(card.key, pinned)
    }

    fun setHidden(card: AgentCardModel, hidden: Boolean) = viewModelScope.launch {
        prefsRepository.setAgentHidden(card.key, hidden)
    }

    fun setNotificationSource(packageName: String, enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setAgentNotificationSource(packageName, enabled)
        if (!enabled) agentRepository.removeNotificationSource(packageName)
    }

    fun setCompanionEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setAgentCompanionEnabled(enabled)
    }

    fun setShowAgentsOnHome(show: Boolean) = viewModelScope.launch {
        prefsRepository.setShowAgentsOnHome(show)
    }

    fun open(card: AgentCardModel): Boolean = agentRepository.openAgent(card)
    fun cancel(card: AgentCardModel): Boolean = agentRepository.cancelAgent(card)
    fun cancelAll(cards: List<AgentCardModel>): Int = agentRepository.cancelAll(cards)

    suspend fun sendReply(card: AgentCardModel, expectedRevision: Long, text: String) =
        agentRepository.sendReply(card, expectedRevision, text)
}
