package io.github.bonfiglioalessio.openlauncher.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.ContextTriggerDao
import io.github.bonfiglioalessio.openlauncher.data.db.DigestNotificationDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.db.FocusProfileAppDao
import io.github.bonfiglioalessio.openlauncher.data.db.FocusProfileDao
import io.github.bonfiglioalessio.openlauncher.data.db.HomeShortcutDao
import io.github.bonfiglioalessio.openlauncher.data.db.OpenLauncherDatabase
import io.github.bonfiglioalessio.openlauncher.data.db.SearchHistoryDao
import io.github.bonfiglioalessio.openlauncher.data.db.TodoTaskDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS favorite_apps_new (
                position INTEGER NOT NULL PRIMARY KEY,
                packageName TEXT NOT NULL,
                activityClassName TEXT,
                displayName TEXT NOT NULL,
                userHandleString TEXT NOT NULL DEFAULT '0'
            )
            """.trimIndent()
        )

        val kept = mutableListOf<Triple<String, String?, Pair<String, String>>>()
        db.query(
            """
            SELECT packageName, activityClassName, displayName,
                   CASE WHEN userHandleString = '' THEN '0' ELSE userHandleString END
            FROM favorite_apps
            WHERE folderId IS NULL
              AND panelId = (SELECT MIN(panelId) FROM favorite_apps WHERE folderId IS NULL)
            ORDER BY position ASC
            """.trimIndent()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val pkg = cursor.getString(0)
                val activity = if (cursor.isNull(1)) null else cursor.getString(1)
                val name = cursor.getString(2)
                val userStr = cursor.getString(3)
                kept.add(Triple(pkg, activity, name to userStr))
            }
        }

        kept.forEachIndexed { index, (pkg, activity, nameAndUser) ->
            db.execSQL(
                "INSERT INTO favorite_apps_new (position, packageName, activityClassName, displayName, userHandleString) VALUES (?, ?, ?, ?, ?)",
                arrayOf<Any?>(index, pkg, activity, nameAndUser.first, nameAndUser.second),
            )
        }

        db.execSQL("DROP TABLE IF EXISTS favorite_apps")
        db.execSQL("ALTER TABLE favorite_apps_new RENAME TO favorite_apps")
        db.execSQL("DROP TABLE IF EXISTS folder_apps")
        db.execSQL("DROP TABLE IF EXISTS folders")
        db.execSQL("DROP TABLE IF EXISTS panels")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS search_history (
                appKey TEXT NOT NULL PRIMARY KEY,
                packageName TEXT NOT NULL,
                activityClassName TEXT,
                userHandleString TEXT NOT NULL DEFAULT '0',
                searchCount INTEGER NOT NULL DEFAULT 1,
                lastSearchedAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS todo_tasks (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                text TEXT NOT NULL,
                isDone INTEGER NOT NULL,
                scheduledAt INTEGER,
                allDay INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS home_folders (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                position INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS folder_apps (
                folderId INTEGER NOT NULL,
                position INTEGER NOT NULL,
                packageName TEXT NOT NULL,
                activityClassName TEXT,
                displayName TEXT NOT NULL,
                userHandleString TEXT NOT NULL DEFAULT '0',
                PRIMARY KEY(folderId, packageName, userHandleString)
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_folder_apps_folderId ON folder_apps(folderId)"
        )
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS home_shortcuts (
                position INTEGER NOT NULL,
                packageName TEXT NOT NULL,
                shortcutId TEXT NOT NULL,
                label TEXT NOT NULL,
                userHandleString TEXT NOT NULL DEFAULT '0',
                PRIMARY KEY(packageName, shortcutId, userHandleString)
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE home_folders ADD COLUMN placement TEXT NOT NULL DEFAULT 'home'"
        )
        db.execSQL("ALTER TABLE home_folders ADD COLUMN customIcon TEXT")
    }
}

val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE home_folders ADD COLUMN widgetId INTEGER")
        db.execSQL("ALTER TABLE home_folders ADD COLUMN widgetPackageName TEXT")
        db.execSQL("ALTER TABLE home_folders ADD COLUMN widgetUserSerial INTEGER")
        db.execSQL("ALTER TABLE home_folders ADD COLUMN widgetHeight TEXT")
    }
}

val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS focus_profiles (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                accentHex TEXT NOT NULL DEFAULT '#3B82F6',
                dimAmount REAL NOT NULL DEFAULT 0.25,
                filterNotifications INTEGER NOT NULL DEFAULT 0,
                isBuiltIn INTEGER NOT NULL DEFAULT 0,
                orderIndex INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS focus_profile_apps (
                profileId INTEGER NOT NULL,
                appKey TEXT NOT NULL,
                isPinned INTEGER,
                isHidden INTEGER,
                swipeUpActionUri TEXT,
                PRIMARY KEY(profileId, appKey)
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_focus_profile_apps_profileId ON focus_profile_apps(profileId)"
        )
        db.execSQL(
            "INSERT OR IGNORE INTO focus_profiles (id, name, accentHex, dimAmount, filterNotifications, isBuiltIn, orderIndex) " +
                "VALUES (1, 'Personal', '#FFB300', 0.25, 0, 1, 0)"
        )
        db.execSQL(
            "INSERT OR IGNORE INTO focus_profiles (id, name, accentHex, dimAmount, filterNotifications, isBuiltIn, orderIndex) " +
                "VALUES (2, 'Work', '#3B82F6', 0.30, 0, 1, 1)"
        )
    }
}

val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS context_triggers (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                profileId INTEGER NOT NULL,
                triggerType TEXT NOT NULL,
                triggerValue TEXT NOT NULL,
                isEnabled INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_context_triggers_profileId ON context_triggers(profileId)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_context_triggers_isEnabled ON context_triggers(isEnabled)"
        )
    }
}

val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS digest_notifications (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                notificationKey TEXT NOT NULL,
                packageName TEXT NOT NULL,
                appLabel TEXT,
                title TEXT,
                text TEXT,
                postedAt INTEGER NOT NULL,
                profileId INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_digest_notifications_notificationKey ON digest_notifications(notificationKey)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_digest_notifications_profileId_postedAt ON digest_notifications(profileId, postedAt)")
    }
}

val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE focus_profiles ADD COLUMN mappedProfileSerial INTEGER")
    }
}

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): OpenLauncherDatabase {
        return Room.databaseBuilder(
            context,
            OpenLauncherDatabase::class.java,
            "openlauncher.db"
        )
            .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    @Provides
    fun provideFavoriteDao(database: OpenLauncherDatabase): FavoriteDao = database.favoriteDao()

    @Provides
    fun provideSearchHistoryDao(database: OpenLauncherDatabase): SearchHistoryDao = database.searchHistoryDao()

    @Provides
    fun provideTodoTaskDao(database: OpenLauncherDatabase): TodoTaskDao = database.todoTaskDao()

    @Provides
    fun provideFolderDao(database: OpenLauncherDatabase): FolderDao = database.folderDao()

    @Provides
    fun provideHomeShortcutDao(database: OpenLauncherDatabase): HomeShortcutDao = database.homeShortcutDao()

    @Provides
    fun provideFocusProfileDao(database: OpenLauncherDatabase): FocusProfileDao = database.focusProfileDao()

    @Provides
    fun provideFocusProfileAppDao(database: OpenLauncherDatabase): FocusProfileAppDao = database.focusProfileAppDao()

    @Provides
    fun provideContextTriggerDao(database: OpenLauncherDatabase): ContextTriggerDao = database.contextTriggerDao()

    @Provides
    fun provideDigestNotificationDao(database: OpenLauncherDatabase): DigestNotificationDao = database.digestNotificationDao()
}
