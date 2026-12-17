package com.junkfood.seal

import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.junkfood.seal.ui.common.LocalDarkTheme
import com.junkfood.seal.ui.common.SettingsProvider
import com.junkfood.seal.ui.page.downloadv2.configure.Config
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialog
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialogViewModel.Action
import com.junkfood.seal.ui.page.downloadv2.configure.DownloadDialogViewModel.SelectionState
import com.junkfood.seal.ui.page.downloadv2.configure.FormatPage
import com.junkfood.seal.ui.page.downloadv2.configure.PlaylistSelectionPage
import com.junkfood.seal.ui.theme.SealTheme
import com.junkfood.seal.util.DownloadUtil
import com.junkfood.seal.util.PreferenceUtil
import com.junkfood.seal.util.matchUrlFromSharedText
import com.junkfood.seal.util.setLanguage
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.res.stringResource
import com.junkfood.seal.download.DownloaderV2
import com.junkfood.seal.download.Task
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import kotlinx.coroutines.runBlocking
import org.koin.androidx.viewmodel.ext.android.getViewModel

private const val TAG = "QuickDownloadActivity"

class QuickDownloadActivity : ComponentActivity() {
    private var sharedUrlCached: String = ""
    private lateinit var viewModel: DownloadDialogViewModel
    private val downloader: DownloaderV2 by inject()
    private var stickerTasks by mutableStateOf<List<Task>?>(null)

    // Android won't let a background app open the sticker screen, so stay up until it can.
    private fun finishOrWaitForSticker() {
        val urls = sharedUrlCached.lines()
        val pending =
            downloader
                .getTaskStateMap()
                .filter { (task, state) ->
                    task.url in urls &&
                        task.preferences.makeSticker &&
                        !task.preferences.extractAudio &&
                        !state.downloadState.isFinal()
                }
                .keys
                .toList()
        if (pending.isEmpty()) finish() else stickerTasks = pending
    }

    private fun Task.DownloadState?.isFinal() =
        this == null ||
            this is Task.DownloadState.Completed ||
            this is Task.DownloadState.Error ||
            this is Task.DownloadState.Canceled

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    private fun StickerWaitDialog(tasks: List<Task>) {
        var failed by remember(tasks) { mutableStateOf(false) }
        LaunchedEffect(tasks) {
            val states =
                snapshotFlow { tasks.map { downloader.getTaskStateMap()[it]?.downloadState } }
                    .first { states -> states.all { it.isFinal() } }
            if (states.any { it is Task.DownloadState.Error }) {
                failed = true
            } else {
                // Give the sticker screen time to come up before this activity goes away.
                delay(1500)
                finish()
            }
        }
        AlertDialog(
            onDismissRequest = { finish() },
            icon = {
                if (failed) Icon(Icons.Outlined.ErrorOutline, null)
                else CircularWavyProgressIndicator()
            },
            title = {
                Text(
                    stringResource(
                        if (failed) R.string.sticker_download_failed
                        else R.string.sticker_downloading
                    )
                )
            },
            text = {
                Text(
                    stringResource(
                        if (failed) R.string.sticker_download_failed_desc
                        else R.string.sticker_downloading_desc
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = { finish() }) {
                    Text(
                        stringResource(
                            if (failed) R.string.sticker_close else R.string.sticker_background
                        )
                    )
                }
            },
        )
    }

    // singleInstance: a share made while this activity is still alive arrives here, not onCreate
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val url = intent.getSharedURL()?.takeIf { it.isNotEmpty() } ?: return
        sharedUrlCached = url
        stickerTasks = null
        viewModel.postAction(Action.Reset)
        viewModel.postAction(Action.ShowSheet(url.lines()))
    }

    private fun Intent.getSharedURL(): String? {
        val intent = this

        return when (intent.action) {
            Intent.ACTION_VIEW -> {
                intent.dataString
            }

            Intent.ACTION_SEND -> {
                intent.getStringExtra(Intent.EXTRA_TEXT)?.let { sharedContent ->
                    intent.removeExtra(Intent.EXTRA_TEXT)
                    matchUrlFromSharedText(sharedContent)
                }
            }

            else -> {
                null
            }
        }
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class, ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent.getSharedURL()?.let { sharedUrlCached = it }

        if (sharedUrlCached.isEmpty()) {
            finish()
        }

        App.startService()

        enableEdgeToEdge()

        window.run {
            setBackgroundDrawable(ColorDrawable(0))
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
            } else {
                setType(WindowManager.LayoutParams.TYPE_SYSTEM_ALERT)
            }
        }

        if (Build.VERSION.SDK_INT < 33) {
            runBlocking { setLanguage(PreferenceUtil.getLocaleFromPreference()) }
        }

        viewModel = getViewModel()
        viewModel.postAction(Action.ShowSheet(sharedUrlCached.lines()))

        setContent {
            SettingsProvider(calculateWindowSizeClass(this).widthSizeClass) {
                SealTheme(
                    darkTheme = LocalDarkTheme.current.isDarkTheme(),
                    isHighContrastModeEnabled = LocalDarkTheme.current.isHighContrastModeEnabled,
                ) {
                    var preferences by remember {
                        mutableStateOf(DownloadUtil.DownloadPreferences.createFromPreferences())
                    }

                    val sheetValue = viewModel.sheetValueFlow.collectAsStateWithLifecycle().value

                    val state = viewModel.sheetStateFlow.collectAsStateWithLifecycle().value

                    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

                    val selectionState =
                        viewModel.selectionStateFlow.collectAsStateWithLifecycle().value

                    var showDialog by remember { mutableStateOf(false) }

                    LaunchedEffect(sheetValue, selectionState) {
                        if (sheetValue == DownloadDialogViewModel.SheetValue.Expanded) {
                            showDialog = true
                        } else if (sheetValue == DownloadDialogViewModel.SheetValue.Hidden) {
                            launch { sheetState.hide() }
                                .invokeOnCompletion {
                                    showDialog = false
                                    if (selectionState == SelectionState.Idle) {
                                        finishOrWaitForSticker()
                                    }
                                }
                        }
                    }

                    if (showDialog) {
                        DownloadDialog(
                            state = state,
                            sheetState = sheetState,
                            config = Config(),
                            preferences = preferences,
                            onPreferencesUpdate = { preferences = it },
                            onActionPost = { viewModel.postAction(it) },
                        )
                    }

                    stickerTasks?.let { StickerWaitDialog(it) }

                    when (selectionState) {
                        is SelectionState.FormatSelection ->
                            FormatPage(
                                state = selectionState,
                                onDismissRequest = {
                                    viewModel.postAction(Action.Reset)
                                    finishOrWaitForSticker()
                                },
                            )

                        SelectionState.Idle -> {}
                        is SelectionState.PlaylistSelection -> {
                            PlaylistSelectionPage(
                                state = selectionState,
                                onDismissRequest = {
                                    viewModel.postAction(Action.Reset)
                                    finishOrWaitForSticker()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
