package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.bonfiglioalessio.openlauncher.data.backup.LauncherBackupRepository
import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarRepository
import io.github.bonfiglioalessio.openlauncher.data.calendar.DeviceCalendar
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileAppEntity
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileEntity
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.applyCustomAppIcons
import io.github.bonfiglioalessio.openlauncher.data.model.applyCustomAppLabels
import io.github.bonfiglioalessio.openlauncher.data.repository.AppRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.ContextTriggerRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.EntitlementRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.FocusProfileRepository
import io.github.bonfiglioalessio.openlauncher.trellis.model.ContextTrigger
import io.github.bonfiglioalessio.openlauncher.trellis.model.TriggerType
import io.github.bonfiglioalessio.openlauncher.data.repository.HomeFolderRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderItem
import io.github.bonfiglioalessio.openlauncher.ui.home.HomeEditDraft
import io.github.bonfiglioalessio.openlauncher.util.AppIconCache
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel internal constructor(
    val prefsRepository: PrefsRepository,
    favoriteDao: FavoriteDao,
    folderDao: FolderDao,
    private val homeFolderRepository: HomeFolderRepository,
    private val appRepository: AppRepository,
    val widgetHostManager: HomeWidgetHostManager,
    val backupRepository: LauncherBackupRepository,
    private val calendarRepository: CalendarRepository,
    private val focusProfileRepository: FocusProfileRepository? = null,
    private val entitlementRepository: EntitlementRepository? = null,
    private val contextTriggerRepository: ContextTriggerRepository? = null,
    private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    @Inject
    constructor(
        prefsRepository: PrefsRepository,
        favoriteDao: FavoriteDao,
        folderDao: FolderDao,
        homeFolderRepository: HomeFolderRepository,
        appRepository: AppRepository,
        widgetHostManager: HomeWidgetHostManager,
        backupRepository: LauncherBackupRepository,
        calendarRepository: CalendarRepository,
        focusProfileRepository: FocusProfileRepository,
        entitlementRepository: EntitlementRepository,
        contextTriggerRepository: ContextTriggerRepository,
    ) : this(
        prefsRepository = prefsRepository,
        favoriteDao = favoriteDao,
        folderDao = folderDao,
        homeFolderRepository = homeFolderRepository,
        appRepository = appRepository,
        widgetHostManager = widgetHostManager,
        backupRepository = backupRepository,
        calendarRepository = calendarRepository,
        focusProfileRepository = focusProfileRepository,
        entitlementRepository = entitlementRepository,
        contextTriggerRepository = contextTriggerRepository,
        ioDispatcher = Dispatchers.IO,
    )

    val homePrefs: StateFlow<HomePrefs> = prefsRepository.homePrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomePrefs())

    val calendars: StateFlow<List<DeviceCalendar>> = calendarRepository.calendars

    val themeMode: StateFlow<ThemeMode> = prefsRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    val isPro: StateFlow<Boolean> = (entitlementRepository?.isPro ?: flowOf(false))
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val devProUnlock: StateFlow<Boolean> = prefsRepository.devProUnlock
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val focusProfiles: StateFlow<List<FocusProfileEntity>> =
        (focusProfileRepository?.observeProfiles() ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val contextTriggers: StateFlow<List<ContextTrigger>> =
        (contextTriggerRepository?.observeAll() ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favorites: StateFlow<List<FavoriteApp>> = favoriteDao.getAllFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folders: StateFlow<List<HomeFolder>> = folderDao.observeAllFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folderAppsByFolderId: StateFlow<Map<Long, List<FolderApp>>> = folderDao.observeAllFolderApps()
        .map { rows -> rows.groupBy { it.folderId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val homeShortcuts: StateFlow<List<HomeShortcut>> = homeFolderRepository.observeHomeShortcuts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val appList: StateFlow<List<AppInfo>> = combine(
        appRepository.appList,
        prefsRepository.customAppLabels,
        prefsRepository.customAppIcons,
    ) { raw, labels, icons ->
        applyCustomAppIcons(applyCustomAppLabels(raw, labels), icons)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hiddenApps: StateFlow<List<AppInfo>> = combine(
        appList,
        prefsRepository.hiddenAppKeys,
    ) { apps, hiddenKeys ->
        if (hiddenKeys.isEmpty()) {
            emptyList()
        } else {
            apps.filter { !it.isPrivateSpace && it.appKey in hiddenKeys }.sorted()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveHomeLayout(draft: HomeEditDraft, folderFallbackName: String) {
        val privateKeys = appList.value
            .asSequence()
            .filter { it.isPrivateSpace }
            .mapTo(HashSet()) { it.appKey }
        viewModelScope.launch(ioDispatcher) {
            val removedWidgetIds = homeFolderRepository.saveHomeLayout(
                draft = draft,
                folderFallbackName = folderFallbackName,
                privateKeys = privateKeys,
            )
            removedWidgetIds.forEach { widgetHostManager.deleteAppWidgetId(it) }
        }
    }

    fun saveQuickChips(chips: List<QuickChip>) {
        // Private Space apps must never be persisted to quick chips.
        val privateKeys = appList.value
            .asSequence()
            .filter { it.isPrivateSpace }
            .mapTo(HashSet()) { it.appKey }
        val sanitized = chips.filterNot { it is QuickChip.App && it.appKey in privateKeys }
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setQuickChips(sanitized)
        }
    }

    suspend fun loadWidgetProvidersWithPrivateSerials(): Pair<Set<Long>, List<WidgetProviderItem>> =
        withContext(ioDispatcher) {
            val priv = appRepository.privateProfileSerials()
            val paused = appRepository.pausedProfileSerials()
            priv to widgetHostManager.loadInstalledProviders(
                privateProfileSerials = priv,
                pausedProfileSerials = paused,
            )
        }

    fun reorderHomeWidgets(reordered: List<StoredHomeWidget>) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setHomeWidgets(reordered)
        }
    }

    fun removeHomeWidget(appWidgetId: Int) {
        widgetHostManager.deleteAppWidgetId(appWidgetId)
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.removeHomeWidget(appWidgetId)
        }
    }

    suspend fun refreshAppsAndClearIconCache(): Int = withContext(ioDispatcher) {
        AppIconCache.clear()
        appRepository.refreshApps()
        appRepository.appList.value.size
    }

    fun refreshCalendars() {
        viewModelScope.launch(ioDispatcher) {
            calendarRepository.refresh()
        }
    }

    init {
        viewModelScope.launch(ioDispatcher) {
            focusProfileRepository?.seedIfEmpty()
        }
    }

    fun setDevProUnlock(enabled: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            entitlementRepository?.setDevProUnlock(enabled)
        }
    }

    fun saveFocusProfile(profile: FocusProfileEntity) {
        viewModelScope.launch(ioDispatcher) {
            focusProfileRepository?.upsertProfile(profile)
        }
    }

    fun deleteFocusProfile(profileId: Int) {
        viewModelScope.launch(ioDispatcher) {
            focusProfileRepository?.deleteProfile(profileId)
        }
    }

    fun setActiveFocusProfile(profileId: Int) {
        viewModelScope.launch(ioDispatcher) {
            focusProfileRepository?.setActiveProfile(profileId)
        }
    }

    fun observeProfileAppOverrides(profileId: Int): Flow<List<FocusProfileAppEntity>> =
        focusProfileRepository?.observeProfileApps(profileId) ?: flowOf(emptyList())

    fun addContextTrigger(profileId: Int, type: TriggerType, value: String) {
        viewModelScope.launch(ioDispatcher) {
            contextTriggerRepository?.add(profileId, type, value)
        }
    }

    fun setContextTriggerEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            contextTriggerRepository?.setEnabled(id, enabled)
        }
    }

    fun deleteContextTrigger(id: Long) {
        viewModelScope.launch(ioDispatcher) {
            contextTriggerRepository?.delete(id)
        }
    }

    fun updateProfileAppOverride(
        profileId: Int,
        appKey: String,
        isPinned: Boolean?,
        isHidden: Boolean?,
        swipeUpActionUri: String?,
    ) {
        val pinned = if (isPinned == true) true else null
        val hidden = if (isHidden == true) true else null
        viewModelScope.launch(ioDispatcher) {
            val repo = focusProfileRepository ?: return@launch
            if (pinned == null && hidden == null && swipeUpActionUri == null) {
                repo.deleteProfileAppOverride(profileId, appKey)
            } else {
                repo.setProfileAppOverride(
                    profileId = profileId,
                    appKey = appKey,
                    isPinned = pinned,
                    isHidden = hidden,
                    swipeUpActionUri = swipeUpActionUri,
                )
            }
        }
    }
}
