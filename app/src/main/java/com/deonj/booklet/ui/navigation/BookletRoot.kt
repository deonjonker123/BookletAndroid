package com.deonj.booklet.ui.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.deonj.booklet.ui.addbook.AddBookScreen
import com.deonj.booklet.ui.addbook.SCANNED_ISBN_KEY
import com.deonj.booklet.ui.book.BookDetailsScreen
import com.deonj.booklet.ui.group.GroupScreen
import com.deonj.booklet.ui.home.HomeScreen
import com.deonj.booklet.ui.library.LibraryScreen
import com.deonj.booklet.ui.random.RandomScreen
import com.deonj.booklet.ui.read.ReadScreen
import com.deonj.booklet.ui.review.DataReviewScreen
import com.deonj.booklet.ui.scan.ScanScreen
import com.deonj.booklet.ui.settings.GoodreadsLoginScreen
import com.deonj.booklet.ui.settings.SettingsScreen
import com.deonj.booklet.ui.stats.StatsScreen
import com.deonj.booklet.ui.tbr.TbrListScreen
import com.deonj.booklet.ui.tbr.TbrScreen
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.widget.WidgetTarget

@Composable
fun BookletRoot(
    openTarget: WidgetTarget?,
    onOpenTargetHandled: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val currentTab = TopLevelTab.entries.firstOrNull { tab ->
        destination?.hierarchy?.any { it.hasRoute(tab.route::class) } == true
    }

    Scaffold(
        containerColor = BookletColors.Bg,
        contentColor = BookletColors.TextPrimary,
        bottomBar = {
            if (currentTab != null) {
                BookletBottomBar(current = currentTab, onSelect = { navController.openTab(it.route, restore = true) })
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    onOpenBook = { navController.navigate(BookRoute(it)) },
                    onLibrary = { navController.openTab(LibraryRoute, restore = true) },
                    onCompleted = { navController.openTab(ReadRoute(ReadTab.COMPLETED), restore = false) },
                    onAbandoned = { navController.openTab(ReadRoute(ReadTab.ABANDONED), restore = false) },
                    onSettings = { navController.navigate(SettingsRoute) },
                )
            }
            composable<LibraryRoute> {
                LibraryScreen(
                    onOpenBook = { navController.navigate(BookRoute(it)) },
                    onAddBook = { navController.navigate(AddBookRoute) },
                    onRandom = { navController.navigate(RandomRoute) },
                    onSettings = { navController.navigate(SettingsRoute) },
                )
            }
            composable<ReadRoute> {
                ReadScreen(
                    onOpenBook = { navController.navigate(BookRoute(it)) },
                    onSettings = { navController.navigate(SettingsRoute) },
                )
            }
            composable<TbrRoute> {
                TbrScreen(
                    onOpenList = { navController.navigate(TbrListRoute(it)) },
                    onSettings = { navController.navigate(SettingsRoute) },
                )
            }
            composable<TbrListRoute> {
                TbrListScreen(
                    onBack = { navController.popBackStack() },
                    onOpenBook = { navController.navigate(BookRoute(it)) },
                )
            }
            composable<StatsRoute> {
                StatsScreen(
                    onSettings = { navController.navigate(SettingsRoute) },
                    onAuthor = { name, year -> navController.navigate(GroupRoute(GroupKind.AUTHOR, name, year)) },
                    onGenre = { name, year -> navController.navigate(GroupRoute(GroupKind.GENRE, name, year)) },
                )
            }
            composable<BookRoute> {
                BookDetailsScreen(
                    onBack = { navController.popBackStack() },
                    onAuthor = { navController.navigate(GroupRoute(GroupKind.AUTHOR, it)) },
                    onSeries = { navController.navigate(GroupRoute(GroupKind.SERIES, it)) },
                    onGenre = { navController.navigate(GroupRoute(GroupKind.GENRE, it)) },
                )
            }
            composable<GroupRoute> {
                GroupScreen(
                    onBack = { navController.popBackStack() },
                    onOpenBook = { navController.navigate(BookRoute(it)) },
                )
            }
            composable<AddBookRoute> { entry ->
                val scannedIsbn by entry.savedStateHandle
                    .getStateFlow<String?>(SCANNED_ISBN_KEY, null)
                    .collectAsStateWithLifecycle()
                AddBookScreen(
                    scannedIsbn = scannedIsbn,
                    onScannedHandled = { entry.savedStateHandle.set<String?>(SCANNED_ISBN_KEY, null) },
                    onBack = { navController.popBackStack() },
                    onScan = { navController.navigate(ScanRoute) },
                    onSaved = { bookId ->
                        navController.navigate(BookRoute(bookId)) {
                            popUpTo<AddBookRoute> { inclusive = true }
                        }
                    },
                    onOpenBook = { navController.navigate(BookRoute(it)) },
                )
            }
            composable<ScanRoute> {
                ScanScreen(
                    onBack = { navController.popBackStack() },
                    onScanned = { isbn ->
                        navController.previousBackStackEntry?.savedStateHandle?.set(SCANNED_ISBN_KEY, isbn)
                        navController.popBackStack()
                    },
                )
            }
            composable<RandomRoute> {
                RandomScreen(
                    onBack = { navController.popBackStack() },
                    onOpenBook = { navController.navigate(BookRoute(it)) },
                )
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onGoodreadsSignIn = { navController.navigate(GoodreadsLoginRoute) },
                    onDataReview = { navController.navigate(DataReviewRoute) },
                )
            }
            composable<GoodreadsLoginRoute> {
                GoodreadsLoginScreen(onDone = { navController.popBackStack() })
            }
            composable<DataReviewRoute> {
                DataReviewScreen(
                    onBack = { navController.popBackStack() },
                    onOpenBook = { navController.navigate(BookRoute(it)) },
                )
            }
        }
    }

    LaunchedEffect(openTarget) {
        val target = openTarget ?: return@LaunchedEffect
        when (target) {
            is WidgetTarget.Book -> navController.navigate(BookRoute(target.bookId))
            WidgetTarget.Home -> navController.openTab(HomeRoute, restore = true)
            WidgetTarget.Library -> navController.openTab(LibraryRoute, restore = true)
        }
        onOpenTargetHandled()
    }
}

private fun NavHostController.openTab(route: Any, restore: Boolean) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = restore
    }
}