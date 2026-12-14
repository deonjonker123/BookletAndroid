package com.deonj.booklet

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deonj.booklet.ui.navigation.BookletRoot
import com.deonj.booklet.ui.theme.BookletTheme
import com.deonj.booklet.widget.WidgetTarget
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val openTarget = MutableStateFlow<WidgetTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        if (savedInstanceState == null) openTarget.value = WidgetTarget.fromIntent(intent)
        setContent {
            val target by openTarget.collectAsStateWithLifecycle()
            BookletTheme {
                BookletRoot(
                    openTarget = target,
                    onOpenTargetHandled = { openTarget.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        WidgetTarget.fromIntent(intent)?.let { openTarget.value = it }
    }
}