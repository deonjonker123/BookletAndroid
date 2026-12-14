package com.deonj.booklet.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deonj.booklet.data.db.MonthCount
import com.deonj.booklet.data.db.NameCount
import com.deonj.booklet.data.db.RatingCount
import com.deonj.booklet.data.db.YearSummary
import com.deonj.booklet.ui.components.BookletIconButton
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.Panel
import com.deonj.booklet.ui.components.RatingStars
import com.deonj.booklet.ui.components.ScreenHeader
import com.deonj.booklet.ui.components.SectionLabel
import com.deonj.booklet.ui.components.SortDropdown
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType
import java.util.Locale

private val MonthLetters = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
private val ChartBarHeight = 110.dp

@Composable
fun StatsScreen(
    onSettings: () -> Unit,
    onAuthor: (String, Int?) -> Unit,
    onGenre: (String, Int?) -> Unit,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val selected by viewModel.selectedYear.collectAsStateWithLifecycle()
    val years by viewModel.years.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val year = selected.takeIf { it != StatsViewModel.ALL_TIME }
    val options = remember(years) {
        years.map { it to it.toString() } + (StatsViewModel.ALL_TIME to "All time")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Statistics") {
            BookletIconButton(icon = Fa.Cog, onClick = onSettings, contentDescription = "Settings")
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "YEAR", style = BookletType.FieldLabel)
                SortDropdown(options = options, selected = selected, onSelect = viewModel::selectYear)
            }
            state?.let { stats ->
                SummaryGrid(summary = stats.summary)
                if (year != null) {
                    Panel(modifier = Modifier.fillMaxWidth(), spacing = 16.dp) {
                        SectionLabel(text = "Books & Pages by Month")
                        MonthlyChart(months = stats.months)
                    }
                }
                RankPanel(
                    title = "Top 10 Authors",
                    items = stats.authors,
                    emptyText = "No completed books yet.",
                    onClick = { onAuthor(it, year) },
                )
                RankPanel(
                    title = "Top 10 Genres",
                    items = stats.genres,
                    emptyText = "No genres recorded yet.",
                    onClick = { onGenre(it, year) },
                )
                RatingPanel(ratings = stats.ratings)
            }
        }
    }
}

@Composable
private fun SummaryGrid(summary: YearSummary) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BookletColors.Border)
            .padding(1.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            SummaryTile(
                title = "Books Completed",
                value = "${summary.completed}",
                caption = "Books finished",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            SummaryTile(
                title = "Pages Read",
                value = String.format(Locale.US, "%,d", summary.pages),
                caption = "Total pages",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            SummaryTile(
                title = "Books Abandoned",
                value = "${summary.abandoned}",
                caption = "Books set aside",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            SummaryTile(
                title = "Avg. Time to Finish",
                value = summary.avgDays?.let { String.format(Locale.US, "%.1f", it) } ?: "-",
                caption = "Days on average",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun SummaryTile(title: String, value: String, caption: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(BookletColors.BgPanel)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = title.uppercase(), style = BookletType.FieldLabel)
        Text(text = value, style = BookletType.StatNumber.copy(fontSize = 26.sp, lineHeight = 30.sp))
        Text(text = caption, style = BookletType.Small)
    }
}

@Composable
private fun MonthlyChart(months: List<MonthCount>) {
    val byMonth = remember(months) { months.associateBy { it.month } }
    val maxBooks = (months.maxOfOrNull { it.books } ?: 0).coerceAtLeast(1)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        for (month in 1..12) {
            val data = byMonth[month]
            val books = data?.books ?: 0
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ChartBarHeight + 18.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (books > 0) {
                            Text(text = "$books", style = BookletType.Small, color = BookletColors.TextPrimary)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (books > 0) ChartBarHeight * books / maxBooks else 1.dp)
                                .background(if (books > 0) BookletColors.Accent else BookletColors.Border),
                        )
                    }
                }
                Text(text = MonthLetters[month - 1], style = BookletType.FieldLabel)
                Text(
                    text = compactPages(data?.pages ?: 0),
                    style = BookletType.Small.copy(fontSize = 9.sp),
                    color = BookletColors.TextMuted,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun RankPanel(title: String, items: List<NameCount>, emptyText: String, onClick: (String) -> Unit) {
    Panel(modifier = Modifier.fillMaxWidth(), spacing = 0.dp) {
        SectionLabel(text = title, modifier = Modifier.padding(bottom = 8.dp))
        if (items.isEmpty()) {
            Text(text = emptyText, style = BookletType.Secondary)
        } else {
            val max = items.maxOf { it.count }.coerceAtLeast(1)
            items.forEachIndexed { index, item ->
                RankRow(
                    position = index + 1,
                    name = item.name,
                    count = item.count,
                    fraction = item.count.toFloat() / max,
                    onClick = { onClick(item.name) },
                )
            }
        }
    }
}

@Composable
private fun RankRow(position: Int, name: String, count: Int, fraction: Float, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed) BookletColors.BgPanelAlt else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$position",
                style = BookletType.StatNumber.copy(fontSize = 13.sp),
                color = BookletColors.Accent,
                modifier = Modifier.width(26.dp),
            )
            Text(
                text = name,
                style = BookletType.Input,
                color = if (pressed) BookletColors.Accent else BookletColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(text = "$count", style = BookletType.StatNumber.copy(fontSize = 14.sp))
        }
        Bar(fraction = fraction, modifier = Modifier.padding(start = 26.dp))
    }
}

@Composable
private fun RatingPanel(ratings: List<RatingCount>) {
    val byRating = remember(ratings) { ratings.associate { it.rating to it.count } }
    val total = ratings.sumOf { it.count }
    val max = (ratings.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    Panel(modifier = Modifier.fillMaxWidth(), spacing = 10.dp) {
        SectionLabel(text = "Rating Distribution ($total rated)")
        for (rating in 5 downTo 1) {
            val count = byRating[rating] ?: 0
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.width(80.dp)) {
                    RatingStars(rating = rating, size = 11.sp)
                }
                Bar(fraction = count.toFloat() / max, modifier = Modifier.weight(1f))
                Text(
                    text = "$count",
                    style = BookletType.StatNumber.copy(fontSize = 14.sp),
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(32.dp),
                )
            }
        }
    }
}

@Composable
private fun Bar(fraction: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(BookletColors.Border),
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(BookletColors.Accent),
            )
        }
    }
    Spacer(modifier = Modifier.height(0.dp))
}

private fun compactPages(pages: Long): String = when {
    pages <= 0L -> ""
    pages < 1_000L -> "$pages"
    else -> String.format(Locale.US, "%.1fk", pages / 1_000.0).replace(".0k", "k")
}