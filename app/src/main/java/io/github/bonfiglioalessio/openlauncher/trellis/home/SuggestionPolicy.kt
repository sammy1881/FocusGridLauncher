package io.github.bonfiglioalessio.openlauncher.trellis.home

data class Suggestion(val appKey: String, val score: Float, val hidden: Boolean = false, val pinned: Boolean = false)

object SuggestionRanking {
    fun rank(apps: List<Suggestion>, limit: Int = 4): List<Suggestion> =
        apps.filterNot { it.hidden }.sortedWith(compareByDescending<Suggestion> { it.pinned }.thenByDescending { it.score }).take(limit)
}
object SuggestionVisibility {
    fun visible(apps: List<Suggestion>, usageAccessGranted: Boolean): Boolean = usageAccessGranted && apps.any { !it.hidden }
}
