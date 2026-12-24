package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_13_14
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_14_15
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class Migration13To14Test {
    @Test
    fun `migration creates indexed digest table`() {
        val context = RuntimeEnvironment.getApplication()
        val name = "migration_13_14_${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(name)
                .callback(object : SupportSQLiteOpenHelper.Callback(13) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE context_triggers (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "profileId INTEGER NOT NULL, triggerType TEXT NOT NULL, triggerValue TEXT NOT NULL, isEnabled INTEGER NOT NULL)"
                        )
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
            MIGRATION_13_14.migrate(db)
            db.execSQL("INSERT INTO digest_notifications (notificationKey, packageName, appLabel, title, text, postedAt, profileId) VALUES ('k', 'pkg', 'App', 'T', 'Body', 10, 1)")
            db.query("SELECT packageName, title, text, profileId FROM digest_notifications").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("pkg", cursor.getString(0))
                assertEquals("T", cursor.getString(1))
                assertEquals("Body", cursor.getString(2))
                assertEquals(1, cursor.getInt(3))
            }
            db.query("PRAGMA index_list('digest_notifications')").use { cursor ->
                val names = buildSet { while (cursor.moveToNext()) add(cursor.getString(1)) }
                assertTrue("index_digest_notifications_notificationKey" in names)
                assertTrue("index_digest_notifications_profileId_postedAt" in names)
            }
        } finally {
            helper.close()
            context.deleteDatabase(name)
        }
    }
}
