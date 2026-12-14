package com.deonj.booklet.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

enum class ButtonStyle { Primary, Secondary, Accent, Success, Danger, Warning }

private data class ButtonColors(val background: Color, val border: Color, val content: Color)

private fun outlined(color: Color, pressed: Boolean): ButtonColors =
    if (pressed) ButtonColors(color, color, BookletColors.TextInverse)
    else ButtonColors(Color.Transparent, color, color)

private fun buttonColors(style: ButtonStyle, pressed: Boolean): ButtonColors = when (style) {
    ButtonStyle.Primary ->
        if (pressed) ButtonColors(Color.Transparent, BookletColors.Accent, BookletColors.Accent)
        else ButtonColors(BookletColors.Accent, BookletColors.Accent, BookletColors.TextInverse)
    ButtonStyle.Secondary ->
        if (pressed) ButtonColors(BookletColors.AccentBg, BookletColors.Accent, BookletColors.Accent)
        else ButtonColors(Color.Transparent, BookletColors.BorderLight, BookletColors.TextSecondary)
    ButtonStyle.Accent -> outlined(BookletColors.Accent, pressed)
    ButtonStyle.Success -> outlined(BookletColors.Positive, pressed)
    ButtonStyle.Danger -> outlined(BookletColors.Negative, pressed)
    ButtonStyle.Warning -> outlined(BookletColors.Warning, pressed)
}

@Composable
fun BookletButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Secondary,
    icon: Fa? = null,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val colors = buttonColors(style, pressed)
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .background(colors.background)
            .border(1.dp, colors.border)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) FaIcon(icon, size = 11.sp, color = colors.content)
        Text(text = text.uppercase(), style = BookletType.Button, color = colors.content, maxLines = 1)
    }
}

@Composable
fun BookletCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.toggleable(
            value = checked,
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .background(if (checked) BookletColors.Accent else BookletColors.BgInput)
                .border(1.dp, if (checked) BookletColors.Accent else BookletColors.BorderLight),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) FaIcon(Fa.Check, size = 11.sp, color = BookletColors.TextInverse)
        }
        Text(text = label, style = BookletType.Secondary)
    }
}