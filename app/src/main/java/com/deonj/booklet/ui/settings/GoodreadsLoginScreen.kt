package com.deonj.booklet.ui.settings

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.deonj.booklet.ui.components.BookletButton
import com.deonj.booklet.ui.components.ButtonStyle
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.ScreenHeader
import com.deonj.booklet.ui.theme.BookletColors

private const val SIGN_IN_URL = "https://www.goodreads.com/user/sign_in"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GoodreadsLoginScreen(
    onDone: () -> Unit,
    viewModel: GoodreadsLoginViewModel = hiltViewModel(),
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(true) }

    BackHandler {
        val view = webView
        if (view != null && view.canGoBack()) view.goBack() else onDone()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Goodreads", onBack = onDone) {
            BookletButton(
                text = "Done",
                onClick = {
                    viewModel.finish(webView?.url)
                    onDone()
                },
                style = ButtonStyle.Primary,
                icon = Fa.Check,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (loading) BookletColors.Accent else BookletColors.Border),
        )
        AndroidView(
            factory = { context ->
                WebView(context).apply {
                    setBackgroundColor(BookletColors.Bg.toArgb())
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            loading = true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            loading = false
                        }
                    }
                    loadUrl(SIGN_IN_URL)
                    webView = this
                }
            },
            onRelease = { it.destroy() },
            modifier = Modifier.fillMaxSize(),
        )
    }
}