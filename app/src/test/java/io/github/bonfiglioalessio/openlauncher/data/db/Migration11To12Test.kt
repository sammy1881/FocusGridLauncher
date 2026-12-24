package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_11_12
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_12_13
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_13_14
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_14_15
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class Migration11To12Test {

    @Test
    fun `migrate 11 to 12 creates focus tables and seeds Personal and Work`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val dbName = "migration_11_12_${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(11) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE favorite_apps (
                                position INTEGER NOT NULL PRIMARY KEY,
                                packageName TEXT NOT NULL,
                                activityClassName TEXT,
                                displayName TEXT NOT NULL,
                                userHandleString TEXT NOT NULL DEFAULT '0'
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE search_history (
                                appKey TEXT NOT NULL PRIMARY KEY,
                                packageName TEXT NOT NULL,
                                activityClassName TEXT,
                                userHandleString TEXT NOT NULL DEFAULT '0',
                                searchCount INTEGER NOT NULL DEFAULT 1,
                                lastSearchedAt INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE todo_tasks (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                text TEXT NOT NULL,
                                isDone INTEGER NOT NULL,
                                scheduledAt INTEGER,
                                allDay INTEGER NOT NULL,
                                createdAt INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            "CREATE TABLE home_folders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, position INTEGER NOT NULL, placement TEXT NOT NULL DEFAULT 'home', customIcon TEXT, widgetId INTEGER, widgetPackageName TEXT, widgetUserSerial INTEGER, widgetHeight TEXT)"
                        )
                        db.execSQL(
                            "CREATE TABLE folder_apps (folderId INTEGER NOT NULL, position INTEGER NOT NULL, packageName TEXT NOT NULL, " +
                                "activityClassName TEXT, displayName TEXT NOT NULL, userHandleString TEXT NOT NULL DEFAULT '0', " +
                                "PRIMARY KEY(folderId, packageName, userHandleString))"
                        )
                        db.execSQL("CREATE INDEX index_folder_apps_folderId ON folder_apps(folderId)")
                        db.execSQL(
                            "CREATE TABLE home_shortcuts (position INTEGER NOT NULL, packageName TEXT NOT NULL, " +
                                "shortcutId TEXT NOT NULL, label TEXT NOT NULL, userHandleString TEXT NOT NULL DEFAULT '0', " +
                                "PRIMARY KEY(packageName, shortcutId, userHandleString))"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        val rawDb = helper.writableDatabase
        rawDb.execSQL(
            "INSERT INTO favorite_apps (position, packageName, activityClassName, displayName, userHandleString) " +
                "VALUES (0, 'com.test.app', 'com.test.app.Main', 'Test', '0')"
        )
        rawDb.close()
        helper.close()

        val roomDb = Room.databaseBuilder(context, OpenLauncherDatabase::class.java, dbName)
            .addMigrations(MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15)
            .allowMainThreadQueries()
            .build()

        try {
            // Verify favorite preserved
            val favorites = roomDb.favoriteDao().getAllFavoritesOnce()
            assertEquals(1, favorites.size)
            assertEquals("com.test.app", favorites.first().packageName)

            // Verify focus_profiles seeded
            val profiles = roomDb.focusProfileDao().getAllOnce()
            assertEquals(2, profiles.size)

            val personal = profiles.find { it.name == "Personal" }
            assertNotNull(personal)
            assertEquals(1, personal!!.id)
            assertEquals("#FFB300", personal.accentHex)
            assertEquals(0.25f, personal.dimAmount, 0.001f)
            assertEquals(false, personal.filterNotifications)
            assertEquals(true, personal.isBuiltIn)
            assertEquals(0, personal.orderIndex)

            val work = profiles.find { it.name == "Work" }
            assertNotNull(work)
            assertEquals(2, work!!.id)
            assertEquals("#3B82F6", work.accentHex)
            assertEquals(0.30f, work.dimAmount, 0.001f)
            assertEquals(false, work.filterNotifications)
            assertEquals(true, work.isBuiltIn)
            assertEquals(1, work.orderIndex)

            // Verify focus_profile_apps table exists and is empty
            val appOverrides = roomDb.focusProfileAppDao().getByProfile(1)
            assertEquals(0, appOverrides.size)

            // Verify count
            assertEquals(2, roomDb.focusProfileDao().count())
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
