package com.deonj.booklet.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.deonj.booklet.data.db.BookStatus
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

@Composable
fun BookletDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = 1.dp, color = BookletColors.Border)
}

@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                BookletIconButton(icon = Fa.ArrowLeft, onClick = onBack, contentDescription = "Back")
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = title,
                style = BookletType.PageTitle,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        BookletDivider()
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text = text.uppercase(), style = BookletType.SectionLabel, modifier = modifier)
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    padding: Dp = 20.dp,
    spacing: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .background(BookletColors.BgPanel)
            .border(1.dp, BookletColors.Border)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

@Composable
fun EmptyState(
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(
                    color = BookletColors.BorderLight,
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
                    ),
                )
            }
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = message,
            style = BookletType.Body,
            color = BookletColors.TextMuted,
            textAlign = TextAlign.Center,
        )
        if (action != null) action()
    }
}

@Composable
fun DetailRow(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "${label.uppercase()}:", style = BookletType.FieldLabel, modifier = Modifier.width(110.dp))
            Box(modifier = Modifier.weight(1f)) { content() }
        }
        BookletDivider()
    }
}

@Composable
fun DetailRow(label: String, value: String, modifier: Modifier = Modifier) {
    DetailRow(label = label, modifier = modifier) {
        Text(text = value, style = BookletType.Input)
    }
}

@Composable
fun ProgressLine(fraction: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(BookletColors.Border),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .background(BookletColors.Accent),
        )
    }
}

@Composable
fun StatusBadge(status: BookStatus, modifier: Modifier = Modifier) {
    val (label, color) = when (status) {
        BookStatus.LIBRARY -> "Library" to BookletColors.TextSecondary
        BookStatus.READING -> "Reading" to BookletColors.Accent
        BookStatus.COMPLETED -> "Completed" to BookletColors.Positive
        BookStatus.ABANDONED -> "Abandoned" to BookletColors.Negative
    }
    Text(
        text = label.uppercase(),
        style = BookletType.Badge,
        color = color,
        modifier = modifier
            .border(1.dp, color)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}