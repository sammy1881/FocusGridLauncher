package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileAppEntity
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileEntity
import io.github.bonfiglioalessio.openlauncher.data.model.ContextTriggerEntity
import io.github.bonfiglioalessio.openlauncher.data.model.DigestNotificationEntity
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.SearchHistoryEntry
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask

@Database(
    entities = [
        FavoriteApp::class,
        SearchHistoryEntry::class,
        TodoTask::class,
        HomeFolder::class,
        FolderApp::class,
        HomeShortcut::class,
        FocusProfileEntity::class,
        FocusProfileAppEntity::class,
        ContextTriggerEntity::class,
        DigestNotificationEntity::class,
    ],
    version = 14,
    exportSchema = false,
)
abstract class OpenLauncherDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun todoTaskDao(): TodoTaskDao
    abstract fun folderDao(): FolderDao
    abstract fun homeShortcutDao(): HomeShortcutDao
    abstract fun focusProfileDao(): FocusProfileDao
    abstract fun focusProfileAppDao(): FocusProfileAppDao
    abstract fun contextTriggerDao(): ContextTriggerDao
    abstract fun digestNotificationDao(): DigestNotificationDao
}
