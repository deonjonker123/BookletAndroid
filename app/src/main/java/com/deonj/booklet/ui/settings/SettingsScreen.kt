package com.deonj.booklet.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deonj.booklet.ui.components.BookletButton
import com.deonj.booklet.ui.components.BookletTextField
import com.deonj.booklet.ui.components.ButtonStyle
import com.deonj.booklet.ui.components.ConfirmDialog
import com.deonj.booklet.ui.components.DetailRow
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.Panel
import com.deonj.booklet.ui.components.ScreenHeader
import com.deonj.booklet.ui.components.SectionLabel
import com.deonj.booklet.ui.format.today
import com.deonj.booklet.ui.importer.ImportScreen
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onGoodreadsSignIn: () -> Unit,
    onDataReview: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val signedIn by viewModel.goodreadsSignedIn.collectAsStateWithLifecycle()
    val tokenSaved by viewModel.hardcoverTokenSaved.collectAsStateWithLifecycle()
    val reviewCount by viewModel.reviewCount.collectAsStateWithLifecycle()
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Settings", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            GoodreadsPanel(
                signedIn = signedIn,
                onSignIn = onGoodreadsSignIn,
                onSignOut = viewModel::signOutGoodreads,
            )
            HardcoverPanel(
                tokenSaved = tokenSaved,
                onSave = viewModel::saveHardcoverToken,
                onRemove = viewModel::removeHardcoverToken,
            )
            BackupPanel(
                state = backupState,
                onBackup = viewModel::backup,
                onRestore = viewModel::restore,
            )
            DataReviewPanel(count = reviewCount, onOpen = onDataReview)
            ImportScreen(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun GoodreadsPanel(signedIn: Boolean, onSignIn: () -> Unit, onSignOut: () -> Unit) {
    var confirmSignOut by remember { mutableStateOf(false) }
    Panel(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(text = "Goodreads")
        Text(
            text = "Book lookups use your Goodreads session. Nothing is sent back to Goodreads.",
            style = BookletType.Secondary,
        )
        DetailRow(label = "Status") {
            Text(
                text = if (signedIn) "Signed in" else "Not signed in",
                style = BookletType.Input,
                color = if (signedIn) BookletColors.Positive else BookletColors.TextMuted,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (signedIn) {
                BookletButton(text = "Sign In Again", onClick = onSignIn, icon = Fa.SignIn)
                BookletButton(
                    text = "Sign Out",
                    onClick = { confirmSignOut = true },
                    style = ButtonStyle.Danger,
                    icon = Fa.SignOut,
                )
            } else {
                BookletButton(text = "Sign In", onClick = onSignIn, style = ButtonStyle.Primary, icon = Fa.SignIn)
            }
        }
    }
    if (confirmSignOut) {
        ConfirmDialog(
            title = "Sign Out",
            message = "Sign out of Goodreads? This clears the in-app browser's cookies.",
            confirmText = "Sign Out",
            confirmStyle = ButtonStyle.Danger,
            onConfirm = {
                confirmSignOut = false
                onSignOut()
            },
            onDismiss = { confirmSignOut = false },
        )
    }
}

@Composable
private fun HardcoverPanel(tokenSaved: Boolean, onSave: (String) -> Unit, onRemove: () -> Unit) {
    var editing by remember { mutableStateOf(false) }
    var token by remember { mutableStateOf("") }
    var confirmRemove by remember { mutableStateOf(false) }

    Panel(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(text = "Hardcover")
        Text(
            text = "Used when Goodreads can't find a book. Copy the token from hardcover.app under Settings, API.",
            style = BookletType.Secondary,
        )
        DetailRow(label = "Token") {
            Text(
                text = if (tokenSaved) "Saved" else "Not set",
                style = BookletType.Input,
                color = if (tokenSaved) BookletColors.Positive else BookletColors.TextMuted,
            )
        }
        if (!tokenSaved || editing) {
            BookletTextField(
                value = token,
                onValueChange = { token = it },
                label = "API token",
                placeholder = "Paste token",
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BookletButton(
                    text = "Save",
                    onClick = {
                        onSave(token)
                        token = ""
                        editing = false
                    },
                    style = ButtonStyle.Primary,
                    icon = Fa.FloppyO,
                    enabled = token.isNotBlank(),
                )
                if (editing) {
                    BookletButton(
                        text = "Cancel",
                        onClick = {
                            token = ""
                            editing = false
                        },
                    )
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BookletButton(text = "Replace", onClick = { editing = true }, icon = Fa.Key)
                BookletButton(
                    text = "Remove",
                    onClick = { confirmRemove = true },
                    style = ButtonStyle.Danger,
                    icon = Fa.TrashO,
                )
            }
        }
    }
    if (confirmRemove) {
        ConfirmDialog(
            title = "Remove Token",
            message = "Remove the saved Hardcover token? Lookups will use Goodreads only.",
            confirmText = "Remove",
            confirmStyle = ButtonStyle.Danger,
            onConfirm = {
                confirmRemove = false
                onRemove()
            },
            onDismiss = { confirmRemove = false },
        )
    }
}

@Composable
private fun BackupPanel(
    state: BackupState,
    onBackup: (android.net.Uri) -> Unit,
    onRestore: (android.net.Uri) -> Unit,
) {
    var confirmRestore by remember { mutableStateOf(false) }
    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri -> if (uri != null) onBackup(uri) }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onRestore(uri)
    }
    val working = state is BackupState.Working

    Panel(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(text = "Backup & Restore")
        Text(
            text = "Backup saves your whole library to a file. Restore replaces everything with a backup and restarts Booklet.",
            style = BookletType.Secondary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BookletButton(
                text = "Backup",
                onClick = { backupLauncher.launch("booklet-${today()}.db") },
                style = ButtonStyle.Primary,
                icon = Fa.FloppyO,
                enabled = !working,
            )
            BookletButton(
                text = "Restore",
                onClick = { confirmRestore = true },
                style = ButtonStyle.Danger,
                icon = Fa.Upload,
                enabled = !working,
            )
        }
        when (state) {
            BackupState.Idle -> Unit
            is BackupState.Working -> Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    color = BookletColors.Accent,
                    trackColor = BookletColors.Border,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
                Text(text = state.label, style = BookletType.Secondary)
            }
            is BackupState.Done -> Text(text = state.message, style = BookletType.Secondary, color = BookletColors.Positive)
            is BackupState.Failed -> Text(text = state.message, style = BookletType.Secondary, color = BookletColors.Negative)
        }
    }
    if (confirmRestore) {
        ConfirmDialog(
            title = "Restore Backup",
            message = "Replace everything in Booklet with a backup? Your current data is lost, and the app restarts.",
            confirmText = "Choose Backup",
            confirmStyle = ButtonStyle.Danger,
            onConfirm = {
                confirmRestore = false
                restoreLauncher.launch(arrayOf("*/*"))
            },
            onDismiss = { confirmRestore = false },
        )
    }
}

@Composable
private fun DataReviewPanel(count: Int, onOpen: () -> Unit) {
    Panel(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(text = "Data Review")
        DetailRow(label = "Issues") {
            Text(
                text = if (count == 0) "None" else "$count to review",
                style = BookletType.Input,
                color = if (count == 0) BookletColors.Positive else BookletColors.Warning,
            )
        }
        BookletButton(text = "Review", onClick = onOpen, icon = Fa.Check, enabled = count > 0)
    }
}