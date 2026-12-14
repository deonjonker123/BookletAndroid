package com.deonj.booklet.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deonj.booklet.ui.components.BookletDivider
import com.deonj.booklet.ui.components.FaIcon
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

@Composable
fun BookletBottomBar(current: TopLevelTab, onSelect: (TopLevelTab) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BookletColors.BgSidebar)
            .navigationBarsPadding(),
    ) {
        BookletDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
        ) {
            TopLevelTab.entries.forEach { tab ->
                BottomBarItem(
                    tab = tab,
                    selected = tab == current,
                    onClick = { onSelect(tab) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    tab: TopLevelTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val active = selected || pressed
    val background = when {
        selected -> BookletColors.AccentBg
        pressed -> BookletColors.BgPanel
        else -> Color.Transparent
    }
    Column(
        modifier = modifier
            .background(background)
            .clickable(interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) BookletColors.Accent else Color.Transparent),
        )
        Spacer(Modifier.weight(1f))
        FaIcon(
            icon = tab.icon,
            size = 16.sp,
            color = if (active) BookletColors.Accent else BookletColors.TextMuted,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = tab.label.uppercase(),
            style = BookletType.NavLabel,
            color = if (active) BookletColors.Accent else BookletColors.TextSecondary,
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
    }
}