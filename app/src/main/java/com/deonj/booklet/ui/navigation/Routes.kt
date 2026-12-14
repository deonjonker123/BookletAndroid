package com.deonj.booklet.ui.navigation

import com.deonj.booklet.ui.components.Fa
import kotlinx.serialization.Serializable

@Serializable
enum class ReadTab(val label: String) {
    COMPLETED("Completed"),
    ABANDONED("Abandoned"),
}

@Serializable
enum class GroupKind(val label: String) {
    AUTHOR("Author"),
    SERIES("Series"),
    GENRE("Genre"),
}

@Serializable
data object HomeRoute

@Serializable
data object LibraryRoute

@Serializable
data class ReadRoute(val tab: ReadTab = ReadTab.COMPLETED)

@Serializable
data object TbrRoute

@Serializable
data class TbrListRoute(val listId: Long)

@Serializable
data object StatsRoute

@Serializable
data object SettingsRoute

@Serializable
data object GoodreadsLoginRoute

@Serializable
data object DataReviewRoute

@Serializable
data object AddBookRoute

@Serializable
data object ScanRoute

@Serializable
data object RandomRoute

@Serializable
data class BookRoute(val bookId: Long)

@Serializable
data class GroupRoute(val kind: GroupKind, val name: String, val year: Int? = null)

enum class TopLevelTab(val label: String, val icon: Fa, val route: Any) {
    Home("Home", Fa.Dashboard, HomeRoute),
    Library("Library", Fa.Book, LibraryRoute),
    Read("Read", Fa.Check, ReadRoute()),
    Tbr("TBR", Fa.Bookmark, TbrRoute),
    Stats("Stats", Fa.BarChart, StatsRoute),
}