package io.github.sammy1881.trellis.weathercompanion

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri

/** Read-only provider: one row with temp_c, humidity, wind_kmh, code, fetched_at. */
class WeatherContentProvider : ContentProvider() {
    override fun onCreate(): Boolean = true
    override fun query(
        uri: Uri, projection: Array<out String>?, selection: String?,
        selectionArgs: Array<out String>?, sortOrder: String?,
    ): Cursor? {
        val ctx = context ?: return null
        val row = WeatherCache.read(ctx) ?: return MatrixCursor(COLUMNS)
        val cursor = MatrixCursor(COLUMNS)
        cursor.addRow(arrayOf(row["temp_c"], row["humidity"], row["wind_kmh"], row["code"], row["fetched_at"]))
        return cursor
    }
    override fun insert(uri: Uri, values: ContentValues?) = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun getType(uri: Uri): String? = "vnd.android.cursor.dir/vnd.trellis.weather"
    companion object { val COLUMNS = arrayOf("temp_c", "humidity", "wind_kmh", "code", "fetched_at") }
}
