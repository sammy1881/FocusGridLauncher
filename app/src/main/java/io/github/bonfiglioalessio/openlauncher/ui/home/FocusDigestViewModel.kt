package io.github.bonfiglioalessio.openlauncher.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.bonfiglioalessio.openlauncher.data.model.DigestNotificationEntity
import io.github.bonfiglioalessio.openlauncher.data.repository.DigestNotificationRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.EntitlementRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.FocusProfileRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
import io.github.bonfiglioalessio.openlauncher.trellis.model.FocusProfilePolicy
import io.github.bonfiglioalessio.openlauncher.trellis.notification.DigestSetupInput
import io.github.bonfiglioalessio.openlauncher.trellis.notification.DigestSetupPolicy
import io.github.bonfiglioalessio.openlauncher.trellis.notification.DigestSetupState
import io.github.bonfiglioalessio.openlauncher.trellis.pro.ProFeatures
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FocusDigestUiState(
    val entries: List<DigestNotificationEntity> = emptyList(),
    val todayCount: Int = 0,
    val isPro: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val filteringEnabled: Boolean = false,
    val activeProfileName: String? = null,
) {
    /** The single setup requirement currently blocking an empty digest, or entry-present. */
    val setupState: DigestSetupState
        get() = DigestSetupPolicy.state(
            DigestSetupInput(
                hasNotificationAccess = hasNotificationAccess,
                profileFilteringEnabled = filteringEnabled,
                entryCount = entries.size,
            )
        )
}

@HiltViewModel
class FocusDigestViewModel @Inject constructor(
    private val digestRepository: DigestNotificationRepository,
    private val entitlementRepository: EntitlementRepository,
    private val focusProfileRepository: FocusProfileRepository,
    private val prefsRepository: PrefsRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val access = MutableStateFlow(hasAccess())

    private val activeProfile = combine(
        focusProfileRepository.observeProfiles(),
        prefsRepository.homePrefs,
        entitlementRepository.isPro,
    ) { profiles, prefs, isPro ->
        FocusProfilePolicy.resolveActiveProfile(
            profiles = profiles,
            activeId = prefs.activeFocusProfileId,
            isPro = isPro,
        )
    }

    private val digest = combine(
        digestRepository.observeLatest(DigestNotificationRepository.PRO_LIMIT),
        entitlementRepository.isPro,
    ) { entries, isPro ->
        entries to isPro
    }

    val state = combine(
        digest,
        access,
        activeProfile,
    ) { (entries, isPro), hasAccess, profile ->
        FocusDigestUiState(
            entries = ProFeatures.visibleDigestItems(isPro, entries),
            todayCount = entries.count { it.postedAt >= todayStartMillis() },
            isPro = isPro,
            hasNotificationAccess = hasAccess,
            filteringEnabled = profile?.filterNotifications == true,
            activeProfileName = profile?.name,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusDigestUiState())

    init {
        viewModelScope.launch { runCatching { focusProfileRepository.seedIfEmpty() } }
    }

    fun refreshAccess() { access.value = hasAccess() }

    /** Opt-in scan of currently posted eligible notifications; returns false when listener is not connected. */
    fun scanExisting(): Boolean = MediaNotificationListener.requestDigestScan()

    fun clear() { viewModelScope.launch { digestRepository.clear() } }

    private fun hasAccess(): Boolean = runCatching { MediaNotificationListener.isEnabled(context) }.getOrDefault(false)

    private fun todayStartMillis(): Long = java.util.Calendar.getInstance().run {
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
        timeInMillis
    }
}
