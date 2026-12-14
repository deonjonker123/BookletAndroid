package com.deonj.booklet.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.FontAwesome

enum class Fa(val glyph: String) {
    Dashboard("\uf009"),
    Book("\uf02d"),
    Bookmark("\uf02e"),
    Clock("\uf017"),
    Check("\uf00c"),
    Times("\uf00d"),
    BarChart("\uf080"),
    Random("\uf074"),
    Plus("\uf067"),
    PencilSquare("\uf14b"),
    TrashO("\uf014"),
    FloppyO("\uf0c7"),
    Repeat("\uf01e"),
    Upload("\uf093"),
    Cog("\uf013"),
    Search("\uf002"),
    Star("\uf005"),
    StarO("\uf006"),
    Calendar("\uf073"),
    EllipsisV("\uf142"),
    CaretDown("\uf0d7"),
    ArrowLeft("\uf060"),
    Bars("\uf0c9"),
    Eye("\uf06e"),
    Barcode("\uf02a"),
    Camera("\uf030"),
    SignIn("\uf090"),
    SignOut("\uf08b"),
    Key("\uf084"),
}

@Composable
fun FaIcon(
    icon: Fa,
    modifier: Modifier = Modifier,
    size: TextUnit = 14.sp,
    color: Color = BookletColors.TextMuted,
) {
    Text(
        text = icon.glyph,
        modifier = modifier.clearAndSetSemantics { },
        color = color,
        fontSize = size,
        lineHeight = size,
        fontFamily = FontAwesome,
    )
}

@Composable
fun BookletIconButton(
    icon: Fa,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    color: Color = BookletColors.TextMuted,
    pressedColor: Color = BookletColors.Accent,
    size: TextUnit = 15.sp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .size(40.dp)
            .border(1.dp, if (pressed) BookletColors.BorderLight else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        FaIcon(icon, size = size, color = if (pressed) pressedColor else color)
    }
}