package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_12_13
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class Migration12To13Test {
    @Test
    fun `migration creates trigger table and indexes`() {
        val context = RuntimeEnvironment.getApplication()
        val name = "migration_12_13_${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(name)
                .callback(object : SupportSQLiteOpenHelper.Callback(12) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE focus_profiles (id INTEGER PRIMARY KEY NOT NULL, name TEXT NOT NULL, " +
                                "accentHex TEXT NOT NULL, dimAmount REAL NOT NULL, filterNotifications INTEGER NOT NULL, " +
                                "isBuiltIn INTEGER NOT NULL, orderIndex INTEGER NOT NULL)"
                        )
                        db.execSQL("CREATE TABLE focus_profile_apps (profileId INTEGER NOT NULL, appKey TEXT NOT NULL, " +
                            "isPinned INTEGER, isHidden INTEGER, swipeUpActionUri TEXT, PRIMARY KEY(profileId, appKey))")
                    }

                    override fun onUpgrade(
                        db: androidx.sqlite.db.SupportSQLiteDatabase,
                        oldVersion: Int,
                        newVersion: Int,
                    ) = Unit
                })
                .build()
        )
        try {
            val db = helper.writableDatabase
            MIGRATION_12_13.migrate(db)
            db.execSQL("INSERT INTO context_triggers (profileId, triggerType, triggerValue, isEnabled) VALUES (1, 'SCHEDULE', '09:00', 1)")
            db.query("SELECT profileId, triggerType, triggerValue, isEnabled FROM context_triggers").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
                assertEquals("SCHEDULE", cursor.getString(1))
                assertEquals("09:00", cursor.getString(2))
                assertEquals(1, cursor.getInt(3))
            }
            db.query("PRAGMA index_list('context_triggers')").use { cursor ->
                val names = buildSet {
                    while (cursor.moveToNext()) add(cursor.getString(1))
                }
                assertTrue("index_context_triggers_profileId" in names)
                assertTrue("index_context_triggers_isEnabled" in names)
            }
        } finally {
            helper.close()
            context.deleteDatabase(name)
        }
    }
}
