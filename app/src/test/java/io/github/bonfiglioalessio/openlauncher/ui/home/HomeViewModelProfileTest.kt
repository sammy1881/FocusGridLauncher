package io.github.bonfiglioalessio.openlauncher.ui.home

import android.os.Process
import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarRepository
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.db.SearchHistoryDao
import io.github.bonfiglioalessio.openlauncher.data.db.TodoTaskDao
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackMonitor
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackState
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileAppEntity
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileEntity
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.PrivateSpaceState
import io.github.bonfiglioalessio.openlauncher.data.repository.AppRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.EntitlementRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.FocusProfileRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HomeViewModelProfileTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val userHandle = Process.myUserHandle()
    private val appListFlow = MutableStateFlow<List<AppInfo>>(emptyList())
    private val favoritesFlow = MutableStateFlow<List<FavoriteApp>>(emptyList())
    private val foldersFlow = MutableStateFlow<List<HomeFolder>>(emptyList())
    private val folderAppsFlow = MutableStateFlow<List<FolderApp>>(emptyList())
    private val homePrefsFlow = MutableStateFlow(HomePrefs())
    private val profilesFlow = MutableStateFlow<List<FocusProfileEntity>>(emptyList())
    private val proFlow = MutableStateFlow(false)
    private val overridesByProfile = mutableMapOf<Int, MutableStateFlow<List<FocusProfileAppEntity>>>()

    private lateinit var focusProfileRepository: FocusProfileRepository
    private lateinit var viewModel: HomeViewModel

    private val personal = FocusProfileEntity(id = 1, name = "Personal", orderIndex = 0, isBuiltIn = true)
    private val work = FocusProfileEntity(id = 2, name = "Work", orderIndex = 1, isBuiltIn = true)
    private val gaming = FocusProfileEntity(id = 3, name = "Gaming", orderIndex = 2)

    private fun app(label: String, pkg: String) = AppInfo(
        appLabel = label,
        packageName = pkg,
        activityClassName = "$pkg.Main",
        userHandle = userHandle,
    )

    private fun overridesFor(profileId: Int): MutableStateFlow<List<FocusProfileAppEntity>> =
        overridesByProfile.getOrPut(profileId) { MutableStateFlow(emptyList()) }

    @Before
    fun setUp() {
        appListFlow.value = listOf(
            app("WhatsApp", "com.whatsapp"),
            app("Spotify", "com.spotify"),
            app("Telegram", "org.telegram"),
        )
        profilesFlow.value = listOf(personal, work)
        homePrefsFlow.value = HomePrefs(activeFocusProfileId = personal.id)

        val appRepository = mockk<AppRepository>(relaxed = true) {
            every { appList } returns appListFlow
            every { privateSpaceState } returns MutableStateFlow(PrivateSpaceState.Absent)
            coEvery { refreshApps() } returns Unit
        }
        val favoriteDao = mockk<FavoriteDao>(relaxed = true) {
            every { getAllFavorites() } returns favoritesFlow
            coEvery { getAllFavoritesOnce() } answers { favoritesFlow.value }
        }
        val folderDao = mockk<FolderDao>(relaxed = true) {
            every { observeAllFolders() } returns foldersFlow
            every { observeAllFolderApps() } returns folderAppsFlow
        }
        val prefsRepository = mockk<PrefsRepository>(relaxed = true) {
            every { homePrefs } returns homePrefsFlow
            every { hiddenAppKeys } returns MutableStateFlow(emptySet())
            every { customAppLabels } returns MutableStateFlow(emptyMap())
            every { customAppIcons } returns MutableStateFlow(emptyMap())
        }
        val calendarRepository = mockk<CalendarRepository>(relaxed = true) {
            every { events } returns MutableStateFlow(emptyList())
            every { calendars } returns MutableStateFlow(emptyList())
            every { hasPermission } returns MutableStateFlow(false)
        }
        focusProfileRepository = mockk(relaxed = true) {
            coEvery { seedIfEmpty() } returns Unit
            every { observeProfiles() } returns profilesFlow
            coEvery { getProfiles() } answers { profilesFlow.value }
            every { observeProfileApps(any()) } answers { overridesFor(firstArg()) }
            coEvery { setActiveProfile(any()) } answers {
                val id = firstArg<Int>()
                homePrefsFlow.value = homePrefsFlow.value.copy(activeFocusProfileId = id)
            }
        }
        val entitlementRepository = mockk<EntitlementRepository>(relaxed = true) {
            every { isPro } returns proFlow
        }

        viewModel = HomeViewModel(
            appRepository = appRepository,
            favoriteDao = favoriteDao,
            searchHistoryDao = mockk(relaxed = true) { every { observeAll() } returns MutableStateFlow(emptyList()) },
            todoTaskDao = mockk(relaxed = true) { every { observeAll() } returns MutableStateFlow(emptyList()) },
            calendarRepository = calendarRepository,
            prefsRepository = prefsRepository,
            mediaPlaybackMonitor = mockk(relaxed = true) {
                every { playbackState } returns MutableStateFlow<MediaPlaybackState?>(null)
            },
            ioDispatcher = mainDispatcherRule.testDispatcher,
            defaultDispatcher = mainDispatcherRule.testDispatcher,
            folderDao = folderDao,
            focusProfileRepository = focusProfileRepository,
            entitlementRepository = entitlementRepository,
        )
    }

    @Test
    fun `active profile overrides hide apps shrink folders and pin remaining apps`() = runTest {
        favoritesFlow.value = listOf(
            FavoriteApp(position = 0, packageName = "com.spotify", displayName = "Spotify", userHandleString = "0"),
            FavoriteApp(position = 1, packageName = "com.whatsapp", displayName = "WhatsApp", userHandleString = "0"),
            FavoriteApp(position = 2, packageName = "org.telegram", displayName = "Telegram", userHandleString = "0"),
        )
        foldersFlow.value = listOf(HomeFolder(id = 7L, name = "Social", position = 3))
        folderAppsFlow.value = listOf(
            FolderApp(folderId = 7L, position = 0, packageName = "com.spotify", displayName = "Spotify", userHandleString = "0"),
            FolderApp(folderId = 7L, position = 1, packageName = "org.telegram", displayName = "Telegram", userHandleString = "0"),
        )
        overridesFor(work.id).value = listOf(
            FocusProfileAppEntity(profileId = work.id, appKey = "com.spotify|0", isHidden = true),
            FocusProfileAppEntity(profileId = work.id, appKey = "org.telegram|0", isPinned = true),
        )

        val personalEntries = viewModel.homeEntries.first { entries ->
            entries.any { it.stableKey == "app:com.spotify|0" }
        }
        assertEquals(
            listOf("app:com.spotify|0", "app:com.whatsapp|0", "app:org.telegram|0", "folder:7"),
            personalEntries.map { it.stableKey },
        )
        assertEquals(2, personalEntries.filterIsInstance<HomeEntry.Folder>().single().apps.size)

        homePrefsFlow.value = homePrefsFlow.value.copy(activeFocusProfileId = work.id)
        assertEquals(work.id, viewModel.activeFocusProfile.first { it?.id == work.id }?.id)

        val workEntries = viewModel.homeEntries.first { entries ->
            entries.isNotEmpty() && entries.none { it.stableKey == "app:com.spotify|0" }
        }
        assertEquals(
            listOf("app:org.telegram|0", "app:com.whatsapp|0", "folder:7"),
            workEntries.map { it.stableKey },
        )
        assertEquals(
            listOf("org.telegram|0"),
            workEntries.filterIsInstance<HomeEntry.Folder>().single().apps.map { it.appKey },
        )
    }

    @Test
    fun `active profile falls back for Free users and selection respects Pro gating`() = runTest {
        profilesFlow.value = listOf(personal, work, gaming)
        homePrefsFlow.value = HomePrefs(activeFocusProfileId = gaming.id)

        assertEquals(personal, viewModel.activeFocusProfile.first { it != null })
        assertEquals(listOf(personal, work), viewModel.visibleFocusProfiles.first { it.size == 2 })

        viewModel.selectActiveProfile(gaming.id)
        coVerify(exactly = 0) { focusProfileRepository.setActiveProfile(any()) }

        viewModel.selectActiveProfile(work.id)
        coVerify(exactly = 1) { focusProfileRepository.setActiveProfile(work.id) }
        assertEquals(work, viewModel.activeFocusProfile.first { it?.id == work.id })

        proFlow.value = true
        assertEquals(true, viewModel.isPro.first { it })
        assertEquals(listOf(personal, work, gaming), viewModel.visibleFocusProfiles.first { it.size == 3 })

        viewModel.selectActiveProfile(gaming.id)
        coVerify(exactly = 1) { focusProfileRepository.setActiveProfile(gaming.id) }
        assertEquals(gaming, viewModel.activeFocusProfile.first { it?.id == gaming.id })
    }
}
