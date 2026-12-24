package io.github.bonfiglioalessio.openlauncher.data.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

/** Device-local Pro entitlement source for sideload/developer builds. */
@Singleton
class EntitlementRepository @Inject constructor(
    private val prefsRepository: PrefsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val isPro: StateFlow<Boolean> = prefsRepository.devProUnlock.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = false,
    )

    /** Synchronous snapshot of [isPro] for callers that only need the current value. */
    val isProState: StateFlow<Boolean> get() = isPro

    suspend fun setDevProUnlock(enabled: Boolean) = prefsRepository.setDevProUnlock(enabled)
}
