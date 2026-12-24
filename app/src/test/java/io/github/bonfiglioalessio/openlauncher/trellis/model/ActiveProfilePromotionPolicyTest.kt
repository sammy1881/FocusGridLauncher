package io.github.bonfiglioalessio.openlauncher.trellis.model

import android.os.Process
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileAppEntity
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ActiveProfilePromotionPolicyTest {
    private val handle = Process.myUserHandle()
    private fun app(label: String, pkg: String, serial: Long, paused: Boolean = false) = AppInfo(
        appLabel = label, packageName = pkg, activityClassName = "$pkg.Main",
        userHandle = handle, userSerialNumber = serial, isProfilePaused = paused,
    )
    private val work = FocusProfileEntity(id = 2, name = "Work", mappedProfileSerial = 10L)

    @Test fun `promotes only pinned mapped-serial apps`() {
        val apps = listOf(app("WhatsApp", "com.whatsapp", 0L), app("WhatsApp Work", "com.whatsapp", 10L), app("Slack", "com.slack", 10L))
        val overrides = listOf(
            FocusProfileAppEntity(profileId = 2, appKey = "com.whatsapp|10", isPinned = true),
            FocusProfileAppEntity(profileId = 2, appKey = "com.slack|10", isPinned = false),
        )
        val promoted = ActiveProfilePromotionPolicy.promotedApps(work, overrides, apps)
        assertEquals(listOf("com.whatsapp|10"), promoted.map { it.appKey })
    }
    @Test fun `no mapped profile promotes nothing`() {
        val apps = listOf(app("Slack", "com.slack", 10L))
        val overrides = listOf(FocusProfileAppEntity(profileId = 2, appKey = "com.slack|10", isPinned = true))
        assertTrue(ActiveProfilePromotionPolicy.promotedApps(work.copy(mappedProfileSerial = null), overrides, apps).isEmpty())
        assertTrue(ActiveProfilePromotionPolicy.promotedApps(null, overrides, apps).isEmpty())
    }
    @Test fun `paused and hidden pinned apps are excluded`() {
        val apps = listOf(app("Slack", "com.slack", 10L, paused = true))
        val overrides = listOf(
            FocusProfileAppEntity(profileId = 2, appKey = "com.slack|10", isPinned = true),
            FocusProfileAppEntity(profileId = 2, appKey = "com.slack|10", isHidden = true),
        )
        assertTrue(ActiveProfilePromotionPolicy.promotedApps(work, overrides, apps).isEmpty())
    }
    @Test fun `drawerOrder puts mapped serial first`() {
        val apps = listOf(app("Personal", "com.p", 0L), app("Work", "com.w", 10L))
        assertEquals(listOf("com.w|10", "com.p|0"), ActiveProfilePromotionPolicy.drawerOrder(apps, 10L).map { it.appKey })
    }
}
