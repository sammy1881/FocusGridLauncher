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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HomeViewModelWorkProfileTest {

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
    private val work = FocusProfileEntity(id = 2, name = "Work", orderIndex = 1, isBuiltIn = true, mappedProfileSerial = 10L)
    private val gaming = FocusProfileEntity(id = 3, name = "Gaming", orderIndex = 2)

    private fun app(label: String, pkg: String, serial: Long = 0L) = AppInfo(
        appLabel = label,
        packageName = pkg,
        activityClassName = "$pkg.Main",
        userHandle = userHandle,
        userSerialNumber = serial,
        isWorkProfile = serial != 0L,
    )

    private fun overridesFor(profileId: Int): MutableStateFlow<List<FocusProfileAppEntity>> =
        overridesByProfile.getOrPut(profileId) { MutableStateFlow(emptyList()) }

    @Before
    fun setUp() {
        appListFlow.value = listOf(
            app("WhatsApp", "com.whatsapp"),
            app("WhatsApp", "com.whatsapp", serial = 10L),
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
    fun `pinned work app appears without a global favorite when mapped profile is active`() = runTest {
        favoritesFlow.value = listOf(
            FavoriteApp(position = 0, packageName = "com.spotify", displayName = "Spotify", userHandleString = "0"),
        )
        overridesFor(work.id).value = listOf(
            FocusProfileAppEntity(profileId = work.id, appKey = "com.whatsapp|10", isPinned = true),
        )

        val personalEntries = viewModel.homeEntries.first { it.isNotEmpty() }
        assertEquals(listOf("app:com.spotify|0"), personalEntries.map { it.stableKey })

        homePrefsFlow.value = homePrefsFlow.value.copy(activeFocusProfileId = work.id)
        val workEntries = viewModel.homeEntries.first { entries ->
            entries.any { it.stableKey == "app:com.whatsapp|10" }
        }
        assertEquals("app:com.whatsapp|10", workEntries.first().stableKey)
        assertTrue(workEntries.any { it.stableKey == "app:com.spotify|0" })
    }

    @Test
    fun `personal favorites stay unchanged when switching back`() = runTest {
        favoritesFlow.value = listOf(
            FavoriteApp(position = 0, packageName = "com.spotify", displayName = "Spotify", userHandleString = "0"),
        )
        overridesFor(work.id).value = listOf(
            FocusProfileAppEntity(profileId = work.id, appKey = "com.whatsapp|10", isPinned = true),
        )
        homePrefsFlow.value = homePrefsFlow.value.copy(activeFocusProfileId = work.id)
        viewModel.homeEntries.first { entries -> entries.any { it.stableKey == "app:com.whatsapp|10" } }
        homePrefsFlow.value = homePrefsFlow.value.copy(activeFocusProfileId = personal.id)
        val back = viewModel.homeEntries.first { entries ->
            entries.isNotEmpty() && entries.none { it.stableKey == "app:com.whatsapp|10" }
        }
        assertEquals(listOf("app:com.spotify|0"), back.map { it.stableKey })
    }
}
