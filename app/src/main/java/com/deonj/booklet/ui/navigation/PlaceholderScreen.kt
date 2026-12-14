package com.deonj.booklet.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.deonj.booklet.ui.components.BookletIconButton
import com.deonj.booklet.ui.components.EmptyState
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.ScreenHeader

@Composable
fun PlaceholderScreen(
    title: String,
    onBack: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = title, onBack = onBack) {
            if (onSettings != null) {
                BookletIconButton(icon = Fa.Cog, onClick = onSettings, contentDescription = "Settings")
            }
        }
        EmptyState(message = "Coming in a later step.", modifier = Modifier.padding(16.dp))
    }
}