package io.github.bonfiglioalessio.openlauncher.trellis.theme

import io.github.bonfiglioalessio.openlauncher.R

/** Original, locally bundled wallpaper designs (vector gradients, CC0/Trellis). */
data class BuiltInWallpaper(
    val id: String,
    val drawableRes: Int,
    val isLight: Boolean,
    val license: String = "CC0-1.0",
    val author: String = "Trellis contributors",
)

object BuiltInWallpaperCatalog {
    val entries: List<BuiltInWallpaper> = listOf(
        BuiltInWallpaper("dawn", R.drawable.wallpaper_dawn, isLight = true),
        BuiltInWallpaper("dusk", R.drawable.wallpaper_dusk, isLight = false),
        BuiltInWallpaper("meadow", R.drawable.wallpaper_meadow, isLight = true),
        BuiltInWallpaper("ink", R.drawable.wallpaper_ink, isLight = false),
        // Unsplash photos (Unsplash License, free to use) — bundled offline, no INTERNET.
        BuiltInWallpaper("mountain_sunrise", R.drawable.wallpaper_mountain_sunrise, isLight = true, license = "Unsplash License", author = "Unsplash"),
        BuiltInWallpaper("forest", R.drawable.wallpaper_forest, isLight = true, license = "Unsplash License", author = "Unsplash"),
        BuiltInWallpaper("ocean", R.drawable.wallpaper_ocean, isLight = true, license = "Unsplash License", author = "Unsplash"),
        BuiltInWallpaper("sunset", R.drawable.wallpaper_sunset, isLight = true, license = "Unsplash License", author = "Unsplash"),
        BuiltInWallpaper("nightsky", R.drawable.wallpaper_nightsky, isLight = false, license = "Unsplash License", author = "Unsplash"),
        BuiltInWallpaper("aurora", R.drawable.wallpaper_aurora, isLight = false, license = "Unsplash License", author = "Unsplash"),
        BuiltInWallpaper("desert", R.drawable.wallpaper_desert, isLight = true, license = "Unsplash License", author = "Unsplash"),
        BuiltInWallpaper("lake", R.drawable.wallpaper_lake, isLight = true, license = "Unsplash License", author = "Unsplash"),
        BuiltInWallpaper("valley", R.drawable.wallpaper_valley, isLight = true, license = "Unsplash License", author = "Unsplash"),
        BuiltInWallpaper("mist", R.drawable.wallpaper_mist, isLight = true, license = "Unsplash License", author = "Unsplash"),
        BuiltInWallpaper("beach", R.drawable.wallpaper_beach, isLight = true, license = "Unsplash License", author = "Unsplash"),
        BuiltInWallpaper("field", R.drawable.wallpaper_field, isLight = true, license = "Unsplash License", author = "Unsplash"),
    )
    fun find(id: String?): BuiltInWallpaper? = entries.firstOrNull { it.id == id }
}

sealed interface WallpaperSelectionState {
    data object Unselected : WallpaperSelectionState
    data class Selected(val wallpaperId: String) : WallpaperSelectionState
    data class ApplyFailed(val wallpaperId: String, val previousId: String?) : WallpaperSelectionState

    companion object {
        fun select(id: String?): WallpaperSelectionState =
            if (id.isNullOrBlank() || BuiltInWallpaperCatalog.find(id) == null) Unselected else Selected(id)

        fun applyFailed(id: String, previous: String?): WallpaperSelectionState =
            ApplyFailed(id, previous?.takeIf { BuiltInWallpaperCatalog.find(it) != null })
    }
}
