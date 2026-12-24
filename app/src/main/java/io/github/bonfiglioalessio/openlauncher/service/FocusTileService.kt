package io.github.bonfiglioalessio.openlauncher.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dagger.hilt.android.AndroidEntryPoint
import io.github.bonfiglioalessio.openlauncher.data.repository.EntitlementRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.FocusProfileRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.trellis.model.FocusProfilePolicy
import io.github.bonfiglioalessio.openlauncher.trellis.pro.ProFeatures
import io.github.bonfiglioalessio.openlauncher.trellis.trigger.FocusTileState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import javax.inject.Inject

@AndroidEntryPoint
class FocusTileService : TileService() {
    @Inject lateinit var profileRepository: FocusProfileRepository
    @Inject lateinit var entitlementRepository: EntitlementRepository
    @Inject lateinit var prefsRepository: PrefsRepository
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var refreshJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            val profiles = profileRepository.getProfiles()
            val isPro = entitlementRepository.isPro.value
            val allowed = FocusTileState.allowedIds(
                profiles.map { it.id },
                isPro,
                ProFeatures.MAX_FREE_PROFILES,
            )
            if (allowed.isEmpty()) return@launch
            val current = profileRepository.resolveActiveProfile(isPro)
            val nextId = FocusTileState.nextProfileId(allowed, current?.id) ?: return@launch
            profileRepository.setActiveProfile(nextId)
            updateTileState(profiles.first { it.id == nextId }.name)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun refreshTile() {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            // Re-render when entitlement, profile list, or the active profile changes.
            combine(
                entitlementRepository.isPro,
                profileRepository.observeProfiles(),
                prefsRepository.homePrefs,
            ) { isPro, profiles, prefs ->
                FocusProfilePolicy.resolveActiveProfile(
                    profiles = profiles,
                    activeId = prefs.activeFocusProfileId,
                    isPro = isPro,
                )
            }.collect { current ->
                updateTileState(current?.name ?: "Focus")
            }
        }
    }

    private fun updateTileState(name: String) {
        qsTile?.let { tile ->
            tile.state = Tile.STATE_ACTIVE
            tile.label = FocusTileState.labelFor(name)
            tile.contentDescription = "Focus profile: $name"
            tile.updateTile()
        }
    }
}
