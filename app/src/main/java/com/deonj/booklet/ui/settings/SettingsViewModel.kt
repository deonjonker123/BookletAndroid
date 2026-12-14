package com.deonj.booklet.ui.settings

import android.net.Uri
import android.webkit.CookieManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deonj.booklet.data.backup.BackupManager
import com.deonj.booklet.data.db.dao.ReadingDao
import com.deonj.booklet.data.lookup.GoodreadsParser
import com.deonj.booklet.data.lookup.GoodreadsSession
import com.deonj.booklet.data.secure.SecretStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import javax.inject.Inject

sealed interface BackupState {
    data object Idle : BackupState
    data class Working(val label: String) : BackupState
    data class Done(val message: String) : BackupState
    data class Failed(val message: String) : BackupState
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val session: GoodreadsSession,
    private val secrets: SecretStore,
    private val backupManager: BackupManager,
    readingDao: ReadingDao,
) : ViewModel() {

    val goodreadsSignedIn: StateFlow<Boolean> = session.signedIn
    val hardcoverTokenSaved: StateFlow<Boolean> = secrets.hasHardcoverToken

    val reviewCount: StateFlow<Int> =
        combine(readingDao.observeCompletedDateProblems(), readingDao.observeAbandonedDateProblems()) { reads, dnfs ->
            reads.size + dnfs.size
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _backupState = MutableStateFlow<BackupState>(BackupState.Idle)
    val backupState: StateFlow<BackupState> = _backupState.asStateFlow()

    fun signOutGoodreads() {
        session.signOut()
    }

    fun saveHardcoverToken(token: String) {
        secrets.setHardcoverToken(token.trim())
    }

    fun removeHardcoverToken() {
        secrets.clearHardcoverToken()
    }

    fun backup(target: Uri) {
        viewModelScope.launch {
            _backupState.value = BackupState.Working("Backing up…")
            _backupState.value = try {
                backupManager.backup(target)
                BackupState.Done("Backup saved.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                BackupState.Failed(e.message ?: "Backup failed")
            }
        }
    }

    fun restore(source: Uri) {
        viewModelScope.launch {
            _backupState.value = BackupState.Working("Restoring…")
            try {
                backupManager.restore(source)
                backupManager.restartApp()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _backupState.value = BackupState.Failed(e.message ?: "Restore failed")
            }
        }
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