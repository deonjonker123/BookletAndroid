package com.deonj.booklet.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.deonj.booklet.data.db.BookEntity
import com.deonj.booklet.ui.format.bookMeta
import com.deonj.booklet.ui.format.seriesLabel
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

@Composable
fun CoverImage(url: String?, width: Dp, height: Dp, modifier: Modifier = Modifier) {
    val frame = modifier
        .size(width, height)
        .background(BookletColors.BgPanelAlt)
        .border(1.dp, BookletColors.Border)
    if (url.isNullOrBlank()) {
        Box(modifier = frame, contentAlignment = Alignment.Center) {
            FaIcon(Fa.Book, size = (width.value * 0.35f).sp, color = BookletColors.TextMuted)
        }
    } else {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholder = ColorPainter(BookletColors.BgPanelAlt),
            error = ColorPainter(BookletColors.BgPanelAlt),
            modifier = frame,
        )
    }
}

@Composable
fun RatingStars(rating: Int, modifier: Modifier = Modifier, size: TextUnit = 12.sp) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(rating.coerceIn(0, 5)) {
            FaIcon(Fa.Star, size = size, color = BookletColors.Accent)
        }
    }
}

@Composable
fun BookRow(
    book: BookEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable RowScope.() -> Unit = {},
    details: @Composable ColumnScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (pressed) BookletColors.BgPanel else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            CoverImage(url = book.coverUrl, width = 36.dp, height = 54.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = book.title,
                    style = BookletType.BookTitle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                seriesLabel(book.series, book.seriesNumber)?.let {
                    Text(
                        text = it.uppercase(),
                        style = BookletType.Series,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = bookMeta(book),
                    style = BookletType.Secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                details()
            }
            trailing()
        }
        BookletDivider()
    }
}