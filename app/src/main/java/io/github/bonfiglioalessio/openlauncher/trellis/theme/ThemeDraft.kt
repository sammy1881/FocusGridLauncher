package io.github.bonfiglioalessio.openlauncher.trellis.theme

data class ThemeDraft(
    val wallpaperId: String? = null,
    val iconStyle: IconStyle = IconStyle.ORIGINAL,
    val accentMode: IconAccentMode = IconAccentMode.WALLPAPER,
    val clockTheme: ClockTheme = ClockTheme.EDITORIAL,
) {
    fun applyTo(current: ThemeDraft): ThemeDraft = this
    fun cancel(): ThemeDraft? = null
}
object ThemeDraftLogic {
    fun previewMatchesApplied(draft: ThemeDraft, applied: ThemeDraft): Boolean = draft == applied
}
