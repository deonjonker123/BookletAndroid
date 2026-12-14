package com.deonj.booklet.ui.navigation

import com.deonj.booklet.ui.components.Fa
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object LibraryRoute

@Serializable
data object ReadRoute

@Serializable
data object TbrRoute

@Serializable
data object StatsRoute

@Serializable
data object SettingsRoute

@Serializable
data object AddBookRoute

@Serializable
data object RandomRoute

@Serializable
data class BookRoute(val bookId: Long)

@Serializable
data class AuthorRoute(val name: String)

@Serializable
data class SeriesRoute(val name: String)

@Serializable
data class GenreRoute(val name: String)

enum class TopLevelTab(val label: String, val icon: Fa, val route: Any) {
    Home("Home", Fa.Dashboard, HomeRoute),
    Library("Library", Fa.Book, LibraryRoute),
    Read("Read", Fa.Check, ReadRoute),
    Tbr("TBR", Fa.Bookmark, TbrRoute),
    Stats("Stats", Fa.BarChart, StatsRoute),
}