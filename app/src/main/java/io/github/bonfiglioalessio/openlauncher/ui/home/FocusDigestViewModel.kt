package io.github.bonfiglioalessio.openlauncher.ui.home

import android.content.Context
import android.provider.Settings
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.bonfiglioalessio.openlauncher.data.model.DigestNotificationEntity
import io.github.bonfiglioalessio.openlauncher.data.repository.DigestNotificationRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.EntitlementRepository
import io.github.bonfiglioalessio.openlauncher.trellis.pro.ProFeatures
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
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
)

@HiltViewModel
class FocusDigestViewModel @Inject constructor(
    private val digestRepository: DigestNotificationRepository,
    private val entitlementRepository: EntitlementRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val access = MutableStateFlow(hasAccess())

    val state = combine(
        digestRepository.observeLatest(DigestNotificationRepository.PRO_LIMIT),
        entitlementRepository.isPro,
        access,
    ) { entries, isPro, hasAccess ->
        FocusDigestUiState(
            entries = ProFeatures.visibleDigestItems(isPro, entries),
            todayCount = entries.count { it.postedAt >= todayStartMillis() },
            isPro = isPro,
            hasNotificationAccess = hasAccess,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusDigestUiState())

    fun refreshAccess() { access.value = hasAccess() }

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
