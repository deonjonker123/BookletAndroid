package com.deonj.booklet.ui.settings

import android.webkit.CookieManager
import androidx.lifecycle.ViewModel
import com.deonj.booklet.data.lookup.GoodreadsParser
import com.deonj.booklet.data.lookup.GoodreadsSession
import com.deonj.booklet.data.secure.SecretStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val session: GoodreadsSession,
    private val secrets: SecretStore,
) : ViewModel() {

    val goodreadsSignedIn: StateFlow<Boolean> = session.signedIn
    val hardcoverTokenSaved: StateFlow<Boolean> = secrets.hasHardcoverToken

    fun signOutGoodreads() {
        session.signOut()
    }

    fun saveHardcoverToken(token: String) {
        secrets.setHardcoverToken(token.trim())
    }

    fun removeHardcoverToken() {
        secrets.clearHardcoverToken()
    }
}

@HiltViewModel
class GoodreadsLoginViewModel @Inject constructor(
    private val session: GoodreadsSession,
) : ViewModel() {

    fun finish(currentUrl: String?) {
        val url = currentUrl?.toHttpUrlOrNull()
        val path = url?.encodedPath.orEmpty()
        val onGoodreads = url != null &&
                url.host.endsWith("goodreads.com") &&
                !path.contains("sign_in") &&
                !path.contains("sign_up")
        val cookies = CookieManager.getInstance()
        cookies.flush()
        session.setSignedIn(onGoodreads && !cookies.getCookie(GoodreadsParser.BASE_URL).isNullOrBlank())
    }
}