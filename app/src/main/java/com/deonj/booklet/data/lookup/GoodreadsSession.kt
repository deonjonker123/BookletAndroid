package com.deonj.booklet.data.lookup

import android.content.Context
import android.webkit.CookieManager
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GoodreadsSession @Inject constructor(@ApplicationContext context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _signedIn = MutableStateFlow(prefs.getBoolean(SIGNED_IN, false))
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    fun setSignedIn(value: Boolean) {
        prefs.edit { putBoolean(SIGNED_IN, value) }
        _signedIn.value = value
    }

    fun signOut() {
        val cookies = CookieManager.getInstance()
        cookies.removeAllCookies { cookies.flush() }
        setSignedIn(false)
    }

    private companion object {
        const val PREFS = "booklet_settings"
        const val SIGNED_IN = "goodreads_signed_in"
    }
}