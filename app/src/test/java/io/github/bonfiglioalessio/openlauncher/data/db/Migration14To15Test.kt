package io.github.bonfiglioalessio.openlauncher.data.db

import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import io.github.bonfiglioalessio.openlauncher.di.MIGRATION_14_15
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class Migration14To15Test {
    @Test fun `migration adds mappedProfileSerial column`() {
        val context = RuntimeEnvironment.getApplication()
        val name = "migration_14_15_${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(name)
                .callback(object : SupportSQLiteOpenHelper.Callback(14) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE focus_profiles (id INTEGER PRIMARY KEY NOT NULL, name TEXT NOT NULL)")
                    }
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        try {
            val db = helper.writableDatabase
            MIGRATION_14_15.migrate(db)
            db.query("PRAGMA table_info('focus_profiles')").use { cursor ->
                val cols = buildSet { while (cursor.moveToNext()) add(cursor.getString(1)) }
                assertTrue("mappedProfileSerial" in cols)
            }
        } finally { helper.close(); context.deleteDatabase(name) }
    }
}
